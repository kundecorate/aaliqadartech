package com.example.security

import android.content.Context
import android.os.SystemClock
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlin.math.ceil

sealed interface ActivationCodeRoute {
    data class ArtisanLink(val normalizedCode: String) : ActivationCodeRoute
    data class RoleActivation(
        val normalizedCode: String,
        val codeHash: String
    ) : ActivationCodeRoute
    data class Invalid(val message: String) : ActivationCodeRoute
}

object ActivationCodeCrypto {
    private const val ROLE_PREFIX = "AC"
    private const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private val ARTISAN_REGEX = Regex("^CC[A-Z0-9]{6,10}$")
    private val ROLE_CODE_REGEX = Regex("^AC[A-Z0-9]{8,16}$")
    private val random = SecureRandom()

    fun generateRoleActivationCode(): String {
        fun chunk(len: Int): String = buildString(len) {
            repeat(len) {
                append(ALPHABET[random.nextInt(ALPHABET.length)])
            }
        }
        return "$ROLE_PREFIX-${chunk(4)}-${chunk(4)}-${chunk(4)}"
    }

    fun normalizeCode(raw: String): String =
        raw.trim()
            .uppercase(Locale.US)
            .replace("-", "")
            .replace(" ", "")

    fun classifyCode(raw: String): ActivationCodeRoute {
        val clean = normalizeCode(raw)
        if (clean.isEmpty()) {
            return ActivationCodeRoute.Invalid("Please enter your Activation Code to continue.")
        }
        if (ARTISAN_REGEX.matches(clean)) {
            return ActivationCodeRoute.ArtisanLink(clean)
        }
        if (ROLE_CODE_REGEX.matches(clean)) {
            return ActivationCodeRoute.RoleActivation(
                normalizedCode = clean,
                codeHash = sha256Hex(clean)
            )
        }
        return ActivationCodeRoute.Invalid(
            "Invalid activation code format. Enter an Artisan code (e.g. CC4K9M2P) or a Role Activation code (e.g. AC-XXXX-XXXX-XXXX)."
        )
    }

    fun sha256Hex(normalizedCode: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(normalizedCode.toByteArray(StandardCharsets.UTF_8))
        return digest.joinToString("") { byte -> "%02x".format(byte) }
    }

    fun maskPreview(rawOrNormalized: String): String {
        val clean = normalizeCode(rawOrNormalized)
        val suffix = clean.takeLast(4).padStart(4, '•')
        return "AC-••••-••••-$suffix"
    }
}

interface ActivationAttemptClock {
    fun currentWallTimeMillis(): Long
    fun elapsedRealtimeMillis(): Long
}

class AndroidActivationAttemptClock : ActivationAttemptClock {
    override fun currentWallTimeMillis(): Long = System.currentTimeMillis()
    override fun elapsedRealtimeMillis(): Long = SystemClock.elapsedRealtime()
}

data class ActivationLockoutSnapshot(
    val failedAttempts: Int = 0,
    val lockoutTier: Int = 0,
    val lockUntilWallMs: Long = 0L,
    val lockUntilElapsedMs: Long = 0L,
    val remainingLockSeconds: Int = 0
) {
    val isLockedOut: Boolean get() = remainingLockSeconds > 0
}

interface ActivationRateLimitStorage {
    suspend fun read(userId: String): ActivationLockoutSnapshot
    suspend fun write(userId: String, snapshot: ActivationLockoutSnapshot)
    suspend fun clear(userId: String)
}

class InMemoryActivationRateLimitStorage : ActivationRateLimitStorage {
    private val map = mutableMapOf<String, ActivationLockoutSnapshot>()
    override suspend fun read(userId: String): ActivationLockoutSnapshot = map[userId] ?: ActivationLockoutSnapshot()
    override suspend fun write(userId: String, snapshot: ActivationLockoutSnapshot) {
        map[userId] = snapshot
    }
    override suspend fun clear(userId: String) {
        map.remove(userId)
    }
}

