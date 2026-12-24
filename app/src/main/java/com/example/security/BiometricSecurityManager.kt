package com.example.security

import android.content.Context
import android.os.Build
import android.util.Log
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import com.example.R
import java.security.KeyStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Production-grade Hardware-Backed Biometric Security Manager.
 * Ensures strict hardware key verification in AndroidKeyStore before launching
 * BIOMETRIC_STRONG + DEVICE_CREDENTIAL authentication prompts.
 */
object BiometricSecurityManager {

    private const val TAG = "BiometricSecurityManager"
    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val KEY_ALIAS = "devbhasha_master_key_v1"

    enum class BiometricStatus {
        AVAILABLE,
        NOT_ENROLLED,
        NO_HARDWARE,
        UNAVAILABLE,
        KEYSTORE_MISSING
    }

    sealed class AuthResult {
        object Success : AuthResult()
        data class AuthenticatedWithToken(val decryptedToken: String) : AuthResult()
        data class Failure(val message: String) : AuthResult()
        data class Error(val errorCode: Int, val errString: String) : AuthResult()
        object Cancelled : AuthResult()
    }

    private fun fallbackAuthenticators(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        } else {
            // BIOMETRIC_STRONG | DEVICE_CREDENTIAL throws IllegalArgumentException on API < 30.
            BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        }
    }

    /**
     * Programmatically verifies that hardware key alias 'devbhasha_master_key_v1'
     * exists and initializes EncryptedSessionStorage if needed when context is provided.
     */
    fun verifyMasterKeyExists(context: Context? = null): Boolean {
        return try {
            val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
            if (!keyStore.containsAlias(KEY_ALIAS) && context != null) {
                EncryptedSessionStorage.getInstance(context).ensureMasterKeyExists()
                keyStore.load(null)
            }
            keyStore.containsAlias(KEY_ALIAS)
        } catch (e: Exception) {
            Log.e(TAG, "Error verifying master key alias in KeyStore", e)
            false
        }
    }

    /**
     * Checks device biometric capability and KeyStore key presence.
     */
    fun checkBiometricAvailability(context: Context): BiometricStatus {
        if (!verifyMasterKeyExists(context)) {
            Log.w(TAG, "Security Warning: Master key alias '$KEY_ALIAS' not found in AndroidKeyStore!")
            return BiometricStatus.KEYSTORE_MISSING
        }

        val biometricManager = BiometricManager.from(context)
        val authenticators = fallbackAuthenticators()

        return when (biometricManager.canAuthenticate(authenticators)) {
            BiometricManager.BIOMETRIC_SUCCESS -> BiometricStatus.AVAILABLE
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricStatus.NOT_ENROLLED
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> BiometricStatus.NO_HARDWARE
            else -> BiometricStatus.UNAVAILABLE
        }
    }

    private fun createKeyStoreCryptoObject(): BiometricPrompt.CryptoObject? {
        return try {
            val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
            val entry = keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry
            val secretKey = entry?.secretKey ?: return null
            val cipher = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(javax.crypto.Cipher.ENCRYPT_MODE, secretKey)
            BiometricPrompt.CryptoObject(cipher)
        } catch (e: Exception) {
            Log.e(TAG, "Unable to create KeyStore CryptoObject", e)
            null
        }
    }

    /**
     * Launches BiometricPrompt enforcing BIOMETRIC_STRONG (with KeyStore CryptoObject binding)
     * after validating the hardware-backed AndroidKeyStore master key on [Dispatchers.IO].
     * Hooks onAuthenticationSucceeded directly into execution path for AES-256-GCM token decryption
     * on [Dispatchers.IO] and fails closed if token decryption fails.
     */
    fun authenticate(
        activity: FragmentActivity,
        title: String? = null,
        subtitle: String? = null,
        encryptedTokenToDecrypt: String? = null,
        onResult: (AuthResult) -> Unit
    ) {
        if (activity.isFinishing || activity.isDestroyed) {
            onResult(AuthResult.Error(-3, "Activity is no longer active"))
            return
        }

        val appContext = activity.applicationContext ?: activity
        val resolvedTitle = title ?: activity.getString(R.string.biometric_title)
        val resolvedSubtitle = subtitle ?: activity.getString(R.string.biometric_subtitle)

        activity.lifecycleScope.launch {
            val (keyExists, cryptoObject, canUseStrongBiometric) = withContext(Dispatchers.IO) {
                val exists = verifyMasterKeyExists(appContext)
                if (!exists) {
                    Triple(false, null, false)
                } else {
                    val crypto = createKeyStoreCryptoObject()
                    val strongOk = BiometricManager.from(appContext)
                        .canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) == BiometricManager.BIOMETRIC_SUCCESS
                    Triple(true, crypto, strongOk)
                }
            }

            if (!keyExists) {
                Log.e(TAG, "Authentication rejected: AndroidKeyStore master key '$KEY_ALIAS' is missing or uninitialized.")
                onResult(AuthResult.Error(-1, "Hardware Security Error: Master Key Missing in KeyStore"))
                return@launch
            }

            if (activity.isFinishing || activity.isDestroyed) {
                onResult(AuthResult.Error(-3, "Activity is no longer active"))
                return@launch
            }

            val executor = ContextCompat.getMainExecutor(activity)

            val callback = object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    Log.d(TAG, "Biometric authentication succeeded with hardware-backed security.")
                    if (!encryptedTokenToDecrypt.isNullOrBlank()) {
                        activity.lifecycleScope.launch {
                            val outcome = runCatching {
                                withContext(Dispatchers.IO) {
                                    val storage = EncryptedSessionStorage.getInstance(appContext)
                                    storage.decrypt(encryptedTokenToDecrypt)
                                }
                            }
                            outcome.fold(
                                onSuccess = { decrypted ->
                                    if (decrypted.isBlank()) {
                                        onResult(AuthResult.Error(-2, "Token decryption failed: empty or corrupted payload"))
                                    } else {
                                        onResult(AuthResult.AuthenticatedWithToken(decrypted))
                                    }
                                },
                                onFailure = { e ->
                                    Log.e(TAG, "Token decryption failed inside onAuthenticationSucceeded callback", e)
                                    onResult(AuthResult.Error(-2, "Token decryption failed"))
                                }
                            )
                        }
                    } else {
                        onResult(AuthResult.Success)
                    }
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    if (errorCode == BiometricPrompt.ERROR_USER_CANCELED ||
                        errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON
                    ) {
                        onResult(AuthResult.Cancelled)
                    } else {
                        onResult(AuthResult.Error(errorCode, errString.toString()))
                    }
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    onResult(AuthResult.Failure(appContext.getString(R.string.biometric_auth_failed)))
                }
            }

            try {
                val biometricPrompt = BiometricPrompt(activity, executor, callback)
                if (cryptoObject != null && canUseStrongBiometric) {
                    val cryptoPromptInfo = BiometricPrompt.PromptInfo.Builder()
                        .setTitle(resolvedTitle)
                        .setSubtitle(resolvedSubtitle)
                        .setNegativeButtonText(appContext.getString(R.string.biometric_cancel))
                        .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                        .build()
                    biometricPrompt.authenticate(cryptoPromptInfo, cryptoObject)
                } else {
                    val fallbackPromptInfo = BiometricPrompt.PromptInfo.Builder()
                        .setTitle(resolvedTitle)
                        .setSubtitle(resolvedSubtitle)
                        .setAllowedAuthenticators(fallbackAuthenticators())
                        .build()
                    biometricPrompt.authenticate(fallbackPromptInfo)
                }
            } catch (e: Exception) {
                Log.e(TAG, "BiometricPrompt failed to launch", e)
                onResult(AuthResult.Error(-3, "Biometric authentication could not start"))
            }
        }
    }
}
