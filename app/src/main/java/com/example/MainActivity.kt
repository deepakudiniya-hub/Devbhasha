package com.example

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.example.security.BiometricSecurityManager
import com.example.security.DeviceIntegrityManager
import com.example.security.RaspManager
import com.example.security.RuntimeSecurityManager
import com.example.ui.components.DevbhashaSplashOverlay
import com.example.ui.models.AppConfig
import com.example.ui.screens.ConsentScreen
import com.example.ui.screens.DpdpDisclaimerScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.theme.DevbhashaTheme
import com.example.utils.AnalyticsHelper
import com.example.utils.Constants
import com.example.utils.CrashlyticsUtils
import com.example.utils.DeviceUtils
import com.example.utils.RazorpayPaymentManager
import com.example.utils.ThemePreferencesManager
import com.example.utils.UserSession
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.firebase.functions.FirebaseFunctionsException
import com.razorpay.PaymentData
import com.razorpay.PaymentResultWithDataListener
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppScreen {
    LOGIN,
    CONSENT,
    DISCLAIMER,
    USER_HOME
}


class MainActivity : FragmentActivity(), PaymentResultWithDataListener {
    private var firebaseAnalytics: FirebaseAnalytics? = null

    @Volatile
    private var biometricUnlockedForIntents: Boolean = true

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        // Forward launch intent in debug builds so FIREBASE_APPCHECK_DEBUG_TOKEN intent extras apply.
        if (BuildConfig.DEBUG) {
            runCatching { com.example.security.AppCheckInitializer.configureAppCheck(this, intent) }
                .onFailure { Log.e("MainActivity", "Failed to apply debug App Check intent config", it) }
        }
        firebaseAnalytics = runCatching {
            FirebaseAnalytics.getInstance(this).apply {
                setAnalyticsCollectionEnabled(true)
            }
        }.onFailure { Log.e("MainActivity", "Failed to initialize FirebaseAnalytics", it) }.getOrNull()
        runCatching { com.example.utils.PerformanceMonitor.recordActivityFirstFrame("MainActivity") }
            .onFailure { Log.e("MainActivity", "Failed to record first frame metric", it) }
        runCatching { AnalyticsHelper.logScriptureExploration("app_open_scripture_hub", "main_activity") }
            .onFailure { Log.e("MainActivity", "Failed to log startup analytics event", it) }

