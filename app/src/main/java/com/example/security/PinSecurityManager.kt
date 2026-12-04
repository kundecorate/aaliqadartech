package com.example.security

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Pure JVM cryptographic PIN hashing and policy validation using PBKDF2-HMAC-SHA256.
 * Never stores or logs plaintext PINs.
 */
object PinHasher {
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val FORMAT_VERSION = "v1"
    const val DEFAULT_ITERATIONS = 310_000
    private const val SALT_BYTES = 16
    private const val KEY_BITS = 256
    private const val BASE64_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"

    private val FOUR_DIGIT_REGEX = Regex("^\\d{4}$")

    private val COMMON_WEAK_PINS = setOf(
        "0123", "1234", "2345", "3456", "4567", "5678", "6789",
        "9876", "8765", "7654", "6543", "5432", "4321", "3210",
        "1212", "2121", "1122", "2211", "0011", "1100", "2020",
        "2024", "2025", "2026", "2580", "0852", "1379"
    )

    private val random = SecureRandom()

    fun validatePinFormatAndStrength(pin: String): String? {
        if (!FOUR_DIGIT_REGEX.matches(pin)) {
            return "PIN must be exactly 4 digits."
        }
        if (pin.all { it == pin[0] }) {
            return "Avoid repeating the same digit."
        }
        if (pin in COMMON_WEAK_PINS) {
            return "PIN is too easy to guess. Choose a less common 4-digit combination."
        }
        return null
    }

    fun isFourDigits(pin: String): Boolean = FOUR_DIGIT_REGEX.matches(pin)

    fun hashPin(pin: String, iterations: Int = DEFAULT_ITERATIONS): String {
        require(isFourDigits(pin)) { "PIN must be exactly 4 digits." }
        val salt = ByteArray(SALT_BYTES)
        random.nextBytes(salt)
        val derived = deriveKey(pin.toCharArray(), salt, iterations)
        val saltB64 = encodeBase64(salt)
        val hashB64 = encodeBase64(derived)
        derived.fill(0)
        return "$FORMAT_VERSION$$iterations$$saltB64$$hashB64"
    }

    fun verifyPin(pin: String, encodedHash: String): Boolean {
        if (!isFourDigits(pin)) return false
        val parts = encodedHash.split('$')
        if (parts.size != 4 || parts[0] != FORMAT_VERSION) return false
        val iterations = parts[1].toIntOrNull()?.takeIf { it in 10_000..1_000_000 } ?: return false
        return try {
            val salt = decodeBase64(parts[2])
            val expectedHash = decodeBase64(parts[3])
            val candidateHash = deriveKey(pin.toCharArray(), salt, iterations)
            val matches = MessageDigest.isEqual(expectedHash, candidateHash)
            candidateHash.fill(0)
            matches
        } catch (_: IllegalArgumentException) {
            false
        }
    }

    private fun encodeBase64(input: ByteArray): String {
        if (input.isEmpty()) return ""
        val out = StringBuilder(((input.size + 2) / 3) * 4)
        var i = 0
        while (i < input.size) {
            val b0 = input[i].toInt() and 0xFF
            val hasB1 = i + 1 < input.size
            val hasB2 = i + 2 < input.size
            val b1 = if (hasB1) input[i + 1].toInt() and 0xFF else 0
            val b2 = if (hasB2) input[i + 2].toInt() and 0xFF else 0
            val triplet = (b0 shl 16) or (b1 shl 8) or b2
            out.append(BASE64_ALPHABET[(triplet ushr 18) and 0x3F])
            out.append(BASE64_ALPHABET[(triplet ushr 12) and 0x3F])
            out.append(if (hasB1) BASE64_ALPHABET[(triplet ushr 6) and 0x3F] else '=')
            out.append(if (hasB2) BASE64_ALPHABET[triplet and 0x3F] else '=')
            i += 3
        }
        return out.toString()
    }

