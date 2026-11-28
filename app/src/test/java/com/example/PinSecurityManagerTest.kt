package com.example

import com.example.security.InMemoryPinSessionCache
import com.example.security.InMemoryPinStorage
import com.example.security.PinActionResult
import com.example.security.PinClock
import com.example.security.PinHasher
import com.example.security.PinSecurityCoordinator
import com.example.security.PinSecurityState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakePinClock(
    var wallMillis: Long = 1_700_000_000_000L,
    var elapsedMillis: Long = 100_000L
) : PinClock {
    override fun currentWallTimeMillis(): Long = wallMillis
    override fun elapsedRealtimeMillis(): Long = elapsedMillis

    fun advanceBy(ms: Long) {
        wallMillis += ms
        elapsedMillis += ms
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class PinSecurityManagerTest {

    @Test
    fun pinHasherUsesUniqueSaltsAndNeverStoresPlaintext() {
        val hashA = PinHasher.hashPin("8492", iterations = 10_000)
        val hashB = PinHasher.hashPin("8492", iterations = 10_000)

        assertNotEquals(hashA, hashB)
        assertFalse(hashA.contains("8492"))
        assertTrue(hashA.startsWith("v1$10000$"))
        assertTrue(PinHasher.verifyPin("8492", hashA))
        assertTrue(PinHasher.verifyPin("8492", hashB))
        assertFalse(PinHasher.verifyPin("8493", hashA))
        assertFalse(PinHasher.verifyPin("abc", hashA))
    }

    @Test
    fun validatePinStrengthRejectsWeakAndInvalidPins() {
        assertNotNull(PinHasher.validatePinFormatAndStrength("123"))
        assertNotNull(PinHasher.validatePinFormatAndStrength("12345"))
        assertNotNull(PinHasher.validatePinFormatAndStrength("12a4"))
        assertNotNull(PinHasher.validatePinFormatAndStrength("0000"))
        assertNotNull(PinHasher.validatePinFormatAndStrength("7777"))
        assertNotNull(PinHasher.validatePinFormatAndStrength("1234"))
        assertNotNull(PinHasher.validatePinFormatAndStrength("4321"))
        assertNotNull(PinHasher.validatePinFormatAndStrength("2580"))
        assertNull(PinHasher.validatePinFormatAndStrength("8492"))
        assertNull(PinHasher.validatePinFormatAndStrength("3719"))
    }

    @Test
    fun setupVerifyAndColdRestartFlowWorksPerUser() = runTest {
        val storage = InMemoryPinStorage()
        val clock = FakePinClock()
        val dispatcher = UnconfinedTestDispatcher(testScheduler)

        val userACoordinator = PinSecurityCoordinator(
            userId = "user-a",
            storage = storage,
            clock = clock,
            cpuDispatcher = dispatcher,
            hashIterations = 10_000
        )
        userACoordinator.initialize()
        assertEquals(PinSecurityState.NeedsSetup, userACoordinator.state.value)

        val mismatch = userACoordinator.setupPin("8492", "8493")
        assertTrue(mismatch is PinActionResult.Failure)

        val created = userACoordinator.setupPin("8492", "8492")
        assertEquals(PinActionResult.Success, created)
        assertTrue(userACoordinator.state.value is PinSecurityState.Unlocked)

        // Different user on same device must still set up their own PIN
        val userBCoordinator = PinSecurityCoordinator(
            userId = "user-b",
            storage = storage,
            clock = clock,
            cpuDispatcher = dispatcher,
            hashIterations = 10_000
        )
        userBCoordinator.initialize()
        assertEquals(PinSecurityState.NeedsSetup, userBCoordinator.state.value)

        // Cold app restart for user A requires PIN entry
        val restartedUserA = PinSecurityCoordinator(
            userId = "user-a",
            storage = storage,
            clock = clock,
            cpuDispatcher = dispatcher,
            hashIterations = 10_000
        )
        restartedUserA.initialize()
        assertTrue(restartedUserA.state.value is PinSecurityState.Locked)
        assertEquals(PinActionResult.Success, restartedUserA.verifyPin("8492"))
        assertTrue(restartedUserA.state.value is PinSecurityState.Unlocked)
    }

    @Test
    fun fiveFailedAttemptsEnforceEscalatingLockoutAndSurviveClockRollback() = runTest {
        val storage = InMemoryPinStorage()
        val clock = FakePinClock()
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val coordinator = PinSecurityCoordinator(
            userId = "user-lockout",
            storage = storage,
            clock = clock,
            cpuDispatcher = dispatcher,
            hashIterations = 10_000
        )
        coordinator.initialize()
        assertEquals(PinActionResult.Success, coordinator.setupPin("5829", "5829"))
        coordinator.lockNow()

        repeat(4) { attempt ->
            val res = coordinator.verifyPin("9191")
            assertTrue(res is PinActionResult.Failure)
            val locked = coordinator.state.value as PinSecurityState.Locked
            assertEquals(attempt + 1, locked.failedAttempts)
            assertEquals(0L, locked.lockoutRemainingSeconds)
        }

        // 5th failure triggers Tier 1 (60s lockout)
        val lockTrigger = coordinator.verifyPin("9191") as PinActionResult.Failure
        assertEquals(60L, lockTrigger.lockoutRemainingSeconds)
        assertEquals(60L, (coordinator.state.value as PinSecurityState.Locked).lockoutRemainingSeconds)

        // Even correct PIN is rejected while locked out
        assertTrue(coordinator.verifyPin("5829") is PinActionResult.Failure)

        // Wall-clock rollback within same boot cannot bypass monotonic elapsed timer
        clock.wallMillis -= 120_000L
        assertFalse(coordinator.evaluateTickAndSession())
        assertTrue((coordinator.state.value as PinSecurityState.Locked).lockoutRemainingSeconds > 0L)

        // Simulated reboot with wall-clock rolled back stays locked
        clock.elapsedMillis = 500L
        val afterReboot = PinSecurityCoordinator(
            userId = "user-lockout",
            storage = storage,
            clock = clock,
            cpuDispatcher = dispatcher,
            hashIterations = 10_000
        )
        afterReboot.initialize()
        assertTrue((afterReboot.state.value as PinSecurityState.Locked).lockoutRemainingSeconds > 0L)

        // Advance past 60s lockout in monotonic + wall clock
        clock.wallMillis += 200_000L
        clock.elapsedMillis += 65_000L
        assertFalse(coordinator.evaluateTickAndSession())
        assertEquals(0L, (coordinator.state.value as PinSecurityState.Locked).lockoutRemainingSeconds)
        assertEquals(PinActionResult.Success, coordinator.verifyPin("5829"))
    }

    @Test
    fun inMemorySessionLastsFourHoursSurvivesRecreationAndExpiresWhenIdle() = runTest {
        val storage = InMemoryPinStorage()
        val sessionCache = InMemoryPinSessionCache()
        val clock = FakePinClock()
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val coordinator = PinSecurityCoordinator(
            userId = "user-session",
            storage = storage,
            clock = clock,
            cpuDispatcher = dispatcher,
            hashIterations = 10_000,
            sessionCache = sessionCache
        )
        coordinator.initialize()
        coordinator.setupPin("7391", "7391")

        // 1 hour later while still in device memory: remains unlocked and refreshes full 4h on activity
        clock.advanceBy(60L * 60_000L)
        assertTrue(coordinator.evaluateTickAndSession())
        coordinator.touchSessionActivity()
        assertEquals(4L * 3600L, (coordinator.state.value as PinSecurityState.Unlocked).sessionRemainingSeconds)

        // Recreating coordinator while app remains in device memory (shared sessionCache) stays unlocked
        val recreatedInMemory = PinSecurityCoordinator(
            userId = "user-session",
            storage = storage,
            clock = clock,
            cpuDispatcher = dispatcher,
            hashIterations = 10_000,
            sessionCache = sessionCache
        )
        recreatedInMemory.initialize()
        assertTrue(recreatedInMemory.state.value is PinSecurityState.Unlocked)

        // Advance 3h 59m 59s -> still unlocked
        clock.advanceBy((3L * 60L + 59L) * 60_000L + 59_000L)
        assertTrue(recreatedInMemory.evaluateTickAndSession())
        assertTrue(recreatedInMemory.state.value is PinSecurityState.Unlocked)

        // Advance final 1 second -> auto-locks at 4h 00m 00s
        clock.advanceBy(1_000L)
        assertFalse(recreatedInMemory.evaluateTickAndSession())
        assertTrue(recreatedInMemory.state.value is PinSecurityState.Locked)
    }

    @Test
    fun changePinAndGoogleReauthResetWorkSecurely() = runTest {
        val storage = InMemoryPinStorage()
        val clock = FakePinClock()
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val coordinator = PinSecurityCoordinator(
            userId = "user-change",
            storage = storage,
            clock = clock,
            cpuDispatcher = dispatcher,
            hashIterations = 10_000
        )
        coordinator.initialize()
        coordinator.setupPin("4927", "4927")

        assertTrue(coordinator.changePin("0000", "6831", "6831") is PinActionResult.Failure)
        assertTrue(coordinator.changePin("4927", "4927", "4927") is PinActionResult.Failure)
        assertTrue(coordinator.changePin("4927", "1234", "1234") is PinActionResult.Failure)
        assertEquals(PinActionResult.Success, coordinator.changePin("4927", "6831", "6831"))

        coordinator.lockNow()
        assertTrue(coordinator.verifyPin("4927") is PinActionResult.Failure)
        assertEquals(PinActionResult.Success, coordinator.verifyPin("6831"))

        coordinator.resetPinAfterReauthentication()
        assertEquals(PinSecurityState.NeedsSetup, coordinator.state.value)
    }
}
