package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.DevShimmerBox
import com.example.ui.components.SadhakAvatar
import com.example.ui.components.SessionController
import com.example.ui.components.SessionStatusBar
import com.example.ui.models.SadhakItem
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.OfferAntiqueGold
import com.example.ui.theme.OfferCharcoalStart
import com.example.ui.theme.OfferWarmGoldMuted
import com.example.ui.theme.online
import com.example.utils.HapticFeedbackHelper
import com.example.utils.localizedString

@Composable
internal fun CallPermissionRationaleDialog(
    isHindi: Boolean,
    onAllow: () -> Unit,
    onCancel: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val dialogShape = RoundedCornerShape(20.dp)
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = dialogShape,
        containerColor = colorScheme.background,
        tonalElevation = 0.dp,
        modifier = Modifier.border(1.dp, colorScheme.outline, dialogShape),
        title = {
            Text(
                text = context.localizedString(R.string.call_mic_rationale_title, isHindi),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = colorScheme.onBackground
            )
        },
        text = {
            Text(
                text = context.localizedString(R.string.call_mic_rationale_body, isHindi),
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Button(
                onClick = onAllow,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colorScheme.primary,
                    contentColor = colorScheme.onPrimary
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("mic_rationale_allow_button")
            ) {
                Text(
                    text = context.localizedString(R.string.call_allow_cta, isHindi),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onCancel,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("mic_rationale_cancel_button")
            ) {
                Text(
                    text = context.localizedString(R.string.call_end_call_cta, isHindi),
                    style = MaterialTheme.typography.labelLarge,
                    color = colorScheme.onSurfaceVariant
                )
            }
        }
    )
}

@Composable
internal fun CallPermissionSettingsDialog(
    isHindi: Boolean,
    onOpenSettings: () -> Unit,
    onCancel: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val dialogShape = RoundedCornerShape(20.dp)
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = dialogShape,
        containerColor = colorScheme.background,
        tonalElevation = 0.dp,
        modifier = Modifier.border(1.dp, colorScheme.outline, dialogShape),
        title = {
            Text(
                text = context.localizedString(R.string.call_mic_settings_title, isHindi),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = colorScheme.onBackground
            )
        },
        text = {
            Text(
                text = context.localizedString(R.string.call_mic_settings_body, isHindi),
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Button(
                onClick = onOpenSettings,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colorScheme.primary,
                    contentColor = colorScheme.onPrimary
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("mic_open_settings_button")
            ) {
                Text(
                    text = context.localizedString(R.string.call_open_settings_cta, isHindi),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onCancel,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("mic_settings_cancel_button")
            ) {
                Text(
                    text = context.localizedString(R.string.call_end_call_cta, isHindi),
                    style = MaterialTheme.typography.labelLarge,
                    color = colorScheme.onSurfaceVariant
                )
            }
        }
    )
}

@Composable
internal fun EndCallConfirmDialog(
    isHindi: Boolean,
    onConfirmEnd: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val dialogShape = RoundedCornerShape(20.dp)
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = dialogShape,
        containerColor = colorScheme.background,
        tonalElevation = 0.dp,
        modifier = Modifier.border(1.dp, colorScheme.outline, dialogShape),
        title = {
            Text(
                text = context.localizedString(R.string.call_end_confirm_title, isHindi),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = colorScheme.onBackground
            )
        },
        text = {
            Text(
                text = context.localizedString(R.string.call_end_confirm_body, isHindi),
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirmEnd,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ErrorRed,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("confirm_end_call_button")
            ) {
                Text(
                    text = context.localizedString(R.string.call_end_call_cta, isHindi),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(
                    text = context.localizedString(R.string.call_continue_cta, isHindi),
                    style = MaterialTheme.typography.labelLarge,
                    color = colorScheme.onSurfaceVariant
                )
            }
        }
    )
}

@Composable
internal fun CallStatusHeader(
    isCallConnected: Boolean,
    callStatus: String,
    formattedDuration: String,
    initialQuestion: String,
    callError: String?,
    pulseAlpha: Float,
    sessionController: SessionController,
    isHindi: Boolean,
    onAddBalance: () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = OfferCharcoalStart.copy(alpha = 0.85f),
            border = BorderStroke(
                1.dp,
                if (isCallConnected) colorScheme.online.copy(alpha = 0.55f)
                else OfferAntiqueGold.copy(alpha = 0.35f)
            )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val dotColor = if (isCallConnected) colorScheme.online else OfferAntiqueGold
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (!isCallConnected) dotColor.copy(alpha = pulseAlpha) else dotColor)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = when {
                        isCallConnected -> context.localizedString(R.string.call_status_active, isHindi, formattedDuration)
                        callStatus == "REJECTED" -> context.localizedString(R.string.call_status_rejected, isHindi)
                        else -> context.localizedString(R.string.call_status_calling, isHindi)
                    },
                    style = MaterialTheme.typography.labelLarge.copy(
                        color = colorScheme.onBackground,
                        fontWeight = FontWeight.SemiBold
                    )
                )
            }
        }

        if (sessionController.isStarting && !isCallConnected) {
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                shape = CircleShape,
                color = OfferCharcoalStart.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, OfferAntiqueGold.copy(alpha = 0.25f)),
                modifier = Modifier.testTag("call_connecting_shimmer")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DevShimmerBox(
                        modifier = Modifier
                            .width(12.dp)
                            .height(12.dp),
                        cornerRadius = 6.dp
                    )
                    Text(
                        text = context.localizedString(R.string.call_connecting_shimmer_label, isHindi),
                        style = MaterialTheme.typography.labelSmall,
                        color = OfferWarmGoldMuted
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Lock,
                contentDescription = null,
                tint = OfferWarmGoldMuted.copy(alpha = 0.85f),
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = context.localizedString(R.string.call_private_secure_label, isHindi),
                style = MaterialTheme.typography.labelSmall.copy(
                    color = colorScheme.onSurfaceVariant
                )
            )
        }

        if (initialQuestion.isNotBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                color = colorScheme.surfaceContainerLow.copy(alpha = 0.88f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, colorScheme.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("call_question_note")
            ) {
                Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .fillMaxHeight()
                            .background(colorScheme.primary)
                    )
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                        Text(
                            text = context.localizedString(R.string.call_your_question_label, isHindi),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = OfferWarmGoldMuted
                            )
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = initialQuestion.trim(),
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = colorScheme.onSurface
                            ),
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        SessionStatusBar(
            controller = sessionController,
            isHindi = isHindi,
            darkBackground = true,
            onAddBalance = onAddBalance
        )

        callError?.let { errorMsg ->
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                color = colorScheme.errorContainer,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, colorScheme.error.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("call_error_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.ErrorOutline,
                        contentDescription = null,
                        tint = colorScheme.onErrorContainer,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = errorMsg,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = colorScheme.onErrorContainer,
                            fontWeight = FontWeight.Medium
                        ),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
internal fun CallAvatarStage(
    sadhak: SadhakItem,
    isCallConnected: Boolean,
    callStatus: String,
    rippleProgress: Float,
    isHindi: Boolean
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val displayName = if (isHindi) sadhak.nameHi.ifBlank { sadhak.nameEn } else sadhak.nameEn.ifBlank { sadhak.nameHi }
    val displayTitle = if (isHindi) sadhak.titleHi.ifBlank { sadhak.titleEn } else sadhak.titleEn.ifBlank { sadhak.titleHi }
    val ringColor = if (isCallConnected) colorScheme.online else OfferAntiqueGold

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(176.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(size.width / 2f, size.height / 2f)
                val baseR = 57.dp.toPx()
                if (!isCallConnected) {
                    val r1 = baseR + rippleProgress * 30.dp.toPx()
                    val a1 = (1f - rippleProgress) * 0.45f
                    drawCircle(
                        color = ringColor.copy(alpha = a1),
                        radius = r1,
                        center = c,
                        style = Stroke(width = 1.8.dp.toPx())
                    )
                    val p2 = (rippleProgress + 0.5f) % 1f
                    val r2 = baseR + p2 * 30.dp.toPx()
                    val a2 = (1f - p2) * 0.32f
                    drawCircle(
                        color = ringColor.copy(alpha = a2),
                        radius = r2,
                        center = c,
                        style = Stroke(width = 1.2.dp.toPx())
                    )
                } else {
                    drawCircle(
                        color = ringColor.copy(alpha = 0.28f),
                        radius = baseR + 10.dp.toPx(),
                        center = c,
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                    drawCircle(
                        color = ringColor.copy(alpha = 0.14f),
                        radius = baseR + 22.dp.toPx(),
                        center = c,
                        style = Stroke(width = 1.dp.toPx())
                    )
                }
            }

            SadhakAvatar(
                sadhak = sadhak,
                isHindi = isHindi,
                size = 110.dp,
                borderColor = ringColor,
                borderWidth = 2.5.dp,
                backgroundColor = OfferCharcoalStart,
                initialTextColor = colorScheme.onBackground,
                initialFontSize = 40.sp,
                showOnlineBadge = false
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = displayName,
            style = MaterialTheme.typography.headlineSmall.copy(
                color = colorScheme.onBackground,
                fontWeight = FontWeight.Bold
            ),
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.semantics { heading() }
        )

        if (displayTitle.isNotBlank()) {
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = displayTitle,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = OfferWarmGoldMuted,
                    fontWeight = FontWeight.Medium
                ),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Surface(
            color = OfferCharcoalStart.copy(alpha = 0.78f),
            border = BorderStroke(
                1.dp,
                if (isCallConnected) colorScheme.online.copy(alpha = 0.45f)
                else OfferAntiqueGold.copy(alpha = 0.32f)
            ),
            shape = CircleShape
        ) {
            Text(
                text = when {
                    isCallConnected -> context.localizedString(R.string.call_badge_live, isHindi)
                    callStatus == "REJECTED" -> context.localizedString(R.string.call_badge_busy, isHindi)
                    else -> context.localizedString(R.string.call_badge_ringing, isHindi)
                },
                style = MaterialTheme.typography.labelSmall.copy(
                    color = colorScheme.onSurface,
                    fontWeight = FontWeight.Medium
                ),
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
internal fun CallControlsTray(
    isMuted: Boolean,
    isSpeakerOn: Boolean,
    isHindi: Boolean,
    onToggleMute: () -> Unit,
    onEndCallClick: () -> Unit,
    onToggleSpeaker: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val colorScheme = MaterialTheme.colorScheme
    val muteStateDesc = context.localizedString(
        if (isMuted) R.string.call_state_muted else R.string.call_state_unmuted,
        isHindi
    )
    val speakerStateDesc = context.localizedString(
        if (isSpeakerOn) R.string.call_state_speaker_on else R.string.call_state_speaker_off,
        isHindi
    )

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = colorScheme.surfaceContainerLow.copy(alpha = 0.90f),
        border = BorderStroke(1.dp, OfferAntiqueGold.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = {
                        HapticFeedbackHelper.playLightTap(haptic)
                        onToggleMute()
                    },
                    modifier = Modifier
                        .size(58.dp)
                        .clip(CircleShape)
                        .background(
                            if (isMuted) colorScheme.onBackground else colorScheme.surfaceContainerHigh
                        )
                        .border(
                            1.dp,
                            if (isMuted) colorScheme.onBackground else OfferAntiqueGold.copy(alpha = 0.25f),
                            CircleShape
                        )
                        .semantics {
                            role = Role.Button
                            selected = isMuted
                            stateDescription = muteStateDesc
                        }
                        .testTag("call_mute_button")
                ) {
                    Icon(
                        imageVector = if (isMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                        contentDescription = context.localizedString(
                            if (isMuted) R.string.call_unmute_cd else R.string.call_mute_cd,
                            isHindi
                        ),
                        tint = if (isMuted) OfferCharcoalStart else colorScheme.onBackground,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = context.localizedString(
                        if (isMuted) R.string.call_muted_label else R.string.call_mic_label,
                        isHindi
                    ),
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = if (isMuted) colorScheme.onBackground else colorScheme.onSurfaceVariant,
                        fontWeight = if (isMuted) FontWeight.SemiBold else FontWeight.Medium
                    )
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = {
                        HapticFeedbackHelper.playLightTap(haptic)
                        onEndCallClick()
                    },
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(ErrorRed)
                        .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                        .semantics { role = Role.Button }
                        .testTag("call_end_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.CallEnd,
                        contentDescription = context.localizedString(R.string.call_end_call_cta, isHindi),
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = context.localizedString(R.string.call_end_call_cta, isHindi),
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = colorScheme.error,
                        fontWeight = FontWeight.SemiBold
                    )
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = {
                        HapticFeedbackHelper.playLightTap(haptic)
                        onToggleSpeaker()
                    },
                    modifier = Modifier
                        .size(58.dp)
                        .clip(CircleShape)
                        .background(
                            if (isSpeakerOn) colorScheme.primary else colorScheme.surfaceContainerHigh
                        )
                        .border(
                            1.dp,
                            if (isSpeakerOn) colorScheme.primary else OfferAntiqueGold.copy(alpha = 0.25f),
                            CircleShape
                        )
                        .semantics {
                            role = Role.Button
                            selected = isSpeakerOn
                            stateDescription = speakerStateDesc
                        }
                        .testTag("call_speaker_button")
                ) {
                    Icon(
                        imageVector = if (isSpeakerOn) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = context.localizedString(R.string.call_speaker_cd, isHindi),
                        tint = if (isSpeakerOn) colorScheme.onPrimary else colorScheme.onBackground,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = context.localizedString(
                        if (isSpeakerOn) R.string.call_speaker_on_label else R.string.call_speaker_label,
                        isHindi
                    ),
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = if (isSpeakerOn) colorScheme.onBackground else colorScheme.onSurfaceVariant,
                        fontWeight = if (isSpeakerOn) FontWeight.SemiBold else FontWeight.Medium
                    )
                )
            }
        }
    }
}