    private fun decodeBase64(encoded: String): ByteArray {
        val clean = encoded.trim()
        if (clean.isEmpty()) return ByteArray(0)
        if (clean.length % 4 != 0) throw IllegalArgumentException("Invalid Base64 length")
        val padding = when {
            clean.endsWith("==") -> 2
            clean.endsWith("=") -> 1
            else -> 0
        }
        val outLen = (clean.length / 4) * 3 - padding
        val out = ByteArray(outLen)
        var outIdx = 0
        var i = 0
        while (i < clean.length) {
            val c0 = decodeBase64Char(clean[i])
            val c1 = decodeBase64Char(clean[i + 1])
            val isPad2 = clean[i + 2] == '='
            val isPad3 = clean[i + 3] == '='
            val c2 = if (isPad2) 0 else decodeBase64Char(clean[i + 2])
            val c3 = if (isPad3) 0 else decodeBase64Char(clean[i + 3])
            if (isPad2 && !isPad3) throw IllegalArgumentException("Invalid Base64 padding")
            val triplet = (c0 shl 18) or (c1 shl 12) or (c2 shl 6) or c3
            if (outIdx < outLen) out[outIdx++] = ((triplet ushr 16) and 0xFF).toByte()
            if (!isPad2 && outIdx < outLen) out[outIdx++] = ((triplet ushr 8) and 0xFF).toByte()
            if (!isPad3 && outIdx < outLen) out[outIdx++] = (triplet and 0xFF).toByte()
            i += 4
        }
        return out
    }

    private fun decodeBase64Char(ch: Char): Int = when (ch) {
        in 'A'..'Z' -> ch - 'A'
        in 'a'..'z' -> ch - 'a' + 26
        in '0'..'9' -> ch - '0' + 52
        '+' -> 62
        '/' -> 63
        else -> throw IllegalArgumentException("Invalid Base64 char: $ch")
    }

    private fun deriveKey(chars: CharArray, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(chars, salt, iterations, KEY_BITS)
        return try {
            SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
            chars.fill('\u0000')
        }
    }
}

interface PinClock {
    fun currentWallTimeMillis(): Long
    fun elapsedRealtimeMillis(): Long
}

data class PersistedPinRecord(
    val encodedHash: String? = null,
    val failedAttempts: Int = 0,
    val lockoutTier: Int = 0,
    val lockCreatedWallMs: Long = 0L,
    val lockCreatedElapsedMs: Long = 0L,
    val lockUntilWallMs: Long = 0L,
    val lockUntilElapsedMs: Long = 0L
)

interface PinStorage {
    suspend fun read(userId: String): PersistedPinRecord
    suspend fun write(userId: String, record: PersistedPinRecord)
    suspend fun clear(userId: String)
}

class InMemoryPinStorage : PinStorage {
    private val records = mutableMapOf<String, PersistedPinRecord>()
    override suspend fun read(userId: String): PersistedPinRecord = records[userId] ?: PersistedPinRecord()
    override suspend fun write(userId: String, record: PersistedPinRecord) {
        records[userId] = record
    }
    override suspend fun clear(userId: String) {
        records.remove(userId)
    }
}

interface PinSessionCache {
    fun getExpiryElapsedMs(userId: String): Long?
    fun setExpiryElapsedMs(userId: String, expiresAtElapsedMs: Long)
    fun clear(userId: String)
    fun clearAll()
}

class InMemoryPinSessionCache : PinSessionCache {
    private val lock = Any()
    private val sessions = mutableMapOf<String, Long>()

    override fun getExpiryElapsedMs(userId: String): Long? = synchronized(lock) { sessions[userId] }
    override fun setExpiryElapsedMs(userId: String, expiresAtElapsedMs: Long) {
        synchronized(lock) { sessions[userId] = expiresAtElapsedMs }
    }
    override fun clear(userId: String) {
        synchronized(lock) { sessions.remove(userId) }
    }
    override fun clearAll() {
        synchronized(lock) { sessions.clear() }
    }
}

/**
 * Lives strictly in process RAM so unlocked sessions survive Activity/ViewModel recreation
 * while the app stays in device memory, and automatically vanish when the OS clears the app
 * from memory or when the user locks/signs out.
 */
