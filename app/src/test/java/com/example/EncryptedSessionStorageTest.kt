package com.example

import android.content.Context
import android.util.Base64
import androidx.test.core.app.ApplicationProvider
import com.example.security.EncryptedSessionStorage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class EncryptedSessionStorageTest {

    private lateinit var context: Context
    private lateinit var storage: EncryptedSessionStorage

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        storage = EncryptedSessionStorage(context)
        storage.clearAll()
    }

    @Test
    fun decrypt_onCorruptedOrLegacyBase64_failsClosedAndNeverReturnsCiphertext() {
        val fakeCiphertext = Base64.encodeToString(
            ByteArray(32) { idx -> (idx + 7).toByte() },
            Base64.NO_WRAP
        )

        assertNull(storage.decryptOrNull(fakeCiphertext))
        assertEquals("", storage.decrypt(fakeCiphertext))
        assertNotEquals(fakeCiphertext, storage.decrypt(fakeCiphertext))

        assertNull(storage.decryptOrNull("MEM_FALLBACK:secret_token"))
        assertEquals("", storage.decrypt("MEM_FALLBACK:secret_token"))
        assertNull(storage.decryptOrNull("not-valid-base64!!!"))
    }

    @Test
    fun getSecureStringOrNull_clearsCorruptedAndLegacyEntries() {
        val prefs = context.getSharedPreferences("devbhasha_encrypted_session_vault", Context.MODE_PRIVATE)
        val corruptedB64 = Base64.encodeToString(ByteArray(24) { 0x5A }, Base64.NO_WRAP)

        prefs.edit()
            .putString("corrupted_token", corruptedB64)
            .putString("legacy_token", "MEM_FALLBACK:plaintext_value")
            .apply()

        assertTrue(storage.hasStoredKey("corrupted_token"))
        assertTrue(storage.hasStoredKey("legacy_token"))

        assertNull(storage.getSecureStringOrNull("corrupted_token"))
        assertNull(storage.getSecureStringOrNull("legacy_token"))

        assertFalse(storage.hasStoredKey("corrupted_token"))
        assertFalse(storage.hasStoredKey("legacy_token"))
        assertEquals("fallback", storage.getSecureString("corrupted_token", "fallback"))
    }

    @Test
    fun getSecureBooleanOrNull_clearsCorruptedBooleanEntries() {
        val prefs = context.getSharedPreferences("devbhasha_encrypted_session_vault", Context.MODE_PRIVATE)
        val corruptedB64 = Base64.encodeToString(ByteArray(24) { 0x2B }, Base64.NO_WRAP)
        prefs.edit().putString("biometric_enabled", corruptedB64).apply()

        assertTrue(storage.hasStoredKey("biometric_enabled"))
        assertNull(storage.getSecureBooleanOrNull("biometric_enabled"))
        assertFalse(storage.hasStoredKey("biometric_enabled"))
        assertFalse(storage.getSecureBoolean("biometric_enabled", false))
    }
}
