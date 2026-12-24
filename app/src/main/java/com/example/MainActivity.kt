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
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.firebase.functions.FirebaseFunctionsException
import com.razorpay.PaymentData
import com.razorpay.PaymentResultWithDataListener
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

enum class AppScreen {
    LOGIN,
    CONSENT,
    DISCLAIMER,
    USER_HOME
}


class MainActivity : FragmentActivity(), PaymentResultWithDataListener {
    private var firebaseAnalytics: FirebaseAnalytics? = null

    @Volatile
    private var biometricUnlockedForIntents: Boolean = false

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(com.example.utils.AppLocaleManager.wrapBaseContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        // Forward launch intent in debug builds so FIREBASE_APPCHECK_DEBUG_TOKEN intent extras apply.
        if (BuildConfig.DEBUG) {
            runCatching { com.example.security.AppCheckInitializer.configureAppCheck(this, intent) }
                .onFailure { Log.e("MainActivity", "Failed to apply debug App Check intent config", it) }
        }
        val startupSession = UserSession(applicationContext)
        com.example.utils.AppLocaleManager.applyAppLocale(this, startupSession.getLanguage(), recreateIfChanged = false)
        val hasAnalyticsChoice = startupSession.hasStoredAnalyticsConsent()
        val analyticsConsent = hasAnalyticsChoice && startupSession.isAnalyticsConsentEnabled()
        firebaseAnalytics = runCatching {
            FirebaseAnalytics.getInstance(this).apply {
                setAnalyticsCollectionEnabled(analyticsConsent)
            }
        }.onFailure { Log.e("MainActivity", "Failed to initialize FirebaseAnalytics", it) }.getOrNull()
        runCatching { com.example.utils.PerformanceMonitor.recordActivityFirstFrame("MainActivity") }
            .onFailure { Log.e("MainActivity", "Failed to record first frame metric", it) }
        if (analyticsConsent) {
            runCatching { AnalyticsHelper.logScriptureExploration("app_open_scripture_hub", "main_activity") }
                .onFailure { Log.e("MainActivity", "Failed to log startup analytics event", it) }
        }

        // Crashlytics captures release startup crashes unless the user explicitly opted out.
        // Analytics and Performance remain strictly opt-in.
        val crashlyticsEnabled = !BuildConfig.DEBUG && (!hasAnalyticsChoice || analyticsConsent)
        runCatching { CrashlyticsUtils.setCrashlyticsCollectionEnabled(crashlyticsEnabled) }
            .onFailure { Log.e("MainActivity", "Failed to configure Crashlytics collection", it) }
        runCatching { com.example.utils.PerformanceMonitor.setPerformanceCollectionEnabled(analyticsConsent) }
            .onFailure { Log.e("MainActivity", "Failed to configure Performance collection", it) }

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

        // Preserve persisted user language preference across app restarts without blocking on KeyStore
        val consultationGateVm = androidx.lifecycle.ViewModelProvider(this)[com.example.viewmodel.ConsultationViewModel::class.java]
        var isResolvingStartupSession by mutableStateOf(true)
        var isAwaitingBiometric by mutableStateOf(false)
        var isBiometricUnlocked by mutableStateOf(consultationGateVm.isBiometricUnlocked)
        var biometricGateError by mutableStateOf<String?>(null)
        var currentUserNameState by mutableStateOf("Devotee")
        var currentUserIdState by mutableStateOf("")
        var currentScreenState by mutableStateOf(AppScreen.LOGIN)
        splashScreen.setKeepOnScreenCondition { isResolvingStartupSession || isAwaitingBiometric }

        val lockGate: (String?) -> Unit = { errorMessage ->
            biometricUnlockedForIntents = false
            consultationGateVm.isBiometricUnlocked = false
            isBiometricUnlocked = false
            isAwaitingBiometric = false
            biometricGateError = errorMessage
        }

        val launchBiometricGate: () -> Unit = {
            biometricUnlockedForIntents = false
            consultationGateVm.isBiometricUnlocked = false
            isBiometricUnlocked = false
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
                    lockGate("Unable to initialize secure storage for biometric unlock.")
                    return@launch
                }
                runCatching {
                    BiometricSecurityManager.authenticate(this@MainActivity) { result ->
                        when (result) {
                            is BiometricSecurityManager.AuthResult.Success,
                            is BiometricSecurityManager.AuthResult.AuthenticatedWithToken -> {
                                biometricUnlockedForIntents = true
                                consultationGateVm.isBiometricUnlocked = true
                                isBiometricUnlocked = true
                                biometricGateError = null
                                isAwaitingBiometric = false
                            }
                            is BiometricSecurityManager.AuthResult.Failure -> {
                                biometricUnlockedForIntents = false
                                consultationGateVm.isBiometricUnlocked = false
                                isBiometricUnlocked = false
                                biometricGateError = result.message
                            }
                            is BiometricSecurityManager.AuthResult.Cancelled -> {
                                lockGate(getString(R.string.biometric_auth_cancelled))
                            }
                            is BiometricSecurityManager.AuthResult.Error -> {
                                Log.e("MainActivity", "Biometric auth error (${result.errorCode}): ${result.errString}")
                                lockGate(
                                    result.errString.ifBlank { getString(R.string.biometric_auth_failed) }
                                )
                            }
                        }
                    }
                }.onFailure { err ->
                    Log.e("MainActivity", "Biometric authentication prompt failed on launch", err)
                    lockGate("Biometric prompt could not start. Please try again.")
                }
            }
        }

        lifecycleScope.launch {
            val (sessionWasLoggedIn, cachedUid, cachedRole, cachedName, cachedPhone, needsBioOnStartup) =
                withContext(Dispatchers.IO) {
                    com.example.security.EncryptedSessionStorage
                        .getInstance(applicationContext)
                        .awaitMasterKeyReady()
                    startupSession.warmUpSessionCache()
                    val wasLoggedIn = startupSession.isLoggedIn()
                    val uid = startupSession.getUserId()
                    val role = startupSession.getUserRole()
                    val name = startupSession.getUserName()
                    val phone = startupSession.getPhoneNumber()
                    val needsBio = resolveNeedsBiometricGate(applicationContext)
                    StartupVaultSnapshot(wasLoggedIn, uid, role, name, phone, needsBio)
                }

            val resolvedAuth = resolveFirebaseAuthState(waitMillis = if (sessionWasLoggedIn) 1500L else 250L)
            val firebaseUser = resolvedAuth.user
            val startupUid = firebaseUser?.uid ?: cachedUid
            if (analyticsConsent && startupUid.isNotBlank() && startupUid != "guest_explorer") {
                runCatching {
                    CrashlyticsUtils.setUserContext(
                        userId = startupUid,
                        role = cachedRole,
                        language = startupSession.getLanguage()
                    )
                }.onFailure { Log.e("MainActivity", "Failed to set Crashlytics user context", it) }
            }
            runCatching { syncFcmTokenAndTopics(startupSession) }
                .onFailure { Log.e("MainActivity", "Failed to sync FCM token/topics on launch", it) }

            val needsBiometricGate: Boolean
            if (firebaseUser != null && !firebaseUser.isAnonymous) {
                val sameAccount = cachedUid == firebaseUser.uid
                val sessionName = if (sameAccount) {
                    cachedName.takeUnless {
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
                if (!sameAccount || !sessionWasLoggedIn || resolvedName != cachedName) {
                    withContext(Dispatchers.IO) {
                        startupSession.saveUserSessionWithRole(
                            userName = resolvedName,
                            isLoggedIn = true,
                            userId = firebaseUser.uid,
                            phoneNumber = firebaseUser.phoneNumber ?: if (sameAccount) cachedPhone else "",
                            role = if (sameAccount) cachedRole else "user"
                        )
                    }
                }
                currentUserNameState = resolvedName
                currentUserIdState = firebaseUser.uid
                currentScreenState = resolvePostAuthScreen(startupSession, firebaseUser.uid)
                needsBiometricGate = needsBioOnStartup
            } else {
                if (firebaseUser?.isAnonymous == true) {
                    runCatching { FirebaseAuth.getInstance().signOut() }
                        .onFailure { Log.e("MainActivity", "Failed to sign out anonymous user", it) }
                }
                // Only clear persisted session after AuthStateListener confirms no user is signed in.
                // On timeout/unavailable auth, fall back non-destructively without wiping session.
                if (resolvedAuth.confirmedByListener && sessionWasLoggedIn) {
                    withContext(Dispatchers.IO) {
                        startupSession.clearSession()
                    }
                }
                currentUserNameState = cachedName
                currentUserIdState = ""
                currentScreenState = AppScreen.LOGIN
                needsBiometricGate = false
            }

            val effectiveGateNeeded = needsBiometricGate && !consultationGateVm.isBiometricUnlocked
            biometricUnlockedForIntents = !effectiveGateNeeded
            isBiometricUnlocked = !effectiveGateNeeded
            isAwaitingBiometric = effectiveGateNeeded
            isResolvingStartupSession = false
            if (effectiveGateNeeded) {
                launchBiometricGate()
            }
        }

        setContent {
            val context = LocalContext.current
            val themePrefs = remember { ThemePreferencesManager.getInstance(context) }
            val themeScope = rememberCoroutineScope()
            val systemDark = isSystemInDarkTheme()
            val isDarkTheme by themePrefs.darkModeFlow.collectAsStateWithLifecycle(initialValue = systemDark)

            DevbhashaTheme(darkTheme = isDarkTheme) {
                val userSession = remember { UserSession(context) }
                var showSplashOverlay by rememberSaveable { mutableStateOf(!userSession.hasSeenSplashOverlay()) }

                var currentUserName by remember { mutableStateOf(currentUserNameState) }
                var currentUserId by remember { mutableStateOf(currentUserIdState) }
                var currentScreen by remember { mutableStateOf(currentScreenState) }

                LaunchedEffect(currentUserNameState, currentUserIdState, currentScreenState, isResolvingStartupSession) {
                    if (!isResolvingStartupSession) {
                        currentUserName = currentUserNameState
                        currentUserId = currentUserIdState
                        currentScreen = currentScreenState
                    }
                }
                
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

                LaunchedEffect(currentScreen, currentUserId, isBiometricUnlocked) {
                    if (!isBiometricUnlocked) return@LaunchedEffect
                    if (currentScreen != AppScreen.USER_HOME) return@LaunchedEffect
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return@LaunchedEffect

                    val permissionGranted = ContextCompat.checkSelfPermission(
                        this@MainActivity,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                    hasNotificationPermission = permissionGranted
                    if (permissionGranted) return@LaunchedEffect

                    val notifPrefs = context.getSharedPreferences("devbhasha_user_prefs", Context.MODE_PRIVATE)
                    val promptKey = if (currentUserId.isNotBlank()) "notif_perm_prompted_$currentUserId" else "notif_perm_prompted_device"
                    if (notifPrefs.getBoolean(promptKey, false)) return@LaunchedEffect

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
                    when {
                        isResolvingStartupSession -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(MaterialTheme.colorScheme.background)
                            )
                        }
                        !isBiometricUnlocked -> {
                            BiometricLockScreen(
                                errorText = biometricGateError,
                                isHindiUi = isHindiUi,
                                onRetry = launchBiometricGate,
                                onExit = { finish() }
                            )
                        }
                        showMaintenance -> MaintenanceScreen(currentMaintenanceMessage)
                        showUpdateRequired -> UpdateRequiredScreen(context)
                        else -> {
                            Crossfade(targetState = currentScreen, label = "screen_transition") { screen ->
                                when (screen) {
                                    AppScreen.LOGIN -> {
                                        LoginScreen(
                                            onLoginSuccess = { uid, name, phone, role ->
                                                if (!isBiometricUnlocked) return@LoginScreen
                                                val isGuest = uid == "guest_explorer" || role == "guest"
                                                if (uid.isNotBlank() && !isGuest) {
                                                    if (userSession.hasStoredAnalyticsConsent() && userSession.isAnalyticsConsentEnabled()) {
                                                        CrashlyticsUtils.setUserContext(
                                                            userId = uid,
                                                            role = role,
                                                            language = userSession.getLanguage()
                                                        )
                                                    }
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
                                                currentUserNameState = name
                                                currentUserIdState = uid
                                                currentUserName = name
                                                currentUserId = uid
                                                val nextScreen = if (isGuest) {
                                                    AppScreen.USER_HOME
                                                } else {
                                                    resolvePostAuthScreen(userSession, uid)
                                                }
                                                currentScreenState = nextScreen
                                                currentScreen = nextScreen
                                            },
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }

                                    AppScreen.CONSENT -> {
                                        ConsentScreen(
                                            userId = currentUserId,
                                            userSession = userSession,
                                            onConsentAccepted = {
                                                if (!isBiometricUnlocked) return@ConsentScreen
                                                val nextScreen = resolvePostAuthScreen(userSession, currentUserId)
                                                currentScreenState = nextScreen
                                                currentScreen = nextScreen
                                            },
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }

                                    AppScreen.DISCLAIMER -> {
                                        DpdpDisclaimerScreen(
                                            userId = currentUserId,
                                            userSession = userSession,
                                            onDisclaimerAccepted = {
                                                if (!isBiometricUnlocked) return@DpdpDisclaimerScreen
                                                currentScreenState = AppScreen.USER_HOME
                                                currentScreen = AppScreen.USER_HOME
                                            },
                                            onBackClick = {
                                                if (!isBiometricUnlocked) return@DpdpDisclaimerScreen
                                                currentScreenState = AppScreen.CONSENT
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
                                                val isGuestSession = currentUserId == "guest_explorer" ||
                                                    FirebaseAuth.getInstance().currentUser == null
                                                if (!isGuestSession) {
                                                    runCatching {
                                                        // Kept on FCM registration tokens until Cloud Functions migrate to FID.
                                                        @Suppress("DEPRECATION")
                                                        com.google.firebase.messaging.FirebaseMessaging.getInstance().deleteToken()
                                                    }
                                                    com.example.utils.WalletRepository.clearOnLogout()
                                                    RazorpayPaymentManager.clearOnLogout()
                                                    com.example.utils.FavoriteSadhaksStore.clearOnLogout(this@MainActivity)
                                                    consultationGateVm.clearOnLogout()
                                                    FirebaseAuth.getInstance().signOut()
                                                    userSession.clearSession()
                                                    CrashlyticsUtils.clearUserContext()
                                                } else {
                                                    consultationGateVm.clearOnLogout()
                                                }
                                                currentUserIdState = ""
                                                currentUserNameState = "Seeker"
                                                currentScreenState = AppScreen.LOGIN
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
                    }
                    if (showSplashOverlay && !isResolvingStartupSession && isBiometricUnlocked) {
                        DevbhashaSplashOverlay(
                            startAnimation = !isAwaitingBiometric,
                            onFinished = {
                                userSession.setSeenSplashOverlay(true)
                                showSplashOverlay = false
                            }
                        )
                    }
                }
            }
        }
    }

    private data class StartupVaultSnapshot(
        val isLoggedIn: Boolean,
        val userId: String,
        val role: String,
        val userName: String,
        val phoneNumber: String,
        val needsBiometricGate: Boolean
    )

    private data class AuthResolution(
        val user: FirebaseUser?,
        val confirmedByListener: Boolean
    )

    private suspend fun resolveFirebaseAuthState(waitMillis: Long): AuthResolution {
        val auth = runCatching { FirebaseAuth.getInstance() }
            .onFailure { Log.e("MainActivity", "Failed to acquire FirebaseAuth instance", it) }
            .getOrNull() ?: return AuthResolution(user = null, confirmedByListener = false)

        val immediateUser = runCatching { auth.currentUser }
            .onFailure { Log.e("MainActivity", "Failed to read FirebaseAuth.currentUser", it) }
            .getOrNull()
        if (immediateUser != null) {
            return AuthResolution(user = immediateUser, confirmedByListener = true)
        }

        val listenerResolution = withTimeoutOrNull(waitMillis) {
            suspendCancellableCoroutine<AuthResolution> { cont ->
                var listenerRef: FirebaseAuth.AuthStateListener? = null
                val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                    if (cont.isActive) {
                        listenerRef?.let { runCatching { firebaseAuth.removeAuthStateListener(it) } }
                        cont.resume(AuthResolution(user = firebaseAuth.currentUser, confirmedByListener = true))
                    }
                }
                listenerRef = listener
                auth.addAuthStateListener(listener)
                cont.invokeOnCancellation {
                    runCatching { auth.removeAuthStateListener(listener) }
                }
            }
        }
        return listenerResolution ?: AuthResolution(
            user = runCatching { auth.currentUser }.getOrNull(),
            confirmedByListener = false
        )
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (biometricUnlockedForIntents) {
            handleNotificationLinkIntent(intent)
        }
    }

    private fun resolvePostAuthScreen(userSession: UserSession, uid: String): AppScreen = when {
        uid.isBlank() || uid == "guest_explorer" -> AppScreen.USER_HOME
        !userSession.hasGivenConsent(uid) -> AppScreen.CONSENT
        else -> AppScreen.USER_HOME
    }

    private fun resolveNeedsBiometricGate(context: Context): Boolean {
        val storage = com.example.security.EncryptedSessionStorage.getInstance(context)
        val hasStoredBiometricKey = storage.hasStoredKey("biometric_enabled")
        val storedValue = runCatching {
            storage.getSecureBooleanOrNull("biometric_enabled")
        }.onFailure { err ->
            Log.e("MainActivity", "Failed to read biometric preference; failing closed if key exists", err)
        }.getOrNull()

        return when (storedValue) {
            true -> true
            false -> false
            null -> hasStoredBiometricKey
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

        runCatching {
            // Kept on FCM registration tokens until Cloud Functions migrate to FID.
            @Suppress("DEPRECATION")
            messaging.token.addOnCompleteListener { task ->
                val token = task.takeIf { it.isSuccessful }?.result?.takeIf { it.isNotBlank() }
                if (token != null) {
                    lifecycleScope.launch(Dispatchers.IO) {
                        userSession.setFcmToken(token)
                    }
                    com.example.utils.UserManager.updateFcmToken(resolvedUid, token)
                    return@addOnCompleteListener
                }
                val exception = task.exception
                val msg = exception?.message.orEmpty()
                val isRateLimited = msg.contains("TOO_MANY_REGISTRATIONS", ignoreCase = true) ||
                    (exception is FirebaseFunctionsException && exception.code == FirebaseFunctionsException.Code.RESOURCE_EXHAUSTED)
                if (isRateLimited) {
                    Log.w("MainActivity", "FCM hard failure: Too many registrations. Disabling FCM registration on this device/session.")
                    lifecycleScope.launch(Dispatchers.IO) {
                        userSession.setFcmRegistrationDisabled(true)
                    }
                } else {
                    Log.e("MainActivity", "FCM token retrieval failed: $msg")
                    exception?.let { CrashlyticsUtils.logException(it, "FCM token retrieval failed") }
                }
            }
        }.onFailure { e ->
            Log.w("MainActivity", "FCM token retrieval error: ${e.message}")
            CrashlyticsUtils.logException(e, "FCM token retrieval exception")
        }
    }

    private fun handleNotificationLinkIntent(targetIntent: Intent?) {
        val link = targetIntent?.getStringExtra("EXTRA_NOTIFICATION_LINK")?.takeIf { it.isNotBlank() }
            ?: targetIntent?.getStringExtra("link")?.takeIf { it.isNotBlank() }
            ?: return
        targetIntent?.removeExtra("EXTRA_NOTIFICATION_LINK")
        targetIntent?.removeExtra("link")
        val parsedUri = runCatching { Uri.parse(link) }.getOrNull() ?: return
        val host = parsedUri.host?.lowercase().orEmpty()
        val isTrustedHost = host == "devbhasha.com" ||
            host.endsWith(".devbhasha.com") ||
            host == "devbhasha-d9e22.web.app" ||
            host == "devbhasha-d9e22.firebaseapp.com"
        if (parsedUri.scheme != "https" || !isTrustedHost) {
            Log.w("MainActivity", "Blocked untrusted notification link host: $host")
            return
        }
        runCatching {
            startActivity(Intent(Intent.ACTION_VIEW, parsedUri))
        }.onFailure { e ->
            Log.e("MainActivity", "Failed to open notification link: ${parsedUri.scheme}://${parsedUri.host}", e)
        }
    }

    private fun openNotificationSettings() {
        val primaryIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
            }
        }
        runCatching { startActivity(primaryIntent) }.onFailure {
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
    private fun BiometricLockScreen(
        errorText: String?,
        isHindiUi: Boolean,
        onRetry: () -> Unit,
        onExit: () -> Unit
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(32.dp)
                .testTag("biometric_lock_screen"),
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
                if (!errorText.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = errorText,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f),
                        textAlign = TextAlign.Center
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = onRetry,
                    modifier = Modifier.testTag("biometric_retry_button")
                ) {
                    Text(text = if (isHindiUi) "पुनः प्रयास करें" else "Retry")
                }
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(
                    onClick = onExit,
                    modifier = Modifier.testTag("biometric_exit_button")
                ) {
                    Text(text = if (isHindiUi) "बंद करें" else "Exit")
                }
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
