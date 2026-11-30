package com.example

import android.os.Bundle
import android.os.Build
import android.util.Log
import com.example.ui.models.AppConfig
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.example.security.DeviceIntegrityManager
import com.example.security.AppCheckInitializer
import com.example.security.RaspManager
import com.example.security.RuntimeSecurityManager
import com.example.security.BiometricSecurityManager
import com.example.ui.screens.ConsentScreen
import com.example.ui.screens.DpdpDisclaimerScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.DevbhashaTheme
import com.example.utils.AnalyticsHelper
import com.example.utils.Constants
import com.example.utils.CrashlyticsUtils
import com.example.utils.DeviceUtils
import com.example.utils.RazorpayPaymentManager
import com.example.utils.UserSession
import com.example.utils.ThemePreferencesManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.razorpay.PaymentData
import com.razorpay.PaymentResultWithDataListener
import com.google.firebase.functions.FirebaseFunctionsException

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class AppScreen {
    SPLASH,
    LOGIN,
    CONSENT,
    DISCLAIMER,
    USER_HOME
}


class MainActivity : FragmentActivity(), PaymentResultWithDataListener {
    private lateinit var firebaseAnalytics: FirebaseAnalytics

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppCheckInitializer.configureAppCheck(this, intent)
        FirebaseApp.initializeApp(this)
        com.google.firebase.messaging.FirebaseMessaging.getInstance().isAutoInitEnabled = false
        firebaseAnalytics = FirebaseAnalytics.getInstance(this).apply {
            setAnalyticsCollectionEnabled(true)
        }
        AnalyticsHelper.init(this)
        com.example.utils.RemoteConfigManager.initAndFetch()
        com.example.utils.PerformanceMonitor.recordActivityFirstFrame("MainActivity")
        AnalyticsHelper.logScriptureExploration("app_open_scripture_hub", "main_activity")

        // Firebase Crashlytics: strictly disabled in debug builds
        CrashlyticsUtils.setCrashlyticsCollectionEnabled(!BuildConfig.DEBUG)

        enableEdgeToEdge()

        // 1. Production Integrity & RASP Verification on startup
        val runtimeSafe = RuntimeSecurityManager.checkSecurity(this)
        val deviceEval = DeviceIntegrityManager.evaluateDeviceIntegrity(this)
        val raspEval = RaspManager.evaluateRaspSecurity()
        if (!BuildConfig.DEBUG && (runtimeSafe.isTampered || !deviceEval.isEnvironmentSafe || raspEval.isTampered)) {
            Log.e("MainActivity", "Compromised runtime detected in production build. Exiting.")
            finish()
            return
        }

        // Preload Razorpay Checkout
        RazorpayPaymentManager.init(this)

        // Preserve persisted user language preference across app restarts
        val userSession = UserSession(this)
        val startupUid = FirebaseAuth.getInstance().currentUser?.uid ?: userSession.getUserId()
        if (startupUid.isNotBlank() && startupUid != "guest_explorer") {
            CrashlyticsUtils.setUserContext(
                userId = startupUid,
                role = userSession.getUserRole(),
                language = userSession.getLanguage()
            )
        }
        val userSessionToken = userSession.getFcmToken()
        val isEmulator = DeviceUtils.isEmulator()
        val isFcmDisabled = userSession.isFcmRegistrationDisabled()

