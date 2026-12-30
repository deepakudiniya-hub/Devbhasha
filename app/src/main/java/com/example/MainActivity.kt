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
import com.example.utils.localizedString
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
        var currentScreenState by mutableStateOf<AppScreen?>(null)
        splashScreen.setKeepOnScreenCondition { isResolvingStartupSession || currentScreenState == null }
        splashScreen.setOnExitAnimationListener { splashScreenView ->
            splashScreenView.view.animate()
                .alpha(0f)
                .setDuration(180L)
                .withEndAction { splashScreenView.remove() }
                .start()
        }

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

            val resolvedAuth = resolveFirebaseAuthState(
                waitMillis = if (sessionWasLoggedIn) 2500L else 250L,
                sessionWasLoggedIn = sessionWasLoggedIn
            )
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
            val isDarkTheme by themePrefs.darkModeFlow.collectAsStateWithLifecycle(initialValue = false)

            DevbhashaTheme(darkTheme = isDarkTheme) {
                val userSession = remember { UserSession(context) }
                var showSplashOverlay by rememberSaveable { mutableStateOf(!userSession.hasSeenSplashOverlay()) }
                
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

                DisposableEffect(currentScreenState) {
                    val screen = currentScreenState ?: return@DisposableEffect onDispose {}
                    runCatching {
                        com.example.utils.PerformanceMonitor.startScreenRenderTrace(
                            screenName = screen.name,
                            activity = this@MainActivity
                        )
                        com.example.utils.PerformanceMonitor.stopAppStartupTrace(screen.name)
                    }.onFailure { Log.e("MainActivity", "Performance trace start/stop error", it) }
                    onDispose {
                        runCatching {
                            com.example.utils.PerformanceMonitor.stopScreenRenderTrace(
                                screenName = screen.name,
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
                        syncFcmTokenAndTopics(userSession, currentUserIdState)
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

                LaunchedEffect(currentScreenState, currentUserIdState, isBiometricUnlocked) {
                    val screen = currentScreenState ?: return@LaunchedEffect
                    if (!isBiometricUnlocked) return@LaunchedEffect
                    if (screen != AppScreen.USER_HOME) return@LaunchedEffect
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return@LaunchedEffect

                    val permissionGranted = ContextCompat.checkSelfPermission(
                        this@MainActivity,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                    hasNotificationPermission = permissionGranted
                    if (permissionGranted) return@LaunchedEffect

                    val notifPrefs = context.getSharedPreferences("devbhasha_user_prefs", Context.MODE_PRIVATE)
                    val promptKey = if (currentUserIdState.isNotBlank()) "notif_perm_prompted_$currentUserIdState" else "notif_perm_prompted_device"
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

                LaunchedEffect(currentScreenState, isBiometricUnlocked) {
                    val screen = currentScreenState ?: return@LaunchedEffect
                    if (!isBiometricUnlocked) return@LaunchedEffect
                    runCatching {
                        val bundle = android.os.Bundle()
                        bundle.putString(FirebaseAnalytics.Param.SCREEN_NAME, screen.name)
                        bundle.putString(FirebaseAnalytics.Param.SCREEN_CLASS, "MainActivity")
                        firebaseAnalytics?.logEvent(FirebaseAnalytics.Event.SCREEN_VIEW, bundle)
                    }.onFailure { Log.e("MainActivity", "Failed to log screen view", it) }

                    // Handle notification link and tab deep-link from launch intent
                    runCatching { handleTrustedNotificationLinkIntent(this@MainActivity, intent) }
                        .onFailure { Log.e("MainActivity", "Failed to handle notification link intent", it) }
                    runCatching {
                        handleNotificationTabIntent(intent) { tab ->
                            consultationGateVm.currentView = tab
                        }
                    }.onFailure { Log.e("MainActivity", "Failed to handle notification tab intent", it) }
                }

                val notifPromptKey = if (currentUserIdState.isNotBlank()) "notif_perm_prompted_$currentUserIdState" else "notif_perm_prompted_device"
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
                                text = context.localizedString(R.string.notif_rationale_title, isHindiUi),
                                fontWeight = FontWeight.Bold
                            )
                        },
                        text = {
                            Text(
                                text = context.localizedString(R.string.notif_rationale_body, isHindiUi)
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
                                Text(context.localizedString(R.string.notif_rationale_allow, isHindiUi))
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
                                Text(context.localizedString(R.string.notif_rationale_not_now, isHindiUi))
                            }
                        }
                    )
                }

                if (showNotificationSettingsDialog) {
                    AlertDialog(
                        onDismissRequest = { showNotificationSettingsDialog = false },
                        title = {
                            Text(
                                text = context.localizedString(R.string.notif_disabled_title, isHindiUi),
                                fontWeight = FontWeight.Bold
                            )
                        },
                        text = {
                            Text(
                                text = context.localizedString(R.string.notif_disabled_body, isHindiUi)
                            )
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    showNotificationSettingsDialog = false
                                    openAppNotificationSettings(this@MainActivity)
                                },
                                modifier = Modifier.testTag("notification_open_settings_button")
                            ) {
                                Text(context.localizedString(R.string.notif_disabled_open_settings, isHindiUi))
                            }
                        },
                        dismissButton = {
                            TextButton(
                                onClick = { showNotificationSettingsDialog = false },
                                modifier = Modifier.testTag("notification_settings_dismiss_button")
                            ) {
                                Text(context.localizedString(R.string.notif_disabled_cancel, isHindiUi))
                            }
                        }
                    )
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    when {
                        isResolvingStartupSession || currentScreenState == null -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(MaterialTheme.colorScheme.background)
                            )
                        }
                        !isBiometricUnlocked -> {
                            BiometricLockScreen(
                                context = context,
                                errorText = biometricGateError,
                                isHindiUi = isHindiUi,
                                onRetry = launchBiometricGate,
                                onExit = { finish() }
                            )
                        }
                        showMaintenance -> MaintenanceScreen(currentMaintenanceMessage)
                        showUpdateRequired -> UpdateRequiredScreen(context)
                        else -> {
                            val activeScreen = currentScreenState ?: return@Box
                            Crossfade(targetState = activeScreen, label = "screen_transition") { screen ->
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
                                                val nextScreen = if (isGuest) {
                                                    AppScreen.USER_HOME
                                                } else {
                                                    resolvePostAuthScreen(userSession, uid)
                                                }
                                                currentScreenState = nextScreen
                                            },
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }

                                    AppScreen.CONSENT -> {
                                        ConsentScreen(
                                            userId = currentUserIdState,
                                            userSession = userSession,
                                            onConsentAccepted = {
                                                if (!isBiometricUnlocked) return@ConsentScreen
                                                currentScreenState = resolvePostAuthScreen(userSession, currentUserIdState)
                                            },
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }

                                    AppScreen.DISCLAIMER -> {
                                        DpdpDisclaimerScreen(
                                            userId = currentUserIdState,
                                            userSession = userSession,
                                            onDisclaimerAccepted = {
                                                if (!isBiometricUnlocked) return@DpdpDisclaimerScreen
                                                currentScreenState = AppScreen.USER_HOME
                                            },
                                            onBackClick = {
                                                if (!isBiometricUnlocked) return@DpdpDisclaimerScreen
                                                currentScreenState = AppScreen.CONSENT
                                            },
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }

                                    AppScreen.USER_HOME -> {
                                        HomeScreen(
                                            userName = currentUserNameState,
                                            userId = currentUserIdState,
                                            appConfig = appConfig,
                                            onLogoutClick = {
                                                val isGuestSession = currentUserIdState == "guest_explorer"
                                                val hasFirebaseUser = FirebaseAuth.getInstance().currentUser != null
                                                if (!isGuestSession) {
                                                    if (hasFirebaseUser) {
                                                        runCatching {
                                                            // Kept on FCM registration tokens until Cloud Functions migrate to FID.
                                                            @Suppress("DEPRECATION")
                                                            com.google.firebase.messaging.FirebaseMessaging.getInstance().deleteToken()
                                                        }
                                                    }
                                                    com.example.utils.WalletRepository.clearOnLogout()
                                                    RazorpayPaymentManager.clearOnLogout()
                                                    com.example.utils.FavoriteSadhaksStore.clearOnLogout(this@MainActivity)
                                                    consultationGateVm.clearOnLogout()
                                                    if (hasFirebaseUser) {
                                                        FirebaseAuth.getInstance().signOut()
                                                    }
                                                    userSession.let { session ->
                                                        lifecycleScope.launch(Dispatchers.IO) {
                                                            session.clearSession()
                                                        }
                                                    }
                                                    CrashlyticsUtils.clearUserContext()
                                                } else {
                                                    consultationGateVm.clearOnLogout()
                                                }
                                                biometricUnlockedForIntents = false
                                                isBiometricUnlocked = false
                                                isAwaitingBiometric = false
                                                biometricGateError = null
                                                currentUserIdState = ""
                                                currentUserNameState = "Seeker"
                                                currentScreenState = AppScreen.LOGIN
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

    private suspend fun resolveFirebaseAuthState(
        waitMillis: Long,
        sessionWasLoggedIn: Boolean = false
    ): AuthResolution {
        val auth = runCatching { FirebaseAuth.getInstance() }
            .onFailure { Log.e("MainActivity", "Failed to acquire FirebaseAuth instance", it) }
            .getOrNull() ?: return AuthResolution(user = null, confirmedByListener = false)

        val immediateUser = runCatching { auth.currentUser }
            .onFailure { Log.e("MainActivity", "Failed to read FirebaseAuth.currentUser", it) }
            .getOrNull()
        if (immediateUser != null) {
            return AuthResolution(user = immediateUser, confirmedByListener = true)
        }

        val sawNullCallback = java.util.concurrent.atomic.AtomicBoolean(false)
        val listenerResolution = withTimeoutOrNull(waitMillis) {
            suspendCancellableCoroutine<AuthResolution> { cont ->
                var listenerRef: FirebaseAuth.AuthStateListener? = null
                val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                    if (!cont.isActive) return@AuthStateListener
                    val user = firebaseAuth.currentUser
                    if (user != null) {
                        listenerRef?.let { runCatching { firebaseAuth.removeAuthStateListener(it) } }
                        cont.resume(AuthResolution(user = user, confirmedByListener = true))
                    } else if (!sessionWasLoggedIn) {
                        listenerRef?.let { runCatching { firebaseAuth.removeAuthStateListener(it) } }
                        cont.resume(AuthResolution(user = null, confirmedByListener = true))
                    } else {
                        // Do not resume immediately on the first null when a session was persisted;
                        // wait until either a non-null user restores from disk or the timeout expires.
                        sawNullCallback.set(true)
                    }
                }
                listenerRef = listener
                auth.addAuthStateListener(listener)
                cont.invokeOnCancellation {
                    runCatching { auth.removeAuthStateListener(listener) }
                }
            }
        }
        if (listenerResolution != null) {
            return listenerResolution
        }
        val fallbackUser = runCatching { auth.currentUser }.getOrNull()
        return if (fallbackUser != null) {
            AuthResolution(user = fallbackUser, confirmedByListener = true)
        } else {
            AuthResolution(user = null, confirmedByListener = sawNullCallback.get())
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (biometricUnlockedForIntents) {
            handleTrustedNotificationLinkIntent(this, intent)
            val consultationGateVm = androidx.lifecycle.ViewModelProvider(this)[com.example.viewmodel.ConsultationViewModel::class.java]
            handleNotificationTabIntent(intent) { tab ->
                consultationGateVm.currentView = tab
            }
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