        // Firebase Crashlytics: strictly disabled in debug builds
        runCatching { CrashlyticsUtils.setCrashlyticsCollectionEnabled(!BuildConfig.DEBUG) }
            .onFailure { Log.e("MainActivity", "Failed to configure Crashlytics collection", it) }

        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching { window.isNavigationBarContrastEnforced = false }
        }

        // 1. Production Integrity & RASP Verification offloaded to Dispatchers.Default to avoid cold-start ANRs.
        // Never call finish() on emulator/root indicators so Google Play automated review devices are not blocked.
        lifecycleScope.launch(Dispatchers.Default) {
            runCatching {
                val appCtx = applicationContext
                val runtimeSafe = RuntimeSecurityManager.checkSecurity(appCtx)
                val deviceEval = DeviceIntegrityManager.evaluateDeviceIntegrity(appCtx)
                val raspEval = RaspManager.evaluateRaspSecurity()
                if (!BuildConfig.DEBUG && (runtimeSafe.isTampered || !deviceEval.isEnvironmentSafe || raspEval.isTampered)) {
                    Log.w("MainActivity", "Integrity check noted non-standard runtime environment (logging only; allowing review device access).")
                }
            }.onFailure {
                Log.e("MainActivity", "Startup integrity check failed non-fatally", it)
            }
        }

        // Razorpay Checkout is preloaded lazily when a user starts a payment
        // to avoid spawning a WebView renderer process on cold start.

        // Preserve persisted user language preference across app restarts
        val userSession = UserSession(this)
        val firebaseUser = runCatching { FirebaseAuth.getInstance().currentUser }
            .onFailure { Log.e("MainActivity", "Failed to read FirebaseAuth.currentUser", it) }
            .getOrNull()
        val startupUid = firebaseUser?.uid ?: userSession.getUserId()
        if (startupUid.isNotBlank() && startupUid != "guest_explorer") {
            runCatching {
                CrashlyticsUtils.setUserContext(
                    userId = startupUid,
                    role = userSession.getUserRole(),
                    language = userSession.getLanguage()
                )
            }.onFailure { Log.e("MainActivity", "Failed to set Crashlytics user context", it) }
        }
        runCatching { syncFcmTokenAndTopics(userSession) }
            .onFailure { Log.e("MainActivity", "Failed to sync FCM token/topics on launch", it) }

        // Resolve initial auth, session, consent, disclaimer, and optional biometric gate directly
        // so the native Android 12+ splash screen transitions straight to Home/Login without a duplicate splash.
        val initialUserName: String
        val initialUserId: String
        val resolvedStartupScreen: AppScreen
        val needsBiometricGate: Boolean

        if (firebaseUser != null && !firebaseUser.isAnonymous) {
            val storedUid = userSession.getUserId()
            val sameAccount = storedUid == firebaseUser.uid
            val sessionName = if (sameAccount) {
                userSession.getUserName().takeUnless {
                    it.isBlank() || it.equals("Devotee", ignoreCase = true) || it.equals("Sadhak", ignoreCase = true)
                }
            } else {
                null
            }
            val resolvedName = sessionName
                ?: firebaseUser.displayName?.trim()?.takeIf { it.isNotBlank() }
                ?: firebaseUser.email?.substringBefore("@")?.trim()?.takeIf { it.isNotBlank() }
                ?: firebaseUser.phoneNumber?.trim()?.takeIf { it.isNotBlank() }
                ?: "Seeker"
            if (!sameAccount || !userSession.isLoggedIn() || resolvedName != userSession.getUserName()) {
                userSession.saveUserSessionWithRole(
                    userName = resolvedName,
                    isLoggedIn = true,
                    userId = firebaseUser.uid,
                    phoneNumber = firebaseUser.phoneNumber ?: if (sameAccount) userSession.getPhoneNumber() else "",
                    role = if (sameAccount) userSession.getUserRole() else "user"
                )
            }
            initialUserName = resolvedName
            initialUserId = firebaseUser.uid
            resolvedStartupScreen = when {
                !userSession.hasGivenConsent(firebaseUser.uid) -> AppScreen.CONSENT
                !userSession.hasAcceptedDisclaimer(firebaseUser.uid, Constants.DISCLAIMER_VERSION) -> AppScreen.DISCLAIMER
                else -> AppScreen.USER_HOME
            }
            needsBiometricGate = run {
                val storage = com.example.security.EncryptedSessionStorage.getInstance(this)
                runCatching {
                    storage.getSecureBoolean("biometric_enabled", false)
                }.getOrElse { err ->
                    Log.e("MainActivity", "Failed to read biometric preference; failing closed if key exists", err)
                    storage.hasStoredKey("biometric_enabled")
                }
            }
        } else {
            if (firebaseUser?.isAnonymous == true) {
                runCatching { FirebaseAuth.getInstance().signOut() }
                    .onFailure { Log.e("MainActivity", "Failed to sign out anonymous user", it) }
            }
            if (userSession.isLoggedIn()) userSession.clearSession()
            initialUserName = userSession.getUserName()
            initialUserId = ""
            resolvedStartupScreen = AppScreen.LOGIN
            needsBiometricGate = false
        }

        biometricUnlockedForIntents = !needsBiometricGate
        var isAwaitingBiometric by mutableStateOf(needsBiometricGate)
        var isBiometricUnlocked by mutableStateOf(!needsBiometricGate)
        var biometricGateError by mutableStateOf<String?>(null)
        splashScreen.setKeepOnScreenCondition { isAwaitingBiometric }

        val launchBiometricGate: () -> Unit = {
            biometricGateError = null
            isAwaitingBiometric = true
            lifecycleScope.launch {
                val keyReady = runCatching {
                    com.example.security.EncryptedSessionStorage
                        .getInstance(applicationContext)
                        .awaitMasterKeyReady()
                }.getOrDefault(false)
                if (!keyReady) {
                    Log.e("MainActivity", "Biometric gate blocked: master key unavailable")
                    isAwaitingBiometric = false
                    biometricGateError = "Unable to initialize secure storage for biometric unlock."
                    return@launch
                }
                runCatching {
                    BiometricSecurityManager.authenticate(this@MainActivity) { result ->
                        when (result) {
                            is BiometricSecurityManager.AuthResult.Success,
                            is BiometricSecurityManager.AuthResult.AuthenticatedWithToken -> {
                                biometricUnlockedForIntents = true
                                isBiometricUnlocked = true
                                biometricGateError = null
                                isAwaitingBiometric = false
                            }
                            is BiometricSecurityManager.AuthResult.Failure -> {
                                // Keep prompt open so BiometricPrompt handles retries on unrecognized touch.
                            }
                            is BiometricSecurityManager.AuthResult.Cancelled -> {
                                finish()
                            }
                            is BiometricSecurityManager.AuthResult.Error -> {
                                Log.e("MainActivity", "Biometric auth error (${result.errorCode}): ${result.errString}")
                                isBiometricUnlocked = false
                                isAwaitingBiometric = false
                                biometricGateError = result.errString.ifBlank {
                                    "Biometric authentication failed. Please try again."
                                }
                            }
                        }
                    }
                }.onFailure { err ->
                    Log.e("MainActivity", "Biometric authentication prompt failed on launch", err)
                    isBiometricUnlocked = false
                    isAwaitingBiometric = false
                    biometricGateError = "Biometric prompt could not start. Please try again."
                }
            }
        }

        if (needsBiometricGate) {
            launchBiometricGate()
        }

        setContent {
            val context = LocalContext.current
            val themePrefs = remember { ThemePreferencesManager.getInstance(context) }
            val themeScope = rememberCoroutineScope()
            val systemDark = isSystemInDarkTheme()
            val isDarkTheme by themePrefs.darkModeFlow.collectAsStateWithLifecycle(initialValue = systemDark)

            DevbhashaTheme(darkTheme = isDarkTheme) {
                val userSession = remember { UserSession(context) }
                var showSplashOverlay by rememberSaveable { mutableStateOf(true) }

                var currentUserName by remember { mutableStateOf(initialUserName) }
                var currentUserId by remember { mutableStateOf(initialUserId) }

                var currentScreen by remember { mutableStateOf(resolvedStartupScreen) }
                
                // Config State (Firestore + Firebase Remote Config)
                val remoteConfig by com.example.utils.RemoteConfigManager.configState.collectAsStateWithLifecycle()
                var appConfig by remember { mutableStateOf<AppConfig?>(null) }
                var firestoreMaintenance by remember { mutableStateOf(false) }
                var firestoreUpdateRequired by remember { mutableStateOf(false) }
                var firestoreMaintenanceMessage by remember { mutableStateOf("We are upgrading our systems. Please check back shortly.") }

                DisposableEffect(Unit) {
                    val registration = runCatching {
                        val db = com.example.utils.FirestoreProvider.get(context)
                        db.collection("app_config").document("settings")
                            .addSnapshotListener { snapshot, error ->
                                if (error != null) {
                                    Log.w("MainActivity", "app_config listen error: ${error.message}")
                                    return@addSnapshotListener
                                }
                                if (snapshot != null && snapshot.exists()) {
                                    val maintenance = snapshot.getBoolean("maintenanceMode") ?: false
                                    val msg = snapshot.getString("maintenanceMessage") ?: getString(R.string.maintenance_title)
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
                    }.onFailure {
                        Log.e("MainActivity", "Failed to attach app_config listener", it)
                    }.getOrNull()
                    onDispose { registration?.remove() }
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
                    runCatching {
                        com.example.utils.PerformanceMonitor.startScreenRenderTrace(
                            screenName = currentScreen.name,
                            activity = this@MainActivity
                        )
                        com.example.utils.PerformanceMonitor.stopAppStartupTrace(currentScreen.name)
                    }.onFailure { Log.e("MainActivity", "Performance trace start/stop error", it) }
                    onDispose {
                        runCatching {
                            com.example.utils.PerformanceMonitor.stopScreenRenderTrace(
                                screenName = currentScreen.name,
                                activity = this@MainActivity
                            )
                        }
                    }
                }

                // Android 13+ POST_NOTIFICATIONS runtime flow after login (rationale + Settings fallback)
                val lifecycleOwner = LocalLifecycleOwner.current
                var hasNotificationPermission by remember {
                    mutableStateOf(
                        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                            ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) == PackageManager.PERMISSION_GRANTED
                    )
                }
                var showNotificationRationaleDialog by remember { mutableStateOf(false) }
                var showNotificationSettingsDialog by remember { mutableStateOf(false) }

                val notificationPermLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { granted ->
                    hasNotificationPermission = granted
                    if (granted) {
                        syncFcmTokenAndTopics(userSession, currentUserId)
                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        val canAskAgain = ActivityCompat.shouldShowRequestPermissionRationale(
                            this@MainActivity,
                            Manifest.permission.POST_NOTIFICATIONS
                        )
                        if (!canAskAgain) {
                            showNotificationSettingsDialog = true
                        }
                    }
                }

                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) == PackageManager.PERMISSION_GRANTED
                            hasNotificationPermission = granted
                            if (granted) {
                                showNotificationRationaleDialog = false
                                showNotificationSettingsDialog = false
                            }
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }

                LaunchedEffect(currentScreen, currentUserId) {
                    if (currentScreen == AppScreen.USER_HOME &&
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                    ) {
                        val permissionGranted = ContextCompat.checkSelfPermission(
                            this@MainActivity,
                            Manifest.permission.POST_NOTIFICATIONS
                        ) == PackageManager.PERMISSION_GRANTED
                        hasNotificationPermission = permissionGranted
                        if (!permissionGranted) {
                            val notifPrefs = context.getSharedPreferences("devbhasha_user_prefs", Context.MODE_PRIVATE)
                            val promptKey = if (currentUserId.isNotBlank()) "notif_perm_prompted_$currentUserId" else "notif_perm_prompted_device"
                            val alreadyPrompted = notifPrefs.getBoolean(promptKey, false)
                            if (!alreadyPrompted) {
                                notifPrefs.edit().putBoolean(promptKey, true).apply()
                                val shouldShowRationale = ActivityCompat.shouldShowRequestPermissionRationale(
                                    this@MainActivity,
                                    Manifest.permission.POST_NOTIFICATIONS
                                )
                                if (shouldShowRationale) {
                                    showNotificationRationaleDialog = true
                                } else {
                                    notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            }
                        }
                    }
                }

                LaunchedEffect(currentScreen, isBiometricUnlocked) {
                    if (!isBiometricUnlocked) return@LaunchedEffect
                    runCatching {
                        val bundle = android.os.Bundle()
                        bundle.putString(FirebaseAnalytics.Param.SCREEN_NAME, currentScreen.name)
                        bundle.putString(FirebaseAnalytics.Param.SCREEN_CLASS, "MainActivity")
                        firebaseAnalytics?.logEvent(FirebaseAnalytics.Event.SCREEN_VIEW, bundle)
                    }.onFailure { Log.e("MainActivity", "Failed to log screen view", it) }

                    // Handle notification link from launch intent
                    runCatching { handleNotificationLinkIntent(intent) }
                        .onFailure { Log.e("MainActivity", "Failed to handle notification link intent", it) }
                }

                val notifPromptKey = if (currentUserId.isNotBlank()) "notif_perm_prompted_$currentUserId" else "notif_perm_prompted_device"
                val isHindiUi = userSession.isHindi()
                if (showNotificationRationaleDialog) {
                    AlertDialog(
                        onDismissRequest = {
                            context.getSharedPreferences("devbhasha_user_prefs", Context.MODE_PRIVATE)
                                .edit().putBoolean(notifPromptKey, true).apply()
                            showNotificationRationaleDialog = false
                        },
                        title = {
                            Text(
                                text = if (isHindiUi) "परामर्श सूचनाएं चालू करें" else "Enable Consultation Alerts",
                                fontWeight = FontWeight.Bold
                            )
                        },
                        text = {
                            Text(
                                text = if (isHindiUi) {
                                    "साधकों के संदेश, ऑडियो कॉल अपडेट और परामर्श रिमाइंडर समय पर पाने के लिए नोटिफिकेशन की अनुमति दें।"
                                } else {
                                    "Allow notifications to receive timely Sadhak replies, voice call alerts, and consultation reminders."
                                }
                            )
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    context.getSharedPreferences("devbhasha_user_prefs", Context.MODE_PRIVATE)
                                        .edit().putBoolean(notifPromptKey, true).apply()
                                    showNotificationRationaleDialog = false
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                },
                                modifier = Modifier.testTag("notification_rationale_allow_button")
                            ) {
                                Text(if (isHindiUi) "अनुमति दें" else "Allow")
                            }
                        },
                        dismissButton = {
                            TextButton(
                                onClick = {
                                    context.getSharedPreferences("devbhasha_user_prefs", Context.MODE_PRIVATE)
                                        .edit().putBoolean(notifPromptKey, true).apply()
                                    showNotificationRationaleDialog = false
                                },
                                modifier = Modifier.testTag("notification_rationale_dismiss_button")
                            ) {
                                Text(if (isHindiUi) "अभी नहीं" else "Not Now")
                            }
                        }
                    )
                }

                if (showNotificationSettingsDialog) {
                    AlertDialog(
                        onDismissRequest = { showNotificationSettingsDialog = false },
                        title = {
                            Text(
                                text = if (isHindiUi) "नोटिफिकेशन बंद हैं" else "Notifications Disabled",
                                fontWeight = FontWeight.Bold
                            )
                        },
                        text = {
                            Text(
                                text = if (isHindiUi) {
                                    "परामर्श और कॉल अलर्ट पाने के लिए आप ऐप सेटिंग्स में जाकर नोटिफिकेशन चालू कर सकते हैं।"
                                } else {
                                    "To receive consultation replies and call alerts, enable notifications for Devbhasha in app settings."
                                }
                            )
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    showNotificationSettingsDialog = false
                                    openNotificationSettings()
                                },
                                modifier = Modifier.testTag("notification_open_settings_button")
                            ) {
                                Text(if (isHindiUi) "सेटिंग्स खोलें" else "Open Settings")
                            }
                        },
                        dismissButton = {
                            TextButton(
                                onClick = { showNotificationSettingsDialog = false },
                                modifier = Modifier.testTag("notification_settings_dismiss_button")
                            ) {
                                Text(if (isHindiUi) "बंद करें" else "Cancel")
                            }
                        }
                    )
                }

                Box(modifier = Modifier.fillMaxSize()) {
                if (!isBiometricUnlocked) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                modifier = Modifier.size(64.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = stringResource(R.string.biometric_title),
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                textAlign = TextAlign.Center
                            )
                            if (!biometricGateError.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = biometricGateError.orEmpty(),
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f),
                                    textAlign = TextAlign.Center
                                )
                            }
                            Spacer(modifier = Modifier.height(24.dp))
                            Button(onClick = { launchBiometricGate() }) {
                                Text(text = if (isHindiUi) "पुनः प्रयास करें" else "Retry")
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            TextButton(onClick = { finish() }) {
                                Text(text = if (isHindiUi) "बंद करें" else "Exit")
                            }
                        }
                    }
                } else if (showMaintenance) {
                    MaintenanceScreen(currentMaintenanceMessage)
                } else if (showUpdateRequired) {
                    UpdateRequiredScreen(context)
                } else {
                    Crossfade(targetState = currentScreen, label = "screen_transition") { screen ->
                    when (screen) {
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
                                        val cachedFcmToken = userSession.getFcmToken()
                                        if (cachedFcmToken.isNotBlank()) {
                                            com.example.utils.UserManager.updateFcmToken(uid, cachedFcmToken)
                                        }
                                        syncFcmTokenAndTopics(userSession, uid)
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
                                    runCatching {
                                        com.google.firebase.messaging.FirebaseMessaging.getInstance().deleteToken()
                                    }
                                    com.example.security.SecureNetworkClient.clearAuthToken()
                                    com.example.utils.WalletRepository.clearOnLogout()
                                    RazorpayPaymentManager.clearOnLogout()
                                    FirebaseAuth.getInstance().signOut()
                                    userSession.clearSession()
                                    CrashlyticsUtils.clearUserContext()
                                    currentUserId = ""
                                    currentUserName = "Seeker"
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
                if (showSplashOverlay) {
                    DevbhashaSplashOverlay(
                        startAnimation = !isAwaitingBiometric,
                        onFinished = { showSplashOverlay = false }
                    )
                }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (biometricUnlockedForIntents) {
            handleNotificationLinkIntent(intent)
        }
    }

    private fun syncFcmTokenAndTopics(userSession: UserSession, explicitUid: String? = null) {
        val isEmulator = runCatching { DeviceUtils.isEmulator() }.getOrDefault(false)
        val messaging = runCatching {
            com.google.firebase.messaging.FirebaseMessaging.getInstance()
        }.onFailure {
            Log.e("MainActivity", "FirebaseMessaging unavailable during sync", it)
        }.getOrNull() ?: return
        runCatching { messaging.isAutoInitEnabled = !isEmulator }
        if (isEmulator || userSession.isFcmRegistrationDisabled()) {
            Log.d("MainActivity", "Skipping FCM token sync. isEmulator: $isEmulator, isFcmDisabled: ${userSession.isFcmRegistrationDisabled()}")
            return
        }

        runCatching {
            messaging.subscribeToTopic("all_users")
                .addOnFailureListener { e ->
                    Log.w("MainActivity", "Failed to subscribe to all_users topic: ${e.message}")
                }
        }

        val currentAuthUser = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull()
        val resolvedUid = explicitUid?.takeIf { it.isNotBlank() && it != "guest_explorer" }
            ?: currentAuthUser?.takeIf { !it.isAnonymous }?.uid
            ?: return

        try {
            messaging.token.addOnCompleteListener { task ->
                if (task.isSuccessful && !task.result.isNullOrBlank()) {
                    val token = task.result
                    userSession.setFcmToken(token)
                    com.example.utils.UserManager.updateFcmToken(resolvedUid, token)
                } else {
                    val exception = task.exception
                    val msg = exception?.message.orEmpty()
                    if (msg.contains("TOO_MANY_REGISTRATIONS", ignoreCase = true) ||
                        (exception is FirebaseFunctionsException && exception.code == FirebaseFunctionsException.Code.RESOURCE_EXHAUSTED)
                    ) {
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
    }

    private fun handleNotificationLinkIntent(targetIntent: Intent?) {
        val link = targetIntent?.getStringExtra("EXTRA_NOTIFICATION_LINK") ?: return
        if (link.isBlank()) return
        targetIntent.removeExtra("EXTRA_NOTIFICATION_LINK")
        val parsedUri = runCatching { Uri.parse(link) }.getOrNull()
        val host = parsedUri?.host?.lowercase().orEmpty()
        val isTrustedHost = host == "devbhasha.com" ||
            host.endsWith(".devbhasha.com") ||
            host == "devbhasha-d9e22.web.app" ||
            host == "devbhasha-d9e22.firebaseapp.com"
        if (parsedUri != null && parsedUri.scheme == "https" && isTrustedHost) {
            try {
                val browserIntent = Intent(Intent.ACTION_VIEW, parsedUri)
                startActivity(browserIntent)
            } catch (e: Exception) {
                Log.e("MainActivity", "Failed to open notification link: ${parsedUri.scheme}://${parsedUri.host}", e)
            }
        } else {
            Log.w("MainActivity", "Blocked untrusted notification link host: $host")
        }
    }

    private fun openNotificationSettings() {
        try {
            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                    putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                }
            } else {
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", packageName, null)
                }
            }
            startActivity(intent)
        } catch (e: Exception) {
            runCatching {
                startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.fromParts("package", packageName, null)
                    }
                )
            }
        }
    }

    @Composable
    private fun MaintenanceScreen(message: String = "") {
        val maintenanceTitle = stringResource(R.string.maintenance_title)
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
                    contentDescription = maintenanceTitle,
                    modifier = Modifier.size(80.dp),
                    tint = MaterialTheme.colorScheme.secondary
                )
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = maintenanceTitle,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = message.ifBlank { maintenanceTitle },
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
                    contentDescription = stringResource(R.string.update_required_icon_cd),
                    modifier = Modifier.size(80.dp),
                    tint = MaterialTheme.colorScheme.secondary
                )
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = stringResource(R.string.update_required_title),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.update_required_body),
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
                    Text(stringResource(R.string.update_required_cta), fontWeight = FontWeight.Bold)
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
