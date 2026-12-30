package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.components.DevSheetDragHandle
import com.example.ui.models.getAvatarById
import com.example.ui.theme.DeepSaffron
import com.example.ui.theme.LocalDarkTheme
import com.example.ui.theme.OnPrimaryLight
import com.example.ui.theme.online
import com.example.utils.HapticFeedbackHelper
import com.example.utils.UserSession
import com.example.utils.UserSessionViewModel
import com.example.utils.localizedString
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

/**
 * 2. Bento Editorial Profile Bottom Sheet
 */
@Suppress("UNUSED_PARAMETER")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BentoEditorialProfileSheet(
    userName: String,
    userEmail: String,
    balanceAmount: Double?,
    freeMins: Int = 0,
    onDismiss: () -> Unit,
    onEditProfile: () -> Unit,
    onConsultationHistory: () -> Unit = {},
    onSettingsClick: () -> Unit,
    onLogoutClick: () -> Unit,
    onBalanceClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val userSession = remember { UserSession(context) }
    val isHi = userSession.isHindi()
    var showLogoutConfirmDialog by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.background,
        scrimColor = Color.Black.copy(alpha = 0.45f),
        tonalElevation = 0.dp,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { DevSheetDragHandle() }
    ) {
        val haptic = LocalHapticFeedback.current
        val sheetCoroutineScope = rememberCoroutineScope()
        val sheetSnackbarHostState = remember { SnackbarHostState() }
        fun showSheetSnack(msg: String) {
            sheetCoroutineScope.launch {
                sheetSnackbarHostState.showSnackbar(msg)
            }
        }
        val colorScheme = MaterialTheme.colorScheme
        val isDark = LocalDarkTheme.current
        val cardBg = if (isDark) colorScheme.surfaceContainerLow else colorScheme.surfaceContainerLowest
        val isAuthenticated = userSession.isAuthenticatedUser()
        val globalAvatarId by UserSessionViewModel.globalAvatarIdFlow.collectAsStateWithLifecycle()
        var currentAvatarId by remember(globalAvatarId, isAuthenticated) {
            mutableStateOf(if (isAuthenticated) globalAvatarId.ifBlank { userSession.getAvatarId() } else "")
        }
        val hasSelectedAvatar = isAuthenticated && currentAvatarId.startsWith("avatar_")
        val avatar = remember(currentAvatarId) { getAvatarById(currentAvatarId) }
        var showAvatarModalDialog by remember { mutableStateOf(false) }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 2.dp, bottom = 20.dp)
            ) {
                val fallbackDisplayName = context.localizedString(R.string.profile_modal_default_name, isHi)
                val cleanDisplayName = if (!isAuthenticated) {
                    context.localizedString(R.string.profile_modal_guest_name, isHi)
                } else {
                    userName.trim().takeUnless {
                        it.isBlank() || it.equals("Sadhak", ignoreCase = true) ||
                            it.equals("Devotee", ignoreCase = true) ||
                            it.equals("Guest", ignoreCase = true) || it == "अतिथि"
                    } ?: fallbackDisplayName
                }
                val cleanInitial = cleanDisplayName.take(1).uppercase()

                val authUser = remember { runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull() }
                val resolvedEmail = userEmail.trim().ifBlank { authUser?.email?.trim().orEmpty() }
                val resolvedPhone = userSession.getPhoneNumber().trim().ifBlank { authUser?.phoneNumber?.trim().orEmpty() }
                val subtitleDefault = context.localizedString(R.string.profile_modal_default_subtitle, isHi)
                val profileSubtitle = when {
                    !isAuthenticated -> context.localizedString(R.string.profile_modal_guest_subtitle, isHi)
                    resolvedEmail.isNotBlank() -> resolvedEmail
                    resolvedPhone.isNotBlank() -> resolvedPhone
                    else -> subtitleDefault
                }

                ProfileHeaderRow(
                    cleanDisplayName = cleanDisplayName,
                    cleanInitial = cleanInitial,
                    profileSubtitle = profileSubtitle,
                    hasSelectedAvatar = hasSelectedAvatar,
                    avatar = avatar,
                    isHi = isHi,
                    showEditBadge = isAuthenticated,
                    onAvatarClick = {
                        HapticFeedbackHelper.playClick(haptic)
                        if (userSession.isAuthenticatedUser()) {
                            showAvatarModalDialog = true
                        } else {
                            showSheetSnack(context.localizedString(R.string.profile_modal_avatar_login_required, isHi))
                        }
                    }
                )

                Spacer(modifier = Modifier.height(14.dp))

                if (isAuthenticated) {
                    // Balanced 2-column Stats Row (matching height via IntrinsicSize.Min + fillMaxHeight)
                    val verifiedPillBg = colorScheme.online.copy(alpha = if (isDark) 0.18f else 0.13f)
                    val verifiedPillText = colorScheme.online
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ProfileStatBox(
                            label = context.localizedString(R.string.profile_modal_stat_balance, isHi),
                            value = balanceAmount?.let { "₹${it.toInt()}" } ?: "—",
                            actionHint = context.localizedString(R.string.profile_modal_add_balance, isHi),
                            actionHintTestTag = "profile_balance_add_hint",
                            onClick = onBalanceClick,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag("profile_balance_kpi_card")
                        )
                        ProfileStatBox(
                            label = context.localizedString(R.string.profile_modal_stat_status, isHi),
                            value = context.localizedString(R.string.profile_modal_verified_value, isHi),
                            badgeContainerColor = verifiedPillBg,
                            badgeContentColor = verifiedPillText,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag("profile_verified_kpi_card")
                        )
                    }
                } else {
                    // Compact Warm Ivory Sign-In Prompt Card for Guest Mode
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, colorScheme.outline),
                        shadowElevation = 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_guest_benefit_card")
                    ) {
                        Text(
                            text = context.localizedString(R.string.profile_modal_guest_card, isHi),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Grouped menu rows inside a crisp 1dp bordered card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, colorScheme.outline),
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_menu_card")
                ) {
                    Column {
                        if (isAuthenticated) {
                            ProfileMenuRow(
                                icon = Icons.Outlined.Edit,
                                title = context.localizedString(R.string.profile_modal_edit_details, isHi),
                                onClick = onEditProfile
                            )
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = colorScheme.outline.copy(alpha = if (isDark) 0.55f else 0.72f),
                                modifier = Modifier.padding(horizontal = 14.dp)
                            )
                            ProfileMenuRow(
                                icon = Icons.Outlined.History,
                                title = context.localizedString(R.string.settings_consultation_history_title, isHi),
                                onClick = onConsultationHistory
                            )
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = colorScheme.outline.copy(alpha = if (isDark) 0.55f else 0.72f),
                                modifier = Modifier.padding(horizontal = 14.dp)
                            )
                        }
                        ProfileMenuRow(
                            icon = Icons.Outlined.Settings,
                            title = context.localizedString(R.string.profile_modal_settings, isHi),
                            onClick = onSettingsClick
                        )
                    }
                }

                // Sign In (Guest) / Log Out (Signed-in)
                if (!isAuthenticated) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = onLogoutClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("profile_sign_in_button"),
                        shape = RoundedCornerShape(15.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isDark) DeepSaffron else colorScheme.primary,
                            contentColor = if (isDark) OnPrimaryLight else colorScheme.onPrimary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Login,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = context.localizedString(R.string.profile_modal_sign_in, isHi),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = colorScheme.outline.copy(alpha = if (isDark) 0.55f else 0.75f)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        TextButton(
                            onClick = { showLogoutConfirmDialog = true },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("profile_log_out_button"),
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = colorScheme.error
                            )
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Logout,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = context.localizedString(R.string.profile_modal_log_out, isHi),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Medium
                                )
                            )
                        }
                    }
                }
            }

            SnackbarHost(
                hostState = sheetSnackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }

        if (showLogoutConfirmDialog) {
            AlertDialog(
                onDismissRequest = { showLogoutConfirmDialog = false },
                shape = RoundedCornerShape(20.dp),
                containerColor = cardBg,
                title = {
                    Text(
                        text = context.localizedString(R.string.profile_modal_logout_title, isHi),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onSurface
                    )
                },
                text = {
                    Text(
                        text = context.localizedString(R.string.profile_modal_logout_body, isHi),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showLogoutConfirmDialog = false
                            onLogoutClick()
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = context.localizedString(R.string.profile_modal_log_out, isHi),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { showLogoutConfirmDialog = false },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = context.localizedString(R.string.profile_modal_cancel, isHi),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )
        }

        // Full Sadhak Avatar Picker Dialog (accessible by tapping the header avatar)
        if (isAuthenticated && showAvatarModalDialog) {
            val modalInitial = userName.trim().takeUnless {
                it.isBlank() || it.equals("Sadhak", ignoreCase = true) || it.equals("Devotee", ignoreCase = true)
            }?.take(1)?.uppercase() ?: context.localizedString(R.string.profile_modal_initial_fallback, isHi)
            DevbhashaAvatarPickerSheet(
                currentAvatarId = currentAvatarId,
                onDismiss = { showAvatarModalDialog = false },
                onAvatarSelected = { newAvatarId ->
                    if (userSession.setAvatarId(newAvatarId)) {
                        currentAvatarId = newAvatarId
                        showAvatarModalDialog = false
                        showSheetSnack(
                            if (newAvatarId.isBlank()) {
                                context.localizedString(R.string.profile_modal_initials_saved, isHi)
                            } else {
                                context.localizedString(R.string.profile_modal_avatar_saved, isHi)
                            }
                        )
                    } else {
                        showAvatarModalDialog = false
                        showSheetSnack(context.localizedString(R.string.profile_modal_avatar_login_required, isHi))
                    }
                },
                isHindi = isHi,
                userInitial = modalInitial
            )
        }
    }
}
