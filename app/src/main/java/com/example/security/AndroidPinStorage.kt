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
import kotlinx.coroutines.flow.first
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private val Context.pinSecurityDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "pin_security_prefs"
)

class AndroidPinClock : PinClock {
    override fun currentWallTimeMillis(): Long = System.currentTimeMillis()
    override fun elapsedRealtimeMillis(): Long = SystemClock.elapsedRealtime()
}

/**
 * Wraps sensitive PIN metadata using AndroidKeyStore AES-256-GCM before persisting
 * in private DataStore preferences.
 */
private object AndroidKeyStoreCipher {
    private const val TAG = "AndroidKeyStoreCipher"
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "crochet_craft_pin_wrap_key_v1"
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
        val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
        val cipherB64 = Base64.encodeToString(ciphertext, Base64.NO_WRAP)
        return "$ivB64:$cipherB64"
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
            Log.w(TAG, "Failed to decrypt sealed PIN metadata", e)
            null
        }
    }
}

class DataStorePinStorage(context: Context) : PinStorage {
    private val appContext = context.applicationContext

    private fun hashKey(uid: String) = stringPreferencesKey("pin_hash_sealed_$uid")
    private fun failedKey(uid: String) = intPreferencesKey("pin_failed_$uid")
    private fun tierKey(uid: String) = intPreferencesKey("pin_tier_$uid")
    private fun createdWallKey(uid: String) = longPreferencesKey("pin_created_wall_$uid")
    private fun createdElapsedKey(uid: String) = longPreferencesKey("pin_created_elapsed_$uid")
    private fun untilWallKey(uid: String) = longPreferencesKey("pin_until_wall_$uid")
    private fun untilElapsedKey(uid: String) = longPreferencesKey("pin_until_elapsed_$uid")

    override suspend fun read(userId: String): PersistedPinRecord {
        val prefs = appContext.pinSecurityDataStore.data.first()
        val sealedHash = prefs[hashKey(userId)]
        val unsealedHash = sealedHash?.let { AndroidKeyStoreCipher.unseal(it) }
        return PersistedPinRecord(
            encodedHash = unsealedHash,
            failedAttempts = prefs[failedKey(userId)] ?: 0,
            lockoutTier = prefs[tierKey(userId)] ?: 0,
            lockCreatedWallMs = prefs[createdWallKey(userId)] ?: 0L,
            lockCreatedElapsedMs = prefs[createdElapsedKey(userId)] ?: 0L,
            lockUntilWallMs = prefs[untilWallKey(userId)] ?: 0L,
            lockUntilElapsedMs = prefs[untilElapsedKey(userId)] ?: 0L
        )
    }

    override suspend fun write(userId: String, record: PersistedPinRecord) {
        val sealed = record.encodedHash?.let { AndroidKeyStoreCipher.seal(it) }
        appContext.pinSecurityDataStore.edit { prefs ->
            if (sealed != null) {
                prefs[hashKey(userId)] = sealed
            } else {
                prefs.remove(hashKey(userId))
            }
            prefs[failedKey(userId)] = record.failedAttempts
            prefs[tierKey(userId)] = record.lockoutTier
            prefs[createdWallKey(userId)] = record.lockCreatedWallMs
            prefs[createdElapsedKey(userId)] = record.lockCreatedElapsedMs
            prefs[untilWallKey(userId)] = record.lockUntilWallMs
            prefs[untilElapsedKey(userId)] = record.lockUntilElapsedMs
        }
    }

    override suspend fun clear(userId: String) {
        appContext.pinSecurityDataStore.edit { prefs ->
            prefs.remove(hashKey(userId))
            prefs.remove(failedKey(userId))
            prefs.remove(tierKey(userId))
            prefs.remove(createdWallKey(userId))
            prefs.remove(createdElapsedKey(userId))
            prefs.remove(untilWallKey(userId))
            prefs.remove(untilElapsedKey(userId))
        }
    }
}

fun createPinSecurityCoordinator(context: Context, userId: String): PinSecurityCoordinator {
    return PinSecurityCoordinator(
        userId = userId,
        storage = DataStorePinStorage(context),
        clock = AndroidPinClock(),
        sessionCache = ProcessPinSessionCache
    )
}
