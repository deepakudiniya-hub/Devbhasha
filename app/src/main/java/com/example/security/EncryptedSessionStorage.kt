package com.example.security

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import java.security.KeyStore
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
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
            if (key != null) {
                cachedMasterKey = key
                isKeyStoreHealthy.set(true)
            } else {
                isKeyStoreHealthy.set(false)
            }
            key
        } catch (t: Throwable) {
            Log.e(TAG, "Critical Security Error: KeyStore initialization failed. Engaging memory-only fallback.", t)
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

    /**
     * Decrypts Base64-encoded AES-256-GCM ciphertext using the extracted 12-byte IV.
     */
    fun decrypt(encryptedBase64: String): String {
        if (encryptedBase64.isEmpty()) return ""
        if (encryptedBase64.startsWith("MEM_FALLBACK:")) {
            Log.w(TAG, "Rejecting legacy unencrypted MEM_FALLBACK entry")
            return ""
        }

        val secretKey = getSecretKey()
        if (secretKey != null) {
            try {
                return decryptWithKey(encryptedBase64, secretKey)
            } catch (_: Exception) {
                // Fall through to ephemeral key if encrypted during fallback
            }
        }

        return try {
            decryptWithKey(encryptedBase64, ephemeralFallbackKey)
        } catch (e: Exception) {
            Log.e(TAG, "Decryption failure detected.", e)
            ""
        }
    }

    fun hasStoredKey(key: String): Boolean =
        memoryFallbackMap.containsKey(key) || prefs.contains(key)

    fun putSecureString(key: String, value: String) {
        if (value.isEmpty()) {
            remove(key)
            return
        }
        val (encrypted, usedHardwareKey) = encryptInternal(value)
        if (encrypted.isEmpty()) return
        if (!usedHardwareKey) {
            memoryFallbackMap[key] = encrypted
        } else {
            memoryFallbackMap.remove(key)
            prefs.edit().putString(key, encrypted).apply()
        }
    }

    fun getSecureString(key: String, defaultValue: String = ""): String {
        memoryFallbackMap[key]?.let { cipherText ->
            val decrypted = decrypt(cipherText)
            return if (decrypted.isNotEmpty()) decrypted else defaultValue
        }
        val stored = prefs.getString(key, null) ?: return defaultValue
        if (stored.startsWith("MEM_FALLBACK:")) {
            // Clear insecure legacy plaintext entry rather than returning unencrypted data.
            prefs.edit().remove(key).apply()
            Log.w(TAG, "Cleared legacy unencrypted entry for key '$key'")
            return defaultValue
        }
        val decrypted = decrypt(stored)
        return if (decrypted.isNotEmpty()) decrypted else defaultValue
    }

    fun putSecureBoolean(key: String, value: Boolean) {
        putSecureString(key, value.toString())
    }

    fun getSecureBoolean(key: String, defaultValue: Boolean = false): Boolean {
        val str = getSecureString(key, "")
        return if (str.isNotEmpty()) str.toBooleanStrictOrNull() ?: defaultValue else defaultValue
    }

    fun remove(key: String) {
        memoryFallbackMap.remove(key)
        prefs.edit().remove(key).apply()
    }

    fun clearAll() {
        memoryFallbackMap.clear()
        prefs.edit().clear().apply()
    }
}
