package com.example.security

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import java.security.KeyStore
import java.security.Security
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Production-grade Encrypted Storage backed by Android KeyStore (AES-256-GCM).
 * Implements strict cryptographic try-catch fallback: if KeyStore initialization or decryption fails,
 * drops back to an ephemeral, memory-only secure token map rather than falling back to unencrypted disk cache.
 */
class EncryptedSessionStorage(context: Context) {

    companion object {
        private const val TAG = "EncryptedSessionStorage"
        private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        private const val KEY_ALIAS = "devbhasha_master_key_v1"
        private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_LENGTH = 128
        private const val IV_SIZE = 12
        private const val PREFS_FILE = "devbhasha_encrypted_session_vault"

        @Volatile
        private var instance: EncryptedSessionStorage? = null

        fun getInstance(context: Context): EncryptedSessionStorage {
            return instance ?: synchronized(this) {
                instance ?: EncryptedSessionStorage(context.applicationContext ?: context).also { instance = it }
            }
        }
    }

    private val appContext: Context = context.applicationContext ?: context
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences(PREFS_FILE, Context.MODE_PRIVATE)

    // Ephemeral memory-only secure fallback map when KeyStore corruption or runtime exception occurs
    private val memoryFallbackMap = ConcurrentHashMap<String, String>()
    private val isKeyStoreHealthy = AtomicBoolean(true)
    private val keyLock = Any()

    @Volatile
    private var cachedMasterKey: SecretKey? = null

    @Volatile
    private var lastKeyStoreInitError: Throwable? = null

    private val warmupScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    init {
        warmUpAsync()
    }

    /**
     * Warms up the Android KeyStore master key off the main thread so cold start
     * never blocks on Binder / hardware keystore calls.
     */
    fun warmUpAsync() {
        warmupScope.launch {
            runCatching { getSecretKey() }
                .onFailure { Log.e(TAG, "Background KeyStore warm-up failed", it) }
        }
    }

    /**
     * Suspends on [Dispatchers.IO] until the Android KeyStore master key is loaded or created.
     */
    suspend fun awaitMasterKeyReady(): Boolean = kotlinx.coroutines.withContext(Dispatchers.IO) {
        getSecretKey() != null
    }

    /**
     * Synchronously ensures the Android KeyStore master key is loaded or created.
     * Prefer [awaitMasterKeyReady] when called from the main thread.
     */
    fun ensureMasterKeyExists(): Boolean = getSecretKey() != null

    /**
     * Ensures an AES-256 master key exists in the Android KeyStore and returns it.
     * Caller must hold [keyLock]. Marks isKeyStoreHealthy = false on failure.
     */
    private fun loadOrCreateMasterKeyLocked(): SecretKey? {
        cachedMasterKey?.let { return it }
        return try {
            val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
            if (!keyStore.containsAlias(KEY_ALIAS)) {
                val keyGenerator = KeyGenerator.getInstance(
                    KeyProperties.KEY_ALGORITHM_AES,
                    KEYSTORE_PROVIDER
                )
                val spec = KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .setRandomizedEncryptionRequired(true)
                    .build()

                keyGenerator.init(spec)
                keyGenerator.generateKey()
                Log.d(TAG, "Hardware-backed master key generated successfully in KeyStore")
            }
            val entry = keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry
            val key = entry?.secretKey
            isKeyStoreHealthy.set(key != null)
            if (key != null) {
                lastKeyStoreInitError = null
            }
            cachedMasterKey = key
            key
        } catch (t: Throwable) {
            Log.e(TAG, "Critical Security Error: KeyStore initialization failed. Engaging memory-only fallback.", t)
            lastKeyStoreInitError = t
            isKeyStoreHealthy.set(false)
            null
        }
    }

    private val ephemeralFallbackKey: SecretKey by lazy {
        val keyGen = KeyGenerator.getInstance("AES")
        keyGen.init(256)
        keyGen.generateKey()
    }

    private fun getSecretKey(): SecretKey? {
        cachedMasterKey?.let { return it }
        return synchronized(keyLock) {
            loadOrCreateMasterKeyLocked()
        }
    }