object ProcessPinSessionCache : PinSessionCache by InMemoryPinSessionCache()

sealed interface PinSecurityState {
    data object Loading : PinSecurityState
    data object NeedsSetup : PinSecurityState
    data class Locked(
        val failedAttempts: Int,
        val maxAttemptsPerTier: Int,
        val lockoutRemainingSeconds: Long,
        val errorMessage: String? = null
    ) : PinSecurityState
    data class Unlocked(
        val sessionRemainingSeconds: Long
    ) : PinSecurityState
}

sealed interface PinActionResult {
    data object Success : PinActionResult
    data class Failure(val message: String, val lockoutRemainingSeconds: Long = 0L) : PinActionResult
}

/**
 * Coordinates 4-digit PIN creation, verification, lockout cooldowns,
 * and session expiry for a signed-in user while the app remains in device memory.
 */
class PinSecurityCoordinator(
    private val userId: String,
    private val storage: PinStorage,
    private val clock: PinClock,
    private val cpuDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val hashIterations: Int = PinHasher.DEFAULT_ITERATIONS,
    val sessionTimeoutMillis: Long = DEFAULT_SESSION_TIMEOUT_MS,
    private val sessionCache: PinSessionCache = InMemoryPinSessionCache()
) {
    companion object {
        const val MAX_ATTEMPTS_BEFORE_LOCKOUT = 5
        const val DEFAULT_SESSION_TIMEOUT_MS = 4L * 60L * 60L * 1000L // 4 hours in device memory
        private const val ACTIVITY_REFRESH_THROTTLE_MS = 15_000L
        private val LOCKOUT_DURATIONS_MS = longArrayOf(
            60_000L,     // Tier 1: 1 minute
            300_000L,    // Tier 2: 5 minutes
            900_000L     // Tier 3+: 15 minutes
        )
    }

    private val mutex = Mutex()
    private val _state = MutableStateFlow<PinSecurityState>(PinSecurityState.Loading)
    val state: StateFlow<PinSecurityState> = _state.asStateFlow()

    private var cachedRecord: PersistedPinRecord = PersistedPinRecord()
    private var sessionUnlocked: Boolean = false
    private var sessionExpiresAtElapsedMs: Long = 0L
    private var lastActivityRefreshElapsedMs: Long = 0L

    suspend fun initialize() {
        mutex.withLock {
            cachedRecord = storage.read(userId)
            val nowElapsed = clock.elapsedRealtimeMillis()
            val cachedExpiry = sessionCache.getExpiryElapsedMs(userId)
            if (!cachedRecord.encodedHash.isNullOrBlank() &&
                cachedExpiry != null &&
                nowElapsed < cachedExpiry
            ) {
                sessionUnlocked = true
                sessionExpiresAtElapsedMs = cachedExpiry
                lastActivityRefreshElapsedMs = nowElapsed
            } else {
                sessionCache.clear(userId)
                sessionUnlocked = false
                sessionExpiresAtElapsedMs = 0L
            }
            emitCurrentState(errorMessage = null)
        }
    }

    suspend fun setupPin(newPin: String, confirmPin: String): PinActionResult = mutex.withLock {
        val validationError = PinHasher.validatePinFormatAndStrength(newPin)
        if (validationError != null) {
            return@withLock PinActionResult.Failure(validationError)
        }
        if (newPin != confirmPin) {
            return@withLock PinActionResult.Failure("PINs do not match. Enter the same 4 digits.")
        }

        val encodedHash = withContext(cpuDispatcher) {
            PinHasher.hashPin(newPin, hashIterations)
        }
        val cleanRecord = PersistedPinRecord(encodedHash = encodedHash)
        storage.write(userId, cleanRecord)
        cachedRecord = cleanRecord
        startFreshSession()
        emitCurrentState(errorMessage = null)
        PinActionResult.Success
    }

    suspend fun verifyPin(candidatePin: String): PinActionResult = mutex.withLock {
        val record = cachedRecord
        val existingHash = record.encodedHash
        if (existingHash.isNullOrBlank()) {
            sessionUnlocked = false
            emitCurrentState(errorMessage = null)
            return@withLock PinActionResult.Failure("No security PIN configured. Please create one.")
        }

        val remainingLockMs = computeRemainingLockoutMs(record)
        if (remainingLockMs > 0L) {
            val secs = millisToSecondsCeil(remainingLockMs)
            val msg = "Too many attempts. Try again in ${formatDurationSeconds(secs)}."
            emitCurrentState(errorMessage = msg)
            return@withLock PinActionResult.Failure(msg, secs)
        }

        if (!PinHasher.isFourDigits(candidatePin)) {
            val msg = "Enter a 4-digit PIN."
            emitCurrentState(errorMessage = msg)
            return@withLock PinActionResult.Failure(msg)
        }

        val matches = withContext(cpuDispatcher) {
            PinHasher.verifyPin(candidatePin, existingHash)
        }

        if (matches) {
            val resetRecord = record.copy(
                failedAttempts = 0,
                lockoutTier = 0,
                lockCreatedWallMs = 0L,
                lockCreatedElapsedMs = 0L,
                lockUntilWallMs = 0L,
                lockUntilElapsedMs = 0L
            )
            storage.write(userId, resetRecord)
            cachedRecord = resetRecord
            startFreshSession()
            emitCurrentState(errorMessage = null)
            return@withLock PinActionResult.Success
        }

        val nextFailed = record.failedAttempts + 1
        if (nextFailed >= MAX_ATTEMPTS_BEFORE_LOCKOUT) {
            val nextTier = (record.lockoutTier + 1).coerceAtLeast(1)
            val durationMs = lockoutDurationForTier(nextTier)
            val nowWall = clock.currentWallTimeMillis()
            val nowElapsed = clock.elapsedRealtimeMillis()
            val lockedRecord = record.copy(
                failedAttempts = 0,
                lockoutTier = nextTier,
                lockCreatedWallMs = nowWall,
                lockCreatedElapsedMs = nowElapsed,
                lockUntilWallMs = nowWall + durationMs,
                lockUntilElapsedMs = nowElapsed + durationMs
            )
            storage.write(userId, lockedRecord)
            cachedRecord = lockedRecord
            sessionUnlocked = false
            val secs = millisToSecondsCeil(durationMs)
            val msg = "Too many incorrect PINs. Locked for ${formatDurationSeconds(secs)}."
            emitCurrentState(errorMessage = msg)
            PinActionResult.Failure(msg, secs)
        } else {
            val updated = record.copy(failedAttempts = nextFailed)
            storage.write(userId, updated)
            cachedRecord = updated
            val remainingAttempts = MAX_ATTEMPTS_BEFORE_LOCKOUT - nextFailed
            val msg = "Incorrect PIN. $remainingAttempts ${if (remainingAttempts == 1) "attempt" else "attempts"} left."
            emitCurrentState(errorMessage = msg)
            PinActionResult.Failure(msg)
        }
    }

    suspend fun changePin(currentPin: String, newPin: String, confirmPin: String): PinActionResult = mutex.withLock {
        val record = cachedRecord
        val existingHash = record.encodedHash
            ?: return@withLock PinActionResult.Failure("No security PIN configured.")

        val remainingLockMs = computeRemainingLockoutMs(record)
        if (remainingLockMs > 0L) {
            val secs = millisToSecondsCeil(remainingLockMs)
            return@withLock PinActionResult.Failure(
                "Locked out. Try again in ${formatDurationSeconds(secs)}.",
                secs
            )
        }

        if (!PinHasher.isFourDigits(currentPin)) {
            return@withLock PinActionResult.Failure("Enter your current 4-digit PIN.")
        }

        val currentMatches = withContext(cpuDispatcher) {
            PinHasher.verifyPin(currentPin, existingHash)
        }
        if (!currentMatches) {
            val nextFailed = record.failedAttempts + 1
            if (nextFailed >= MAX_ATTEMPTS_BEFORE_LOCKOUT) {
                val nextTier = (record.lockoutTier + 1).coerceAtLeast(1)
                val durationMs = lockoutDurationForTier(nextTier)
                val nowWall = clock.currentWallTimeMillis()
                val nowElapsed = clock.elapsedRealtimeMillis()
                val lockedRecord = record.copy(
                    failedAttempts = 0,
                    lockoutTier = nextTier,
                    lockCreatedWallMs = nowWall,
                    lockCreatedElapsedMs = nowElapsed,
                    lockUntilWallMs = nowWall + durationMs,
                    lockUntilElapsedMs = nowElapsed + durationMs
                )
                storage.write(userId, lockedRecord)
                cachedRecord = lockedRecord
                sessionUnlocked = false
                val secs = millisToSecondsCeil(durationMs)
                val msg = "Too many incorrect PINs. Session locked for ${formatDurationSeconds(secs)}."
                emitCurrentState(errorMessage = msg)
                return@withLock PinActionResult.Failure(msg, secs)
            } else {
                val updated = record.copy(failedAttempts = nextFailed)
                storage.write(userId, updated)
                cachedRecord = updated
                val left = MAX_ATTEMPTS_BEFORE_LOCKOUT - nextFailed
                return@withLock PinActionResult.Failure("Current PIN is incorrect ($left attempts left).")
            }
        }

        if (currentPin == newPin) {
            return@withLock PinActionResult.Failure("New PIN must be different from your current PIN.")
        }
        val validationError = PinHasher.validatePinFormatAndStrength(newPin)
        if (validationError != null) {
            return@withLock PinActionResult.Failure(validationError)
        }
        if (newPin != confirmPin) {
            return@withLock PinActionResult.Failure("New PINs do not match.")
        }

        val newHash = withContext(cpuDispatcher) {
            PinHasher.hashPin(newPin, hashIterations)
        }
        val cleanRecord = PersistedPinRecord(encodedHash = newHash)
        storage.write(userId, cleanRecord)
        cachedRecord = cleanRecord
        startFreshSession()
        emitCurrentState(errorMessage = null)
        PinActionResult.Success
    }

    suspend fun lockNow() {
        mutex.withLock {
            sessionUnlocked = false
            sessionExpiresAtElapsedMs = 0L
            sessionCache.clear(userId)
            emitCurrentState(errorMessage = null)
        }
    }

    /**
     * Checks whether the in-memory session or lockout countdown has progressed.
     * Returns true if currently unlocked, false if locked or needs setup.
     */
    suspend fun evaluateTickAndSession(): Boolean = mutex.withLock {
        if (cachedRecord.encodedHash.isNullOrBlank()) {
            sessionUnlocked = false
            sessionCache.clear(userId)
            emitCurrentState(errorMessage = null)
            return@withLock false
        }
        if (sessionUnlocked && clock.elapsedRealtimeMillis() >= sessionExpiresAtElapsedMs) {
            sessionUnlocked = false
            sessionExpiresAtElapsedMs = 0L
            sessionCache.clear(userId)
            emitCurrentState(errorMessage = "Session expired after extended inactivity. Enter PIN to continue.")
            return@withLock false
        }
        emitCurrentState(
            errorMessage = (_state.value as? PinSecurityState.Locked)?.errorMessage
        )
        sessionUnlocked
    }

    /**
     * Refreshes the in-memory session timer while actively using the app (throttled).
     */
    suspend fun touchSessionActivity(force: Boolean = false) {
        mutex.withLock {
            if (!sessionUnlocked) return@withLock
            val nowElapsed = clock.elapsedRealtimeMillis()
            if (nowElapsed >= sessionExpiresAtElapsedMs) {
                sessionUnlocked = false
                sessionExpiresAtElapsedMs = 0L
                sessionCache.clear(userId)
                emitCurrentState(errorMessage = "Session expired after extended inactivity. Enter PIN to continue.")
                return@withLock
            }
            if (force || (nowElapsed - lastActivityRefreshElapsedMs) >= ACTIVITY_REFRESH_THROTTLE_MS) {
                sessionExpiresAtElapsedMs = nowElapsed + sessionTimeoutMillis
                lastActivityRefreshElapsedMs = nowElapsed
                sessionCache.setExpiryElapsedMs(userId, sessionExpiresAtElapsedMs)
                emitCurrentState(errorMessage = null)
            }
        }
    }

    /**
     * Clears the PIN only after fresh Google re-authentication succeeds so the user
     * can set a replacement 4-digit PIN.
     */
    suspend fun resetPinAfterReauthentication() {
        mutex.withLock {
            storage.clear(userId)
            cachedRecord = PersistedPinRecord()
            sessionUnlocked = false
            sessionExpiresAtElapsedMs = 0L
            sessionCache.clear(userId)
            emitCurrentState(errorMessage = null)
        }
    }

    private fun startFreshSession() {
        val nowElapsed = clock.elapsedRealtimeMillis()
        sessionUnlocked = true
        sessionExpiresAtElapsedMs = nowElapsed + sessionTimeoutMillis
        lastActivityRefreshElapsedMs = nowElapsed
        sessionCache.setExpiryElapsedMs(userId, sessionExpiresAtElapsedMs)
    }

    private fun emitCurrentState(errorMessage: String?) {
        val record = cachedRecord
        if (record.encodedHash.isNullOrBlank()) {
            _state.value = PinSecurityState.NeedsSetup
            return
        }
        if (sessionUnlocked) {
            val remainingMs = (sessionExpiresAtElapsedMs - clock.elapsedRealtimeMillis()).coerceAtLeast(0L)
            if (remainingMs > 0L) {
                _state.value = PinSecurityState.Unlocked(
                    sessionRemainingSeconds = millisToSecondsCeil(remainingMs)
                )
                return
            } else {
                sessionUnlocked = false
            }
        }
        val lockRemainingMs = computeRemainingLockoutMs(record)
        val lockRemainingSeconds = millisToSecondsCeil(lockRemainingMs)
        val cleanedError = if (lockRemainingSeconds == 0L && errorMessage?.startsWith("Too many") == true) {
            null
        } else {
            errorMessage
        }
        _state.value = PinSecurityState.Locked(
            failedAttempts = record.failedAttempts,
            maxAttemptsPerTier = MAX_ATTEMPTS_BEFORE_LOCKOUT,
            lockoutRemainingSeconds = lockRemainingSeconds,
            errorMessage = cleanedError
        )
    }

    private fun computeRemainingLockoutMs(record: PersistedPinRecord): Long {
        if (record.lockUntilElapsedMs <= 0L && record.lockUntilWallMs <= 0L) return 0L
        val tierDuration = lockoutDurationForTier(record.lockoutTier)
        val nowElapsed = clock.elapsedRealtimeMillis()
        val nowWall = clock.currentWallTimeMillis()

        // Within same boot cycle: rely on monotonic elapsed time so wall-clock rollback cannot bypass.
        if (record.lockCreatedElapsedMs > 0L && nowElapsed >= record.lockCreatedElapsedMs) {
            return (record.lockUntilElapsedMs - nowElapsed).coerceIn(0L, tierDuration)
        }

        // Across device reboot: elapsedRealtime resets, so compare against wall-clock time,
        // defending against backwards clock tampering.
        if (record.lockCreatedWallMs > 0L && nowWall < record.lockCreatedWallMs) {
            return tierDuration
        }
        return (record.lockUntilWallMs - nowWall).coerceIn(0L, tierDuration)
    }

    private fun lockoutDurationForTier(tier: Int): Long {
        if (tier <= 0) return 0L
        val index = (tier - 1).coerceAtMost(LOCKOUT_DURATIONS_MS.lastIndex)
        return LOCKOUT_DURATIONS_MS[index]
    }

    private fun millisToSecondsCeil(ms: Long): Long {
        if (ms <= 0L) return 0L
        return (ms + 999L) / 1000L
    }

    private fun formatDurationSeconds(totalSeconds: Long): String {
        val mins = totalSeconds / 60L
        val secs = totalSeconds % 60L
        return if (mins > 0L) "${mins}m ${secs.toString().padStart(2, '0')}s" else "${secs}s"
    }
}
