package com.example.ui.models

import android.content.Context
import androidx.annotation.Keep
import com.example.security.AppCheckInitializer
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class AppConfig(
    val maintenanceMode: Boolean = false,
    val minVersionCodeSeeker: Int = 0,
    val announcement: String = "",
    val supportCall: String = "",
    val supportWhatsapp: String = "",
    val supportEmail: String = ""
) {
    companion object {
        /**
         * Ensures Firebase App Check is installed with Play Integrity (release) or Debug provider.
         */
        fun initializeAppCheck(context: Context) {
            AppCheckInitializer.configureAppCheck(context)
        }

        /**
         * Directly installs the Play Integrity App Check provider factory on the shared FirebaseAppCheck instance.
         */
        fun installPlayIntegrityProvider() {
            val firebaseAppCheck = FirebaseAppCheck.getInstance()
            firebaseAppCheck.setTokenAutoRefreshEnabled(true)
            firebaseAppCheck.installAppCheckProviderFactory(
                PlayIntegrityAppCheckProviderFactory.getInstance(),
                true
            )
        }
    }
}