    private fun encryptWithKey(plainText: String, key: SecretKey): String {
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv ?: throw IllegalStateException("Cipher failed to generate IV")
        val cipherBytes = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))

        val combined = ByteArray(iv.size + cipherBytes.size)
        System.arraycopy(iv, 0, combined, 0, iv.size)
        System.arraycopy(cipherBytes, 0, combined, iv.size, cipherBytes.size)

        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    private fun decryptWithKey(encryptedBase64: String, key: SecretKey): String {
        val combined = Base64.decode(encryptedBase64, Base64.NO_WRAP)
        require(combined.size > IV_SIZE) { "Invalid ciphertext length" }

        val iv = ByteArray(IV_SIZE)
        val cipherBytes = ByteArray(combined.size - IV_SIZE)

        System.arraycopy(combined, 0, iv, 0, IV_SIZE)
        System.arraycopy(combined, IV_SIZE, cipherBytes, 0, cipherBytes.size)

        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        val spec = GCMParameterSpec(GCM_TAG_LENGTH, iv)
        cipher.init(Cipher.DECRYPT_MODE, key, spec)

        val plainBytes = cipher.doFinal(cipherBytes)
        return String(plainBytes, Charsets.UTF_8)
    }

    private fun encryptInternal(plainText: String): Pair<String, Boolean> {
        if (plainText.isEmpty()) return "" to isKeyStoreHealthy.get()
        val secretKey = getSecretKey()
        if (secretKey != null) {
            try {
                return encryptWithKey(plainText, secretKey) to true
            } catch (e: Exception) {
                Log.e(TAG, "KeyStore encryption exception encountered. Using ephemeral in-memory AES-256-GCM key.", e)
                cachedMasterKey = null
                isKeyStoreHealthy.set(false)
            }
        }
        return try {
            encryptWithKey(plainText, ephemeralFallbackKey) to false
        } catch (e: Exception) {
            Log.e(TAG, "Ephemeral AES-256-GCM encryption failed", e)
            "" to false
        }
    }

    /**
     * Encrypts plaintext using AES-256-GCM with a random 12-byte IV.
     * Returns Base64-encoded string: [12 bytes IV] + [Ciphertext + Auth Tag]
     */
    fun encrypt(plainText: String): String = encryptInternal(plainText).first

    private sealed interface DecryptOutcome {
        data class Success(val plaintext: String) : DecryptOutcome
        data class PermanentFailure(val cause: Throwable) : DecryptOutcome
        data class TransientFailure(val cause: Throwable?) : DecryptOutcome
    }

    private fun decryptDetailed(encryptedBase64: String): DecryptOutcome {
        if (encryptedBase64.isEmpty()) {
            return DecryptOutcome.TransientFailure(null)
        }
        if (encryptedBase64.startsWith("MEM_FALLBACK:")) {
            Log.w(TAG, "Rejecting legacy unencrypted MEM_FALLBACK entry")
            return DecryptOutcome.PermanentFailure(IllegalArgumentException("Legacy unencrypted MEM_FALLBACK entry"))
        }

        val hardwareKey = getSecretKey()
        if (hardwareKey != null) {
            return try {
                DecryptOutcome.Success(decryptWithKey(encryptedBase64, hardwareKey))
            } catch (e: KeyPermanentlyInvalidatedException) {
                Log.w(TAG, "Hardware KeyStore key permanently invalidated; deleting alias for regeneration.", e)
                runCatching {
                    val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
                    if (keyStore.containsAlias(KEY_ALIAS)) {
                        keyStore.deleteEntry(KEY_ALIAS)
                    }
                }
                DecryptOutcome.PermanentFailure(e)
            } catch (e: AEADBadTagException) {
                val fallbackPlain = runCatching {
                    decryptWithKey(encryptedBase64, ephemeralFallbackKey)
                }.getOrNull()
                if (fallbackPlain != null) {
                    DecryptOutcome.Success(fallbackPlain)
                } else {
                    Log.w(TAG, "AES-GCM tag mismatch; ciphertext corrupted or tampered.", e)
                    DecryptOutcome.PermanentFailure(e)
                }
            } catch (t: Throwable) {
                Log.e(TAG, "Transient KeyStore/cipher decryption failure; keeping persisted entry.", t)
                DecryptOutcome.TransientFailure(t)
            }
        }

        // Only probe ephemeralFallbackKey on JVM/test environments where AndroidKeyStore does not exist.
        // On real Android devices where KeyStore transiently fails to load, never delete persisted prefs.
        if (Security.getProvider(KEYSTORE_PROVIDER) == null) {
            return try {
                DecryptOutcome.Success(decryptWithKey(encryptedBase64, ephemeralFallbackKey))
            } catch (e: AEADBadTagException) {
                Log.w(TAG, "AES-GCM tag mismatch on fallback key; entry corrupted.", e)
                DecryptOutcome.PermanentFailure(e)
            } catch (t: Throwable) {
                Log.e(TAG, "Decryption failure detected; failing closed.", t)
                DecryptOutcome.TransientFailure(t)
            }
        }

        Log.w(TAG, "Hardware KeyStore temporarily unavailable; failing closed without deleting persisted entry.", lastKeyStoreInitError)
        return DecryptOutcome.TransientFailure(lastKeyStoreInitError)
    }

    /**
     * Decrypts Base64-encoded AES-256-GCM ciphertext using the extracted 12-byte IV.
     * Returns null (fail-closed) when ciphertext is empty, legacy plaintext, or fails authentication.
     */
    fun decryptOrNull(encryptedBase64: String): String? =
        when (val outcome = decryptDetailed(encryptedBase64)) {
            is DecryptOutcome.Success -> outcome.plaintext
            is DecryptOutcome.PermanentFailure,
            is DecryptOutcome.TransientFailure -> null
        }

    /**
     * Decrypts Base64-encoded AES-256-GCM ciphertext using the extracted 12-byte IV.
     * Never returns raw Base64 ciphertext on failure; returns empty string instead.
     */
    fun decrypt(encryptedBase64: String): String = decryptOrNull(encryptedBase64).orEmpty()

    fun hasStoredKey(key: String): Boolean =
        memoryFallbackMap.containsKey(key) || prefs.contains(key)

    fun putSecureString(key: String, value: String) {
        if (value.isEmpty()) {
            remove(key)
            return
        }
        val (encrypted, usedHardwareKey) = encryptInternal(value)
        if (encrypted.isEmpty()) return
        if (usedHardwareKey) {
            memoryFallbackMap.remove(key)
            prefs.edit().putString(key, encrypted).apply()
        } else {
            memoryFallbackMap[key] = encrypted
        }
    }

    fun getSecureStringOrNull(key: String): String? {
        memoryFallbackMap[key]?.let { cipherText ->
            return decryptOrNull(cipherText) ?: run {
                memoryFallbackMap.remove(key)
                Log.w(TAG, "Cleared corrupted in-memory encrypted entry for key '$key'")
                null
            }
        }
        val stored = prefs.getString(key, null) ?: return null
        if (stored.startsWith("MEM_FALLBACK:")) {
            prefs.edit().remove(key).apply()
            Log.w(TAG, "Cleared legacy unencrypted entry for key '$key'")
            return null
        }
        return when (val outcome = decryptDetailed(stored)) {
            is DecryptOutcome.Success -> outcome.plaintext
            is DecryptOutcome.PermanentFailure -> {
                prefs.edit().remove(key).apply()
                Log.w(TAG, "Cleared corrupted or permanently invalidated encrypted entry for key '$key'", outcome.cause)
                null
            }
            is DecryptOutcome.TransientFailure -> {
                Log.w(TAG, "Transient decryption failure for key '$key'; preserving persisted entry.", outcome.cause)
                null
            }
        }
    }

    fun getSecureString(key: String, defaultValue: String = ""): String =
        getSecureStringOrNull(key) ?: defaultValue

    fun putSecureBoolean(key: String, value: Boolean) {
        putSecureString(key, value.toString())
    }

    fun getSecureBooleanOrNull(key: String): Boolean? {
        val str = getSecureStringOrNull(key) ?: return null
        return str.toBooleanStrictOrNull() ?: run {
            remove(key)
            Log.w(TAG, "Cleared invalid boolean entry for key '$key'")
            null
        }
    }

    fun getSecureBoolean(key: String, defaultValue: Boolean = false): Boolean =
        getSecureBooleanOrNull(key) ?: defaultValue

    fun remove(key: String) {
        memoryFallbackMap.remove(key)
        prefs.edit().remove(key).apply()
    }

    fun clearAll() {
        memoryFallbackMap.clear()
        prefs.edit().clear().apply()
    }
}