class ActivationRateLimiter(
    private val userId: String,
    private val storage: ActivationRateLimitStorage,
    private val clock: ActivationAttemptClock
) {
    companion object {
        const val MAX_FAILED_ATTEMPTS = 5
        private val LOCKOUT_TIERS_SECONDS = longArrayOf(60L, 300L, 900L)
    }

    private val mutex = Mutex()
    private val _state = MutableStateFlow(ActivationLockoutSnapshot())
    val state: StateFlow<ActivationLockoutSnapshot> = _state.asStateFlow()

    suspend fun initialize(): ActivationLockoutSnapshot = mutex.withLock {
        val persisted = storage.read(userId)
        val updated = refreshRemaining(persisted)
        if (updated != persisted) {
            storage.write(userId, updated)
        }
        _state.value = updated
        updated
    }

    suspend fun syncFromBackend(
        failedAttempts: Int,
        lockoutTier: Int,
        lockedUntilWallMs: Long
    ): ActivationLockoutSnapshot = mutex.withLock {
        val current = refreshRemaining(storage.read(userId))
        val wallNow = clock.currentWallTimeMillis()
        val elapsedNow = clock.elapsedRealtimeMillis()
        val backendRemainingMs = (lockedUntilWallMs - wallNow).coerceAtLeast(0L)
        val backendElapsedUntil = if (backendRemainingMs > 0L) elapsedNow + backendRemainingMs else 0L
        val merged = ActivationLockoutSnapshot(
            failedAttempts = maxOf(current.failedAttempts, failedAttempts),
            lockoutTier = maxOf(current.lockoutTier, lockoutTier),
            lockUntilWallMs = maxOf(current.lockUntilWallMs, lockedUntilWallMs),
            lockUntilElapsedMs = maxOf(current.lockUntilElapsedMs, backendElapsedUntil),
            remainingLockSeconds = 0
        )
        val evaluated = refreshRemaining(merged)
        storage.write(userId, evaluated)
        _state.value = evaluated
        evaluated
    }

    suspend fun evaluateTick(): ActivationLockoutSnapshot = mutex.withLock {
        val current = _state.value
        if (current.lockUntilWallMs == 0L && current.lockUntilElapsedMs == 0L && current.remainingLockSeconds == 0) {
            return@withLock current
        }
        val evaluated = refreshRemaining(current)
        if (evaluated != current) {
            storage.write(userId, evaluated)
            _state.value = evaluated
        }
        evaluated
    }

    suspend fun recordFailure(): ActivationLockoutSnapshot = mutex.withLock {
        val base = refreshRemaining(storage.read(userId))
        if (base.isLockedOut) {
            _state.value = base
            return@withLock base
        }
        val nextFailures = base.failedAttempts + 1
        val nextSnapshot = if (nextFailures >= MAX_FAILED_ATTEMPTS) {
            val nextTier = base.lockoutTier + 1
            val durationSec = LOCKOUT_TIERS_SECONDS[(nextTier - 1).coerceAtMost(LOCKOUT_TIERS_SECONDS.lastIndex)]
            val durationMs = durationSec * 1000L
            ActivationLockoutSnapshot(
                failedAttempts = 0,
                lockoutTier = nextTier,
                lockUntilWallMs = clock.currentWallTimeMillis() + durationMs,
                lockUntilElapsedMs = clock.elapsedRealtimeMillis() + durationMs,
                remainingLockSeconds = durationSec.toInt()
            )
        } else {
            base.copy(
                failedAttempts = nextFailures,
                lockUntilWallMs = 0L,
                lockUntilElapsedMs = 0L,
                remainingLockSeconds = 0
            )
        }
        storage.write(userId, nextSnapshot)
        _state.value = nextSnapshot
        nextSnapshot
    }

    suspend fun resetOnSuccess() = mutex.withLock {
        storage.clear(userId)
        _state.value = ActivationLockoutSnapshot()
    }

    private fun refreshRemaining(snapshot: ActivationLockoutSnapshot): ActivationLockoutSnapshot {
        val wallNow = clock.currentWallTimeMillis()
        val elapsedNow = clock.elapsedRealtimeMillis()
        val wallRem = if (snapshot.lockUntilWallMs > 0L) (snapshot.lockUntilWallMs - wallNow).coerceAtLeast(0L) else 0L
        val elapsedRem = if (snapshot.lockUntilElapsedMs > 0L) (snapshot.lockUntilElapsedMs - elapsedNow).coerceAtLeast(0L) else 0L
        val effectiveRemMs = maxOf(wallRem, elapsedRem)
        val remSec = if (effectiveRemMs > 0L) ceil(effectiveRemMs / 1000.0).toInt().coerceAtLeast(1) else 0
        return if (remSec > 0) {
            snapshot.copy(remainingLockSeconds = remSec)
        } else if (snapshot.lockUntilWallMs > 0L || snapshot.lockUntilElapsedMs > 0L || snapshot.remainingLockSeconds > 0) {
            snapshot.copy(
                lockUntilWallMs = 0L,
                lockUntilElapsedMs = 0L,
                remainingLockSeconds = 0
            )
        } else {
            snapshot
        }
    }
}

