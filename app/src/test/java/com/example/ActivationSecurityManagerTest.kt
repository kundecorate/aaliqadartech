package com.example

import com.example.model.ActivationCodeStatus
import com.example.model.RoleActivationCode
import com.example.model.UserRole
import com.example.security.ActivationAttemptClock
import com.example.security.ActivationCodeCrypto
import com.example.security.ActivationCodeRoute
import com.example.security.ActivationRateLimiter
import com.example.security.InMemoryActivationRateLimitStorage
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeActivationClock(
    var wallMillis: Long = 1_750_000_000_000L,
    var elapsedMillis: Long = 50_000L
) : ActivationAttemptClock {
    override fun currentWallTimeMillis(): Long = wallMillis
    override fun elapsedRealtimeMillis(): Long = elapsedMillis

    fun advanceBySeconds(seconds: Long) {
        wallMillis += seconds * 1000L
        elapsedMillis += seconds * 1000L
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class ActivationSecurityManagerTest {

    @Test
    fun roleActivationCodeGenerationAndHashingAreConsistent() {
        val codeA = ActivationCodeCrypto.generateRoleActivationCode()
        val codeB = ActivationCodeCrypto.generateRoleActivationCode()

        assertTrue(codeA.startsWith("AC-"))
        assertEquals(17, codeA.length)
        assertNotEquals(codeA, codeB)

        val normalizedFromFormatted = ActivationCodeCrypto.normalizeCode(codeA)
        val normalizedFromLowerNoDash = ActivationCodeCrypto.normalizeCode(codeA.replace("-", "").lowercase())
        assertEquals(normalizedFromFormatted, normalizedFromLowerNoDash)
        assertEquals(14, normalizedFromFormatted.length)

        val hash1 = ActivationCodeCrypto.sha256Hex(normalizedFromFormatted)
        val hash2 = ActivationCodeCrypto.sha256Hex(normalizedFromLowerNoDash)
        assertEquals(hash1, hash2)
        assertEquals(64, hash1.length)
        assertTrue(hash1.all { it in '0'..'9' || it in 'a'..'f' })

        val masked = ActivationCodeCrypto.maskPreview(codeA)
        assertTrue(masked.startsWith("AC-••••-••••-"))
        assertEquals(normalizedFromFormatted.takeLast(4), masked.takeLast(4))
    }

    @Test
    fun classifyCodeRoutesExistingArtisanCodesAndRoleActivationCodesWithoutOverlap() {
        val artisanRoute = ActivationCodeCrypto.classifyCode(" cc-4k9m2p ")
        assertTrue(artisanRoute is ActivationCodeRoute.ArtisanLink)
        assertEquals("CC4K9M2P", (artisanRoute as ActivationCodeRoute.ArtisanLink).normalizedCode)

        val roleCode = ActivationCodeCrypto.generateRoleActivationCode()
        val roleRoute = ActivationCodeCrypto.classifyCode(" $roleCode ")
        assertTrue(roleRoute is ActivationCodeRoute.RoleActivation)
        val parsedRole = roleRoute as ActivationCodeRoute.RoleActivation
        assertEquals(ActivationCodeCrypto.normalizeCode(roleCode), parsedRole.normalizedCode)
        assertEquals(ActivationCodeCrypto.sha256Hex(parsedRole.normalizedCode), parsedRole.codeHash)

        assertTrue(ActivationCodeCrypto.classifyCode("") is ActivationCodeRoute.Invalid)
        assertTrue(ActivationCodeCrypto.classifyCode("INVALID-123") is ActivationCodeRoute.Invalid)
        assertTrue(ActivationCodeCrypto.classifyCode("AC123") is ActivationCodeRoute.Invalid)
    }

    @Test
    fun activationRateLimiterEnforcesExponentialLockoutsAndClearsAfterExpiryOrSuccess() = runTest {
        val storage = InMemoryActivationRateLimitStorage()
        val clock = FakeActivationClock()
        val limiter = ActivationRateLimiter("user-1", storage, clock)
        limiter.initialize()

        repeat(4) { attempt ->
            val snap = limiter.recordFailure()
            assertFalse(snap.isLockedOut)
            assertEquals(attempt + 1, snap.failedAttempts)
        }

        // 5th failure triggers Tier 1 (60s) cooldown
        val tier1 = limiter.recordFailure()
        assertTrue(tier1.isLockedOut)
        assertEquals(1, tier1.lockoutTier)
        assertEquals(60, tier1.remainingLockSeconds)

        // Advance past 60s -> unlocks cleanly
        clock.advanceBySeconds(61)
        val afterCooldown1 = limiter.evaluateTick()
        assertFalse(afterCooldown1.isLockedOut)
        assertEquals(0, afterCooldown1.remainingLockSeconds)

        // 5 more failures -> Tier 2 (300s)
        repeat(5) { limiter.recordFailure() }
        val tier2 = limiter.state.value
        assertTrue(tier2.isLockedOut)
        assertEquals(2, tier2.lockoutTier)
        assertEquals(300, tier2.remainingLockSeconds)

        // Sync from backend merges stricter state
        val freshLimiter = ActivationRateLimiter("user-2", InMemoryActivationRateLimitStorage(), clock)
        freshLimiter.initialize()
        val synced = freshLimiter.syncFromBackend(
            failedAttempts = 3,
            lockoutTier = 1,
            lockedUntilWallMs = clock.wallMillis + 120_000L
        )
        assertTrue(synced.isLockedOut)
        assertEquals(120, synced.remainingLockSeconds)
        assertEquals(3, synced.failedAttempts)

        // Success resets everything
        freshLimiter.resetOnSuccess()
        val cleared = freshLimiter.state.value
        assertFalse(cleared.isLockedOut)
        assertEquals(0, cleared.failedAttempts)
        assertEquals(0, cleared.lockoutTier)
    }

    @Test
    fun roleActivationCodeEffectiveStatusHandlesActiveUsedRevokedAndExpired() {
        val now = 2_000_000_000_000L
        val activeNoExpiry = RoleActivationCode(status = ActivationCodeStatus.ACTIVE.name, expiresAtMillis = 0L)
        assertEquals(ActivationCodeStatus.ACTIVE, activeNoExpiry.effectiveStatus(now))
        assertTrue(activeNoExpiry.isDeletable)

        val activeFutureExpiry = RoleActivationCode(status = ActivationCodeStatus.ACTIVE.name, expiresAtMillis = now + 60_000L)
        assertEquals(ActivationCodeStatus.ACTIVE, activeFutureExpiry.effectiveStatus(now))
        assertTrue(activeFutureExpiry.isDeletable)

        val expired = RoleActivationCode(status = ActivationCodeStatus.ACTIVE.name, expiresAtMillis = now - 1L)
        assertEquals(ActivationCodeStatus.EXPIRED, expired.effectiveStatus(now))
        assertTrue(expired.isDeletable)

        val used = RoleActivationCode(status = ActivationCodeStatus.USED.name, expiresAtMillis = now - 1L)
        assertEquals(ActivationCodeStatus.USED, used.effectiveStatus(now))
        assertFalse(used.isDeletable)

        val revoked = RoleActivationCode(status = ActivationCodeStatus.REVOKED.name, expiresAtMillis = now + 60_000L)
        assertEquals(ActivationCodeStatus.REVOKED, revoked.effectiveStatus(now))
        assertTrue(revoked.isDeletable)
    }

    @Test
    fun roleCapabilityMatrixEnforcesStrictAuthorizationBoundaries() {
        assertTrue(UserRole.ADMIN.isFullAdmin())
        assertTrue(UserRole.ADMIN.canManageConfiguration())
        assertTrue(UserRole.ADMIN.canVerifyCollections())
        assertTrue(UserRole.ADMIN.canManageMasterData())
        assertTrue(UserRole.ADMIN.canManageOrders())
        assertTrue(UserRole.ADMIN.canDispatch())
        assertTrue(UserRole.ADMIN.canExportReports())

        assertFalse(UserRole.ORDER_MANAGER.isFullAdmin())
        assertFalse(UserRole.ORDER_MANAGER.canManageConfiguration())
        assertFalse(UserRole.ORDER_MANAGER.canVerifyCollections())
        assertFalse(UserRole.ORDER_MANAGER.canDeleteRecords())
        assertTrue(UserRole.ORDER_MANAGER.canManageMasterData())
        assertTrue(UserRole.ORDER_MANAGER.canManageOrders())
        assertTrue(UserRole.ORDER_MANAGER.canDispatch())
        assertTrue(UserRole.ORDER_MANAGER.canExportReports())

        assertFalse(UserRole.DISPATCHER.isFullAdmin())
        assertFalse(UserRole.DISPATCHER.canManageConfiguration())
        assertFalse(UserRole.DISPATCHER.canVerifyCollections())
        assertFalse(UserRole.DISPATCHER.canManageMasterData())
        assertFalse(UserRole.DISPATCHER.canManageOrders())
        assertFalse(UserRole.DISPATCHER.canCollectPayments())
        assertTrue(UserRole.DISPATCHER.canDispatch())
        assertTrue(UserRole.DISPATCHER.canExportReports())
    }
}
