package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.utils.CommunityModerationManager
import com.example.utils.CrashlyticsUtils
import com.example.utils.PerformanceMonitor
import com.example.utils.UserManager
import com.example.utils.UserSession
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.auth.FirebaseAuth

@Composable
internal fun SettingsScreenDialogsHost(
    context: Context,
    userId: String,
    effectiveUserId: String,
    userSession: UserSession,
    userName: String,
    phone: String,
    email: String,
    dob: String,
    birthTime: String,
    birthPlace: String,
    gotra: String,
    gender: String,
    blockedUserIds: Set<String>,
    deleteWalletBalance: Double,
    isDeletingAccount: Boolean,
    acknowledgeRefundForDeletion: Boolean,
    deleteErrorMessage: String?,
    isWithdrawingConsent: Boolean,
    isSavingProfile: Boolean,
    showBlockedUsersDialog: Boolean,
    showDisclaimerDialog: Boolean,
    showPrivacyPolicyDialog: Boolean,
    showDeleteAccountConfirm1Dialog: Boolean,
    showDeleteAccountConfirm2Dialog: Boolean,
    showReauthRequiredDialog: Boolean,
    showWithdrawConsentDialog: Boolean,
    showMeraDataDialog: Boolean,
    showSupportDialog: Boolean,
    showTermsDialog: Boolean,
    showLogoutConfirmDialog: Boolean,
    showEditProfileDialog: Boolean,
    onDismissBlockedUsers: () -> Unit,
    onDismissLegal: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onDismissDeleteStep1: () -> Unit,
    onContinueDeleteStep1: () -> Unit,
    onAcknowledgeRefundChange: (Boolean) -> Unit,
    onDeletingChange: (Boolean) -> Unit,
    onDeleteErrorChange: (String?) -> Unit,
    onDismissDeleteStep2: () -> Unit,
    onShowReauth: () -> Unit,
    onDismissReauth: () -> Unit,
    onRetryDeleteFromReauth: () -> Unit,
    onWithdrawingChange: (Boolean) -> Unit,
    onDismissWithdraw: () -> Unit,
    onDismissMeraData: () -> Unit,
    onOpenEditProfileFromMeraData: () -> Unit,
    onDismissSupport: () -> Unit,
    onOpenHelpSupport: (() -> Unit)?,
    onDismissTerms: () -> Unit,
    onDismissLogout: () -> Unit,
    onLogoutClick: (() -> Unit)?,
    onSavingProfileChange: (Boolean) -> Unit,
    onProfileSaved: (name: String, phone: String, dob: String, time: String, place: String, gotra: String) -> Unit,
    onDismissEditProfile: () -> Unit,
    showSnack: (String) -> Unit
) {
    if (showBlockedUsersDialog) {
        SettingsBlockedUsersDialog(
            blockedUserIds = blockedUserIds,
            onUnblockUser = { blockedId ->
                CommunityModerationManager.unblockUser(context = context, blockedId = blockedId)
            },
            onDismiss = onDismissBlockedUsers
        )
    }

    if (showDisclaimerDialog || showPrivacyPolicyDialog) {
        Dialog(
            onDismissRequest = onDismissLegal,
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            DpdpDisclaimerScreen(
                userId = userId,
                userSession = userSession,
                onBackClick = onDismissLegal
            )
        }
    }

    if (showDeleteAccountConfirm1Dialog) {
        SettingsDeleteAccountStep1Dialog(
            onContinue = onContinueDeleteStep1,
            onDismiss = onDismissDeleteStep1
        )
    }

    if (showDeleteAccountConfirm2Dialog) {
        SettingsDeleteAccountStep2Dialog(
            deleteWalletBalance = deleteWalletBalance,
            isDeletingAccount = isDeletingAccount,
            acknowledgeRefund = acknowledgeRefundForDeletion,
            deleteErrorMessage = deleteErrorMessage,
            onAcknowledgeChange = onAcknowledgeRefundChange,
            onConfirmDelete = {
                onDeletingChange(true)
                onDeleteErrorChange(null)
                UserManager.deleteAccountAndData(
                    uid = effectiveUserId,
                    acknowledgeRefund = acknowledgeRefundForDeletion
                ) { success, errorMsg, requiresReauth ->
                    onDeletingChange(false)
                    if (success) {
                        onDismissDeleteStep2()
                        userSession.clearSession()
                        showSnack(context.getString(R.string.settings_delete_success))
                        onLogoutClick?.invoke()
                    } else if (requiresReauth) {
                        onShowReauth()
                    } else {
                        onDeleteErrorChange(errorMsg ?: context.getString(R.string.settings_delete_error))
                    }
                }
            },
            onDismiss = onDismissDeleteStep2
        )
    }

    if (showReauthRequiredDialog) {
        SettingsReauthRequiredDialog(
            onReverify = {
                onDismissReauth()
                FirebaseAuth.getInstance().signOut()
                userSession.clearSession()
                showSnack(context.getString(R.string.settings_reauth_toast))
                onLogoutClick?.invoke()
            },
            onRetry = onRetryDeleteFromReauth,
            onDismiss = onDismissReauth
        )
    }

    if (showWithdrawConsentDialog) {
        SettingsWithdrawConsentDialog(
            isWithdrawingConsent = isWithdrawingConsent,
            onConfirm = {
                onWithdrawingChange(true)
                UserManager.withdrawConsent(effectiveUserId) { ok ->
                    onWithdrawingChange(false)
                    onDismissWithdraw()
                    if (ok) {
                        userSession.setGivenConsent(effectiveUserId, false)
                        userSession.setAnalyticsConsentEnabled(false)
                        runCatching { FirebaseAnalytics.getInstance(context).setAnalyticsCollectionEnabled(false) }
                        runCatching {
                            CrashlyticsUtils.setCrashlyticsCollectionEnabled(false)
                            CrashlyticsUtils.clearUserContext()
                        }
                        runCatching { PerformanceMonitor.setPerformanceCollectionEnabled(false) }
                        showSnack(context.getString(R.string.settings_withdraw_success))
                    } else {
                        showSnack(context.getString(R.string.settings_withdraw_error))
                    }
                }
            },
            onDismiss = onDismissWithdraw
        )
    }

    if (showMeraDataDialog) {
        SettingsMeraDataDialog(
            userName = userName,
            phone = phone,
            email = email,
            dob = dob,
            birthTime = birthTime,
            birthPlace = birthPlace,
            gotra = gotra,
            gender = gender,
            effectiveUserId = effectiveUserId,
            onEdit = onOpenEditProfileFromMeraData,
            onDismiss = onDismissMeraData
        )
    }

    if (showSupportDialog) {
        SettingsSupportDialog(
            onOpenSupport = {
                onDismissSupport()
                if (onOpenHelpSupport != null) {
                    onOpenHelpSupport()
                } else {
                    try {
                        context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:support@devbhasha.com")))
                    } catch (_: Exception) {
                        showSnack("support@devbhasha.com")
                    }
                }
            },
            onDismiss = onDismissSupport
        )
    }

    if (showTermsDialog) {
        SettingsTermsDialog(
            onViewLegal = {
                onDismissTerms()
                runCatching {
                    val intent = android.content.Intent(
                        android.content.Intent.ACTION_VIEW,
                        android.net.Uri.parse("https://devbhasha.com/terms/")
                    )
                    context.startActivity(intent)
                }.onFailure {
                    onOpenPrivacyPolicy()
                }
            },
            onDismiss = onDismissTerms
        )
    }

    if (showLogoutConfirmDialog) {
        SettingsLogoutConfirmDialog(
            onConfirm = {
                onDismissLogout()
                onLogoutClick?.invoke()
            },
            onDismiss = onDismissLogout
        )
    }

    if (showEditProfileDialog) {
        SettingsQuickEditProfileDialog(
            initialName = userName,
            initialPhone = phone,
            initialDob = dob,
            initialBirthTime = birthTime,
            initialBirthPlace = birthPlace,
            initialGotra = gotra,
            isSaving = isSavingProfile,
            onSave = { cleanName, cleanPhone, cleanDob, cleanTime, cleanPlace, cleanGotra ->
                onSavingProfileChange(true)
                val updates = buildMap<String, Any> {
                    put("userName", cleanName)
                    if (cleanPhone.isNotBlank()) put("phoneNumber", cleanPhone)
                    if (cleanDob.isNotBlank()) put("birthDate", cleanDob)
                    if (cleanTime.isNotBlank()) put("birthTime", cleanTime)
                    if (cleanPlace.isNotBlank()) put("birthPlace", cleanPlace)
                    if (cleanGotra.isNotBlank()) put("gotra", cleanGotra)
                }
                UserManager.updateFullProfile(effectiveUserId, updates) { ok ->
                    onSavingProfileChange(false)
                    if (ok) {
                        onProfileSaved(cleanName, cleanPhone, cleanDob, cleanTime, cleanPlace, cleanGotra)
                        userSession.saveUserSession(
                            userName = cleanName,
                            isLoggedIn = userSession.isLoggedIn(),
                            userId = userSession.getUserId().ifBlank { effectiveUserId },
                            phoneNumber = cleanPhone.ifBlank { userSession.getPhoneNumber() }
                        )
                        userSession.setBirthDate(cleanDob)
                        userSession.setBirthTime(cleanTime)
                        userSession.setBirthPlace(cleanPlace)
                        userSession.setGotra(cleanGotra)
                        onDismissEditProfile()
                        showSnack(context.getString(R.string.settings_profile_saved))
                    } else {
                        showSnack(context.getString(R.string.settings_profile_save_error))
                    }
                }
            },
            onDismiss = onDismissEditProfile
        )
    }
}