private val Context.activationSecurityDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "activation_security_prefs"
)

private object ActivationKeyStoreCipher {
    private const val TAG = "ActivationCipher"
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "crochet_craft_activation_cache_key_v1"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_TAG_BITS = 128

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = (keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)?.secretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    fun seal(plaintext: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plaintext.toByteArray(StandardCharsets.UTF_8))
        return "${Base64.encodeToString(iv, Base64.NO_WRAP)}:${Base64.encodeToString(ciphertext, Base64.NO_WRAP)}"
    }

    fun unseal(payload: String): String? {
        val parts = payload.split(':', limit = 2)
        if (parts.size != 2) return null
        return try {
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val ciphertext = Base64.decode(parts[1], Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to unseal activation code entry", e)
            null
        }
    }
}

class DataStoreActivationRateLimitStorage(context: Context) : ActivationRateLimitStorage {
    private val appContext = context.applicationContext

    private fun failedKey(uid: String) = intPreferencesKey("act_failed_$uid")
    private fun tierKey(uid: String) = intPreferencesKey("act_tier_$uid")
    private fun untilWallKey(uid: String) = longPreferencesKey("act_until_wall_$uid")
    private fun untilElapsedKey(uid: String) = longPreferencesKey("act_until_elapsed_$uid")

    override suspend fun read(userId: String): ActivationLockoutSnapshot {
        val prefs = appContext.activationSecurityDataStore.data.first()
        return ActivationLockoutSnapshot(
            failedAttempts = prefs[failedKey(userId)] ?: 0,
            lockoutTier = prefs[tierKey(userId)] ?: 0,
            lockUntilWallMs = prefs[untilWallKey(userId)] ?: 0L,
            lockUntilElapsedMs = prefs[untilElapsedKey(userId)] ?: 0L
        )
    }

    override suspend fun write(userId: String, snapshot: ActivationLockoutSnapshot) {
        appContext.activationSecurityDataStore.edit { prefs ->
            prefs[failedKey(userId)] = snapshot.failedAttempts
            prefs[tierKey(userId)] = snapshot.lockoutTier
            prefs[untilWallKey(userId)] = snapshot.lockUntilWallMs
            prefs[untilElapsedKey(userId)] = snapshot.lockUntilElapsedMs
        }
    }

    override suspend fun clear(userId: String) {
        appContext.activationSecurityDataStore.edit { prefs ->
            prefs.remove(failedKey(userId))
            prefs.remove(tierKey(userId))
            prefs.remove(untilWallKey(userId))
            prefs.remove(untilElapsedKey(userId))
        }
    }
}

/**
 * Stores plaintext role activation codes strictly on the issuing Admin's device wrapped by AndroidKeyStore.
 * Plaintext codes are never uploaded to Firestore (only SHA-256 hashes and masked previews live in Firestore).
 */
class AdminIssuedCodeCache(context: Context) {
    private val appContext = context.applicationContext
    private fun codeKey(codeHash: String) = stringPreferencesKey("issued_role_code_$codeHash")

    suspend fun put(codeHash: String, plaintextCode: String) {
        if (codeHash.isBlank() || plaintextCode.isBlank()) return
        val sealed = ActivationKeyStoreCipher.seal(plaintextCode)
        appContext.activationSecurityDataStore.edit { prefs ->
            prefs[codeKey(codeHash)] = sealed
        }
    }

    suspend fun getAllForHashes(hashes: List<String>): Map<String, String> {
        if (hashes.isEmpty()) return emptyMap()
        val prefs = appContext.activationSecurityDataStore.data.first()
        val result = mutableMapOf<String, String>()
        hashes.forEach { hash ->
            val sealed = prefs[codeKey(hash)] ?: return@forEach
            ActivationKeyStoreCipher.unseal(sealed)?.let { plaintext ->
                result[hash] = plaintext
            }
        }
        return result
    }

    suspend fun remove(codeHash: String) {
        if (codeHash.isBlank()) return
        appContext.activationSecurityDataStore.edit { prefs ->
            prefs.remove(codeKey(codeHash))
        }
    }
}

fun createActivationRateLimiter(context: Context, userId: String): ActivationRateLimiter {
    return ActivationRateLimiter(
        userId = userId,
        storage = DataStoreActivationRateLimitStorage(context),
        clock = AndroidActivationAttemptClock()
    )
}