        if (userSessionToken.isBlank() && !isEmulator && !isFcmDisabled) {
            try {
                com.google.firebase.messaging.FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
                    if (task.isSuccessful && task.result != null) {
                        val token = task.result
                        val existingToken = userSession.getFcmToken()
                        
                        if (token != existingToken) {
                            userSession.setFcmToken(token)
                            val uid = FirebaseAuth.getInstance().currentUser?.uid ?: userSession.getUserId()
                            if (uid.isNotBlank()) {
                                com.example.utils.UserManager.updateFcmToken(uid, token)
                            }
                        }
                    } else {
                        val exception = task.exception
                        val msg = exception?.message.orEmpty()
                        if (msg.contains("TOO_MANY_REGISTRATIONS", ignoreCase = true) ||
                            (exception is FirebaseFunctionsException && exception.code == FirebaseFunctionsException.Code.RESOURCE_EXHAUSTED)) {
                            Log.w("MainActivity", "FCM hard failure: Too many registrations. Disabling FCM registration on this device/session.")
                            userSession.setFcmRegistrationDisabled(true)
                        } else {
                            Log.e("MainActivity", "FCM token retrieval failed: $msg")
                            exception?.let { CrashlyticsUtils.logException(it, "FCM token retrieval failed") }
                        }
                    }
                }
            } catch (e: Exception) {
                Log.w("MainActivity", "FCM token retrieval error: ${e.message}")
                CrashlyticsUtils.logException(e, "FCM token retrieval exception")
            }
        } else {
            Log.d("MainActivity", "Skipping FCM token sync. isEmulator: $isEmulator, tokenBlank: ${userSessionToken.isBlank()}, isFcmDisabled: $isFcmDisabled")
        }

        setContent {
            val context = LocalContext.current
            val themePrefs = remember { ThemePreferencesManager.getInstance(context) }
            val themeScope = rememberCoroutineScope()
            val isDarkTheme by themePrefs.darkModeFlow.collectAsStateWithLifecycle(initialValue = false)

            DevbhashaTheme(darkTheme = isDarkTheme) {
                val userSession = remember { UserSession(context) }

                var currentUserName by remember { mutableStateOf(userSession.getUserName()) }
                var currentUserId by remember { mutableStateOf(userSession.getUserId()) }

                // App starts at Splash, then routes to user home if logged in, else LOGIN
                var currentScreen by remember { mutableStateOf(AppScreen.SPLASH) }
                
                // Config State (Firestore + Firebase Remote Config)
                val remoteConfig by com.example.utils.RemoteConfigManager.configState.collectAsStateWithLifecycle()
                var appConfig by remember { mutableStateOf<AppConfig?>(null) }
                var firestoreMaintenance by remember { mutableStateOf(false) }
                var firestoreUpdateRequired by remember { mutableStateOf(false) }
                var firestoreMaintenanceMessage by remember { mutableStateOf("We are upgrading our systems. Please check back shortly.") }

                DisposableEffect(Unit) {
                    val db = com.example.utils.FirestoreProvider.get(context)
                    val registration = db.collection("app_config").document("settings")
                        .addSnapshotListener { snapshot, error ->
                            if (error != null) {
                                Log.w("MainActivity", "app_config listen error: ${error.message}")
                                return@addSnapshotListener
                            }
                            if (snapshot != null && snapshot.exists()) {
                                val maintenance = snapshot.getBoolean("maintenanceMode") ?: false
                                val msg = snapshot.getString("maintenanceMessage") ?: "अनुष्ठान जारी है · Under Maintenance"
                                val minVer = snapshot.getLong("minVersionCode_user")?.toInt()
                                    ?: snapshot.getLong("minVersionCodeSeeker")?.toInt() ?: 0
                                val announcement = snapshot.getString("announcement").orEmpty()

                                firestoreMaintenance = maintenance
                                firestoreMaintenanceMessage = msg
                                firestoreUpdateRequired = BuildConfig.VERSION_CODE < minVer
                                appConfig = AppConfig(
                                    maintenanceMode = maintenance,
                                    minVersionCodeSeeker = minVer,
                                    announcement = announcement,
                                    supportCall = snapshot.getString("supportCall").orEmpty(),
                                    supportWhatsapp = snapshot.getString("supportWhatsapp").orEmpty(),
                                    supportEmail = snapshot.getString("supportEmail").orEmpty()
                                )
                            }
                        }
                    onDispose { registration.remove() }
                }

                val showMaintenance = firestoreMaintenance || remoteConfig.isMaintenanceModeEnabled
                val currentMaintenanceMessage = if (firestoreMaintenance) {
                    firestoreMaintenanceMessage
                } else {
                    remoteConfig.maintenanceMessage
                }
                val showUpdateRequired = firestoreUpdateRequired ||
                    (remoteConfig.minVersionCodeSeeker > 0 && BuildConfig.VERSION_CODE < remoteConfig.minVersionCodeSeeker)

                DisposableEffect(currentScreen) {
                    com.example.utils.PerformanceMonitor.startScreenRenderTrace(
                        screenName = currentScreen.name,
                        activity = this@MainActivity
                    )
                    if (currentScreen != AppScreen.SPLASH) {
                        com.example.utils.PerformanceMonitor.stopAppStartupTrace(currentScreen.name)
                    }
                    onDispose {
                        com.example.utils.PerformanceMonitor.stopScreenRenderTrace(
                            screenName = currentScreen.name,
                            activity = this@MainActivity
                        )
                    }
                }

                LaunchedEffect(currentScreen) {
                    val bundle = android.os.Bundle()
                    bundle.putString(FirebaseAnalytics.Param.SCREEN_NAME, currentScreen.name)
                    bundle.putString(FirebaseAnalytics.Param.SCREEN_CLASS, "MainActivity")
                    firebaseAnalytics.logEvent(FirebaseAnalytics.Event.SCREEN_VIEW, bundle)
                    
                    // Handle notification link (restricted to allowlisted HTTPS hosts)
                    intent?.getStringExtra("EXTRA_NOTIFICATION_LINK")?.let { link ->
                        if (link.isNotBlank()) {
                            intent.removeExtra("EXTRA_NOTIFICATION_LINK")
                            val parsedUri = runCatching { Uri.parse(link) }.getOrNull()
                            val host = parsedUri?.host?.lowercase().orEmpty()
                            val isTrustedHost = host == "devbhasha.com" ||
                                host.endsWith(".devbhasha.com") ||
                                host == "devbhasha-d9e22.web.app" ||
                                host == "devbhasha-d9e22.firebaseapp.com"
                            if (parsedUri != null && parsedUri.scheme == "https" && isTrustedHost) {
                                try {
                                    val browserIntent = Intent(Intent.ACTION_VIEW, parsedUri)
                                    context.startActivity(browserIntent)
                                } catch (e: Exception) {
                                    Log.e("MainActivity", "Failed to open link: $link")
                                }
                            } else {
                                Log.w("MainActivity", "Blocked untrusted notification link: $link")
                            }
                        }
                    }
                }

                if (showMaintenance) {
                    MaintenanceScreen(currentMaintenanceMessage)
                } else if (showUpdateRequired) {
                    UpdateRequiredScreen(context)
                } else {
                    Crossfade(targetState = currentScreen, label = "screen_transition") { screen ->
                    when (screen) {
                        AppScreen.SPLASH -> {
                            SplashScreen(
                                onTimeout = {
                                    // Firebase Auth persists its session on device; trust it, not a prefs flag.
                                    val firebaseUser = FirebaseAuth.getInstance().currentUser
                                    val loggedIn = userSession.isLoggedIn()
                                    val uid = userSession.getUserId()
                                    if (firebaseUser != null) {
                                        val sessionName = userSession.getUserName().takeUnless {
                                            it.isBlank() || it.equals("Devotee", ignoreCase = true) || it.equals("Sadhak", ignoreCase = true)
                                        }
                                        val resolvedName = sessionName
                                            ?: firebaseUser.displayName?.trim()?.takeIf { it.isNotBlank() }
                                            ?: firebaseUser.email?.substringBefore("@")?.trim()?.takeIf { it.isNotBlank() }
                                            ?: firebaseUser.phoneNumber?.trim()?.takeIf { it.isNotBlank() }
                                            ?: userSession.getUserName()
                                        if (uid != firebaseUser.uid || !loggedIn || resolvedName != userSession.getUserName()) {
                                            userSession.saveUserSession(
                                                userName = resolvedName,
                                                isLoggedIn = true,
                                                userId = firebaseUser.uid,
                                                phoneNumber = firebaseUser.phoneNumber ?: userSession.getPhoneNumber()
                                            )
                                        }
                                        currentUserName = resolvedName
                                        currentUserId = firebaseUser.uid
                                        
                                        // Determine next screen based on DPDP consent and statutory disclaimer
                                        val proceedToNextScreen = {
                                            if (!userSession.hasGivenConsent(currentUserId)) {
                                                currentScreen = AppScreen.CONSENT
                                            } else if (!userSession.hasAcceptedDisclaimer(currentUserId, Constants.DISCLAIMER_VERSION)) {
                                                currentScreen = AppScreen.DISCLAIMER
                                            } else {
                                                currentScreen = AppScreen.USER_HOME
                                            }
                                        }

                                        // Check for biometric auth and gate navigation
                                        val storage = com.example.security.EncryptedSessionStorage.getInstance(context)
                                        val isBiometricEnabled = storage.getSecureBoolean("biometric_enabled", false)
                                        val activity = context as? androidx.fragment.app.FragmentActivity
                                        if (isBiometricEnabled && activity != null) {
                                            com.example.security.BiometricSecurityManager.authenticate(activity) { result ->
                                                when (result) {
                                                    is com.example.security.BiometricSecurityManager.AuthResult.Success,
                                                    is com.example.security.BiometricSecurityManager.AuthResult.AuthenticatedWithToken -> {
                                                        proceedToNextScreen()
                                                    }
                                                    else -> {
                                                        activity.finish()
                                                    }
                                                }
                                            }
                                        } else {
                                            proceedToNextScreen()
                                        }
                                    } else {
                                        if (loggedIn) userSession.clearSession()
                                        currentScreen = AppScreen.LOGIN
                                    }
                                }
                            )
                        }

                        AppScreen.LOGIN -> {
                            LoginScreen(
                                onLoginSuccess = { uid, name, phone, role ->
                                    val isGuest = uid == "guest_explorer" || role == "guest"
                                    if (uid.isNotBlank() && !isGuest) {
                                        CrashlyticsUtils.setUserContext(
                                            userId = uid,
                                            role = role,
                                            language = userSession.getLanguage()
                                        )
                                    }
                                    userSession.saveUserSession(
                                        userName = name,
                                        isLoggedIn = !isGuest,
                                        userId = uid,
                                        phoneNumber = phone
                                    )
                                    currentUserName = name
                                    currentUserId = uid
                                    if (!userSession.hasGivenConsent(uid)) {
                                        currentScreen = AppScreen.CONSENT
                                    } else if (!userSession.hasAcceptedDisclaimer(uid, Constants.DISCLAIMER_VERSION)) {
                                        currentScreen = AppScreen.DISCLAIMER
                                    } else {
                                        currentScreen = AppScreen.USER_HOME
                                    }
                                },
                                onSkip = null,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        AppScreen.CONSENT -> {
                            ConsentScreen(
                                userId = currentUserId,
                                userSession = userSession,
                                onConsentAccepted = {
                                    if (!userSession.hasAcceptedDisclaimer(currentUserId, Constants.DISCLAIMER_VERSION)) {
                                        currentScreen = AppScreen.DISCLAIMER
                                    } else {
                                        currentScreen = AppScreen.USER_HOME
                                    }
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        AppScreen.DISCLAIMER -> {
                            DpdpDisclaimerScreen(
                                userId = currentUserId,
                                userSession = userSession,
                                onDisclaimerAccepted = {
                                    currentScreen = AppScreen.USER_HOME
                                },
                                onBackClick = {
                                    currentScreen = AppScreen.CONSENT
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        AppScreen.USER_HOME -> {
                            HomeScreen(
                                userName = currentUserName,
                                userId = currentUserId,
                                appConfig = appConfig,
                                onLogoutClick = {
                                    FirebaseAuth.getInstance().signOut()
                                    userSession.clearSession()
                                    CrashlyticsUtils.clearUserContext()
                                    currentUserId = ""
                                    currentUserName = "Sadhak"
                                    currentScreen = AppScreen.LOGIN
                                },
                                onThemeToggle = { enabled ->
                                    themeScope.launch { themePrefs.setDarkMode(enabled) }
                                }
                            )
                        }
                    }
                }
                }
            }
        }
    }

    @Composable
    private fun MaintenanceScreen(message: String = "अनुष्ठान जारी है · Under Maintenance") {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = null,
                    modifier = Modifier.size(80.dp),
                    tint = MaterialTheme.colorScheme.secondary
                )
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = "अनुष्ठान जारी है · Under Maintenance",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = message,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }

    @Composable
    private fun UpdateRequiredScreen(context: android.content.Context) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Filled.SystemUpdate,
                    contentDescription = null,
                    modifier = Modifier.size(80.dp),
                    tint = MaterialTheme.colorScheme.secondary
                )
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = "अपडेट आवश्यक है · Update Required",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "ऐप का नया वर्जन उपलब्ध है। बेहतर अनुभव के लिए कृपया अपडेट करें।",
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(32.dp))
                Button(
                    onClick = {
                        try {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${context.packageName}"))
                            context.startActivity(intent)
                        } catch (e: Exception) {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=${context.packageName}"))
                            context.startActivity(intent)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("अभी अपडेट करें · Update Now", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    override fun onPaymentSuccess(razorpayPaymentId: String?, paymentData: PaymentData?) {
        RazorpayPaymentManager.onPaymentSuccess(
            activity = this,
            paymentId = razorpayPaymentId,
            paymentData = paymentData
        )
    }

    override fun onPaymentError(errorCode: Int, response: String?, paymentData: PaymentData?) {
        RazorpayPaymentManager.onPaymentError(
            activity = this,
            errorCode = errorCode,
            response = response,
            paymentData = paymentData
        )
    }
}
