package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.utils.AppLocaleManager
import com.example.utils.CommunityModerationManager
import com.example.utils.CrashlyticsUtils
import com.example.utils.DreamReminderSettings
import com.example.utils.FirestoreProvider
import com.example.utils.MorningDreamReminderManager
import com.example.utils.PerformanceMonitor
import com.example.utils.UserManager
import com.example.utils.UserSession
import com.example.utils.WalletRepository
import com.example.utils.localizedString
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.Query
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    userId: String,
    userNameInitial: String = "Sadhak",
    onBackClick: (() -> Unit)? = null,
    onLogoutClick: (() -> Unit)? = null,
    onOpenHelpSupport: (() -> Unit)? = null,
    isDarkTheme: Boolean = false,
    onThemeToggle: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    fun showSnack(message: String) {
        coroutineScope.launch { snackbarHostState.showSnackbar(message) }
    }

    val userSession = remember { UserSession(context) }
    var currentLanguage by remember { mutableStateOf(AppLocaleManager.normalize(userSession.getLanguage())) }
    val isHindiSettings = currentLanguage == "hi"
    val currentAuthUser = remember { FirebaseAuth.getInstance().currentUser }
    val effectiveUserId = userId.ifBlank { currentAuthUser?.uid ?: userSession.getUserId() }

    val blockedUserIds by remember(effectiveUserId) {
        if (effectiveUserId.isBlank() || effectiveUserId == "guest_explorer") {
            flowOf(emptySet())
        } else {
            CommunityModerationManager.observeBlockedUsers(effectiveUserId)
        }
    }.collectAsState(initial = emptySet())

    val initialSanitizedName = remember(userNameInitial) {
        val candidate = if (userNameInitial.isNotBlank() &&
            !userNameInitial.equals("Sadhak", ignoreCase = true) &&
            !userNameInitial.equals("Devotee", ignoreCase = true)
        ) {
            userNameInitial
        } else {
            userSession.getUserName()
        }
        if (candidate.equals("Devotee", ignoreCase = true) || candidate.equals("Sadhak", ignoreCase = true)) "" else candidate
    }
    val initialSanitizedPhone = remember {
        userSession.getPhoneNumber().ifBlank { currentAuthUser?.phoneNumber.orEmpty() }
    }

    // User State (hydrated from Firestore users/{uid})
    var userName by remember { mutableStateOf(initialSanitizedName) }
    var phone by remember { mutableStateOf(initialSanitizedPhone) }
    var email by remember { mutableStateOf(currentAuthUser?.email.orEmpty()) }
    var dob by remember { mutableStateOf(userSession.getBirthDate()) }
    var birthTime by remember { mutableStateOf(userSession.getBirthTime()) }
    var birthPlace by remember { mutableStateOf(userSession.getBirthPlace()) }
    var gender by remember { mutableStateOf("") }
    var gotra by remember { mutableStateOf(userSession.getGotra()) }
    var avatarId by remember { mutableStateOf(userSession.getAvatarId()) }
    var isVerifiedSadhak by remember { mutableStateOf(false) }

    var userQuestions by remember { mutableStateOf<List<Map<String, Any>>>(emptyList()) }
    var isLoadingQuestions by remember { mutableStateOf(false) }

    DisposableEffect(effectiveUserId) {
        val currentAuth = FirebaseAuth.getInstance().currentUser
        if (effectiveUserId.isBlank() || effectiveUserId == "guest_explorer" || currentAuth == null || currentAuth.uid != effectiveUserId) {
            isLoadingQuestions = false
            userQuestions = emptyList()
            return@DisposableEffect onDispose { }
        }
        val db = FirestoreProvider.get(context)
        val userReg = db.collection("users").document(effectiveUserId)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    android.util.Log.w("SettingsScreen", "User listener error: ${err.message}")
                    return@addSnapshotListener
                }
                if (snap != null && snap.exists()) {
                    val data = snap.data ?: emptyMap()
                    (data["userName"]?.toString() ?: data["name"]?.toString())?.takeIf { it.isNotBlank() }?.let { userName = it }
                    (data["phoneNumber"]?.toString() ?: data["phone"]?.toString())?.takeIf { it.isNotBlank() }?.let { phone = it }
                    data["email"]?.toString()?.takeIf { it.isNotBlank() }?.let { email = it }
                    (data["birthDate"]?.toString() ?: data["dob"]?.toString())?.takeIf { it.isNotBlank() }?.let { dob = it }
                    data["birthTime"]?.toString()?.takeIf { it.isNotBlank() }?.let { birthTime = it }
                    data["birthPlace"]?.toString()?.takeIf { it.isNotBlank() }?.let { birthPlace = it }
                    data["gotra"]?.toString()?.takeIf { it.isNotBlank() }?.let { gotra = it }
                    data["gender"]?.toString()?.takeIf { it.isNotBlank() }?.let { gender = it }
                    data["avatarId"]?.toString()?.takeIf { it.isNotBlank() }?.let { avatarId = it }
                }
            }

        val sadhakReg = db.collection("sadhaks").document(effectiveUserId)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    android.util.Log.w("SettingsScreen", "Sadhak listener error: ${err.message}")
                    return@addSnapshotListener
                }
                if (snap != null && snap.exists()) {
                    isVerifiedSadhak = (snap.getBoolean("isVerified") ?: false) && snap.getString("status") == "APPROVED"
                } else {
                    isVerifiedSadhak = false
                }
            }

        isLoadingQuestions = true
        val questionsReg = db.collection("consultation_requests")
            .whereEqualTo("userId", effectiveUserId)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(20)
            .addSnapshotListener { snap, err ->
                isLoadingQuestions = false
                if (err != null) {
                    android.util.Log.w("SettingsScreen", "Consultation requests listener error: ${err.message}")
                    return@addSnapshotListener
                }
                if (snap != null) {
                    userQuestions = snap.documents
                        .sortedByDescending { it.getTimestamp("createdAt")?.seconds ?: 0L }
                        .map { doc ->
                            val data = doc.data ?: emptyMap()
                            mapOf(
                                "id" to doc.id,
                                "questionText" to (data["questionText"]?.toString() ?: data["dreamText"]?.toString() ?: data["topic"]?.toString() ?: ""),
                                "sadhakName" to (data["sadhakName"]?.toString() ?: data["providerName"]?.toString() ?: ""),
                                "status" to (data["status"]?.toString() ?: "Pending"),
                                "providerAnswer" to (data["providerAnswer"]?.toString() ?: data["answer"]?.toString() ?: ""),
                                "type" to (data["type"]?.toString() ?: "consultation")
                            )
                        }
                }
            }

        onDispose {
            userReg.remove()
            sadhakReg.remove()
            questionsReg.remove()
        }
    }

    var privacyUrl by remember { mutableStateOf("") }
    var termsUrl by remember { mutableStateOf("") }
    var refundUrl by remember { mutableStateOf("") }
    var grievanceUrl by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        FirestoreProvider.get(context).collection("app_config").document("settings").get()
            .addOnSuccessListener { snap ->
                if (snap != null && snap.exists()) {
                    privacyUrl = snap.getString("privacyUrl") ?: ""
                    termsUrl = snap.getString("termsUrl") ?: ""
                    refundUrl = snap.getString("refundUrl") ?: ""
                    grievanceUrl = snap.getString("grievanceUrl") ?: ""
                }
            }
    }

    var showBlockedUsersDialog by remember { mutableStateOf(false) }
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showSupportDialog by remember { mutableStateOf(false) }
    var showTermsDialog by remember { mutableStateOf(false) }
    var showLogoutConfirmDialog by remember { mutableStateOf(false) }
    var showPrivacyPolicyDialog by remember { mutableStateOf(false) }
    var showDisclaimerDialog by remember { mutableStateOf(false) }
    var showMeraDataDialog by remember { mutableStateOf(false) }
    var showWithdrawConsentDialog by remember { mutableStateOf(false) }
    var showDeleteAccountConfirm1Dialog by remember { mutableStateOf(false) }
    var showDeleteAccountConfirm2Dialog by remember { mutableStateOf(false) }
    var showReauthRequiredDialog by remember { mutableStateOf(false) }

    var isDeletingAccount by remember { mutableStateOf(false) }
    var deleteErrorMessage by remember { mutableStateOf<String?>(null) }
    var acknowledgeRefundForDeletion by remember { mutableStateOf(false) }
    val walletBalanceState by WalletRepository.balanceFlow.collectAsStateWithLifecycle()
    val deleteWalletBalance = (walletBalanceState ?: 0.0).coerceAtLeast(0.0)
    var isWithdrawingConsent by remember { mutableStateOf(false) }
    var isSavingProfile by remember { mutableStateOf(false) }
    var dailyNotificationsEnabled by remember { mutableStateOf(userSession.getDailyNotificationsEnabled()) }
    var dreamReminderState by remember { mutableStateOf(DreamReminderSettings()) }
    var showDreamReminderTimePicker by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        dreamReminderState = MorningDreamReminderManager.loadSettings(context)
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            coroutineScope.launch {
                val updated = MorningDreamReminderManager.saveAndSchedule(
                    context = context,
                    enabled = true,
                    hour = dreamReminderState.hour,
                    minute = dreamReminderState.minute
                )
                dreamReminderState = updated
                val formatted = MorningDreamReminderManager.formatTime(updated.hour, updated.minute, isHindiSettings)
                showSnack(context.localizedString(R.string.dream_reminder_enabled_toast, isHindiSettings, formatted))
            }
        } else {
            dreamReminderState = dreamReminderState.copy(enabled = false)
            showSnack(context.localizedString(R.string.dream_reminder_permission_denied, isHindiSettings))
        }
    }

    val isProfileIncomplete = userName.isBlank() || phone.isBlank()
    BackHandler(enabled = onBackClick != null) { onBackClick?.invoke() }

    Scaffold(
        modifier = Modifier.testTag("settings_screen"),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = colorScheme.background,
        topBar = {
            Surface(
                color = colorScheme.surface,
                shadowElevation = 2.dp,
                modifier = Modifier.testTag("settings_top_bar")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onBackClick != null) {
                        IconButton(
                            onClick = onBackClick,
                            modifier = Modifier.testTag("settings_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.profile_back_cd),
                                tint = colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                    } else {
                        Spacer(modifier = Modifier.width(12.dp))
                    }
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = colorScheme.onSurface,
                        modifier = Modifier.testTag("settings_title")
                    )
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .testTag("settings_list"),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 48.dp)
        ) {
            if (isProfileIncomplete) {
                item(key = "settings_incomplete_banner") {
                    Box(modifier = Modifier.testTag("settings_incomplete_banner")) {
                        SettingsProfileIncompleteBanner(onAddClick = { showEditProfileDialog = true })
                    }
                }
            }

            item(key = "settings_consultation_history") {
                Box(modifier = Modifier.testTag("settings_consultation_history_card")) {
                    SettingsConsultationHistoryCard(
                        userQuestions = userQuestions,
                        isLoadingQuestions = isLoadingQuestions
                    )
                }
            }

            item(key = "settings_preferences") {
                Box(modifier = Modifier.testTag("settings_preferences_card")) {
                    SettingsPreferencesCard(
                        isDarkTheme = isDarkTheme,
                        currentLanguage = currentLanguage,
                        dailyNotificationsEnabled = dailyNotificationsEnabled,
                        dreamReminderEnabled = dreamReminderState.enabled,
                        dreamReminderTimeFormatted = MorningDreamReminderManager.formatTime(
                            dreamReminderState.hour,
                            dreamReminderState.minute,
                            isHindiSettings
                        ),
                        onThemeToggle = { enabled ->
                            onThemeToggle(enabled)
                            showSnack(
                                context.localizedString(
                                    if (enabled) R.string.settings_theme_dark_enabled else R.string.settings_theme_light_enabled,
                                    isHindiSettings
                                )
                            )
                        },
                        onLanguageSelect = { code, labelRes ->
                            if (currentLanguage != code) {
                                currentLanguage = code
                                userSession.setLanguage(code)
                                UserManager.updateLanguagePreference(effectiveUserId, code)
                                AppLocaleManager.applyAppLocale(context, code)
                                val localizedCfg = AppLocaleManager.localizedConfiguration(context.resources.configuration, code)
                                val localizedCtx = context.createConfigurationContext(localizedCfg)
                                showSnack(localizedCtx.getString(R.string.language_changed_toast, localizedCtx.getString(labelRes)))
                            }
                        },
                        onNotificationsToggle = { enabled ->
                            dailyNotificationsEnabled = enabled
                            userSession.setDailyNotificationsEnabled(enabled)
                            coroutineScope.launch {
                                runCatching {
                                    val fcm = FirebaseMessaging.getInstance()
                                    if (enabled) fcm.subscribeToTopic("daily_guidance")
                                    else fcm.unsubscribeFromTopic("daily_guidance")
                                }.onFailure { e ->
                                    android.util.Log.w("SettingsScreen", "Failed to update daily_guidance topic", e)
                                }
                            }
                            showSnack(
                                context.localizedString(
                                    if (enabled) R.string.settings_notifications_enabled else R.string.settings_notifications_disabled,
                                    isHindiSettings
                                )
                            )
                        },
                        onDreamReminderToggle = { enabled ->
                            if (enabled) {
                                val hasPerm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.POST_NOTIFICATIONS
                                    ) == PackageManager.PERMISSION_GRANTED
                                } else {
                                    true
                                }
                                if (!hasPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    coroutineScope.launch {
                                        val updated = MorningDreamReminderManager.saveAndSchedule(
                                            context = context,
                                            enabled = true,
                                            hour = dreamReminderState.hour,
                                            minute = dreamReminderState.minute
                                        )
                                        dreamReminderState = updated
                                        val formatted = MorningDreamReminderManager.formatTime(updated.hour, updated.minute, isHindiSettings)
                                        showSnack(context.localizedString(R.string.dream_reminder_enabled_toast, isHindiSettings, formatted))
                                    }
                                }
                            } else {
                                coroutineScope.launch {
                                    val updated = MorningDreamReminderManager.saveAndSchedule(
                                        context = context,
                                        enabled = false,
                                        hour = dreamReminderState.hour,
                                        minute = dreamReminderState.minute
                                    )
                                    dreamReminderState = updated
                                    showSnack(context.localizedString(R.string.dream_reminder_disabled_toast, isHindiSettings))
                                }
                            }
                        },
                        onDreamReminderTimeClick = {
                            showDreamReminderTimePicker = true
                        },
                        onOpenSupportDialog = { showSupportDialog = true },
                        onOpenTermsDialog = { showTermsDialog = true },
                        onOpenHelpFaq = { onOpenHelpSupport?.invoke() }
                    )
                }
            }

            item(key = "settings_dpdp_privacy") {
                Box(modifier = Modifier.testTag("settings_dpdp_privacy_card")) {
                    SettingsDpdpPrivacyCard(
                        blockedUserCount = blockedUserIds.size,
                        onOpenPrivacyPolicy = { showPrivacyPolicyDialog = true },
                        onOpenDisclaimer = { showDisclaimerDialog = true },
                        onOpenMeraData = { showMeraDataDialog = true },
                        onOpenBlockedUsers = { showBlockedUsersDialog = true },
                        onOpenWithdrawConsent = { showWithdrawConsentDialog = true },
                        onOpenDeleteAccount = { showDeleteAccountConfirm1Dialog = true }
                    )
                }
            }

            item(key = "settings_legal") {
                Box(modifier = Modifier.testTag("settings_legal_card")) {
                    SettingsLegalSectionCard(
                        privacyUrl = privacyUrl,
                        termsUrl = termsUrl,
                        refundUrl = refundUrl,
                        grievanceUrl = grievanceUrl,
                        onFallbackOpenPrivacy = { showPrivacyPolicyDialog = true }
                    )
                }
            }

            if (onLogoutClick != null) {
                item(key = "settings_logout") {
                    OutlinedButton(
                        onClick = { showLogoutConfirmDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("logout_button"),
                        shape = RoundedCornerShape(15.dp),
                        border = BorderStroke(1.2.dp, colorScheme.error),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colorScheme.error)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Logout,
                            contentDescription = stringResource(R.string.cd_logout),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.settings_logout),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }

        SettingsScreenDialogsHost(
            context = context,
            userId = userId,
            effectiveUserId = effectiveUserId,
            userSession = userSession,
            userName = userName,
            phone = phone,
            email = email,
            dob = dob,
            birthTime = birthTime,
            birthPlace = birthPlace,
            gotra = gotra,
            gender = gender,
            blockedUserIds = blockedUserIds,
            deleteWalletBalance = deleteWalletBalance,
            isDeletingAccount = isDeletingAccount,
            acknowledgeRefundForDeletion = acknowledgeRefundForDeletion,
            deleteErrorMessage = deleteErrorMessage,
            isWithdrawingConsent = isWithdrawingConsent,
            isSavingProfile = isSavingProfile,
            showBlockedUsersDialog = showBlockedUsersDialog,
            showDisclaimerDialog = showDisclaimerDialog,
            showPrivacyPolicyDialog = showPrivacyPolicyDialog,
            showDeleteAccountConfirm1Dialog = showDeleteAccountConfirm1Dialog,
            showDeleteAccountConfirm2Dialog = showDeleteAccountConfirm2Dialog,
            showReauthRequiredDialog = showReauthRequiredDialog,
            showWithdrawConsentDialog = showWithdrawConsentDialog,
            showMeraDataDialog = showMeraDataDialog,
            showSupportDialog = showSupportDialog,
            showTermsDialog = showTermsDialog,
            showLogoutConfirmDialog = showLogoutConfirmDialog,
            showEditProfileDialog = showEditProfileDialog,
            onDismissBlockedUsers = { showBlockedUsersDialog = false },
            onDismissLegal = {
                showDisclaimerDialog = false
                showPrivacyPolicyDialog = false
            },
            onOpenPrivacyPolicy = { showPrivacyPolicyDialog = true },
            onDismissDeleteStep1 = { showDeleteAccountConfirm1Dialog = false },
            onContinueDeleteStep1 = {
                showDeleteAccountConfirm1Dialog = false
                deleteErrorMessage = null
                showDeleteAccountConfirm2Dialog = true
            },
            onAcknowledgeRefundChange = { acknowledgeRefundForDeletion = it },
            onDeletingChange = { isDeletingAccount = it },
            onDeleteErrorChange = { deleteErrorMessage = it },
            onDismissDeleteStep2 = {
                showDeleteAccountConfirm2Dialog = false
                acknowledgeRefundForDeletion = false
            },
            onShowReauth = {
                showDeleteAccountConfirm2Dialog = false
                showReauthRequiredDialog = true
            },
            onDismissReauth = { showReauthRequiredDialog = false },
            onRetryDeleteFromReauth = {
                showReauthRequiredDialog = false
                showDeleteAccountConfirm2Dialog = true
            },
            onWithdrawingChange = { isWithdrawingConsent = it },
            onDismissWithdraw = { showWithdrawConsentDialog = false },
            onDismissMeraData = { showMeraDataDialog = false },
            onOpenEditProfileFromMeraData = {
                showMeraDataDialog = false
                showEditProfileDialog = true
            },
            onDismissSupport = { showSupportDialog = false },
            onOpenHelpSupport = onOpenHelpSupport,
            onDismissTerms = { showTermsDialog = false },
            onDismissLogout = { showLogoutConfirmDialog = false },
            onLogoutClick = onLogoutClick,
            onSavingProfileChange = { isSavingProfile = it },
            onProfileSaved = { cleanName, cleanPhone, cleanDob, cleanTime, cleanPlace, cleanGotra ->
                userName = cleanName
                phone = cleanPhone
                dob = cleanDob
                birthTime = cleanTime
                birthPlace = cleanPlace
                gotra = cleanGotra
            },
            onDismissEditProfile = { showEditProfileDialog = false },
            showSnack = ::showSnack
        )

        if (showDreamReminderTimePicker) {
            DreamReminderTimePickerDialog(
                initialHour = dreamReminderState.hour,
                initialMinute = dreamReminderState.minute,
                isHindi = isHindiSettings,
                onDismiss = { showDreamReminderTimePicker = false },
                onConfirm = { pickedHour, pickedMinute ->
                    showDreamReminderTimePicker = false
                    coroutineScope.launch {
                        val updated = MorningDreamReminderManager.saveAndSchedule(
                            context = context,
                            enabled = dreamReminderState.enabled,
                            hour = pickedHour,
                            minute = pickedMinute
                        )
                        dreamReminderState = updated
                        if (updated.enabled) {
                            val formatted = MorningDreamReminderManager.formatTime(updated.hour, updated.minute, isHindiSettings)
                            showSnack(context.localizedString(R.string.dream_reminder_enabled_toast, isHindiSettings, formatted))
                        }
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DreamReminderTimePickerDialog(
    initialHour: Int,
    initialMinute: Int,
    isHindi: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (hour: Int, minute: Int) -> Unit
) {
    val context = LocalContext.current
    val timePickerState = rememberTimePickerState(
        initialHour = initialHour,
        initialMinute = initialMinute,
        is24Hour = false
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = context.localizedString(R.string.dream_reminder_picker_title, isHindi),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            TimePicker(state = timePickerState)
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(timePickerState.hour, timePickerState.minute) }) {
                Text(
                    text = context.localizedString(R.string.dream_reminder_picker_confirm, isHindi),
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = context.localizedString(R.string.dream_reminder_picker_cancel, isHindi))
            }
        }
    )
}
