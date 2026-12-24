package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.SadhakAvatar
import com.example.ui.components.SessionController
import com.example.ui.components.SessionStatusBar
import com.example.ui.models.SadhakItem
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.online
import com.example.utils.localizedString

@Composable
internal fun CallPermissionRationaleDialog(
    isHindi: Boolean,
    onAllow: () -> Unit,
    onCancel: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = context.localizedString(R.string.call_mic_rationale_title, isHindi),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Text(
                text = context.localizedString(R.string.call_mic_rationale_body, isHindi),
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            Button(
                onClick = onAllow,
                modifier = Modifier.testTag("mic_rationale_allow_button")
            ) {
                Text(context.localizedString(R.string.call_allow_cta, isHindi))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onCancel,
                modifier = Modifier.testTag("mic_rationale_cancel_button")
            ) {
                Text(context.localizedString(R.string.call_end_call_cta, isHindi))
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
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = context.localizedString(R.string.call_mic_settings_title, isHindi),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Text(
                text = context.localizedString(R.string.call_mic_settings_body, isHindi),
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            Button(
                onClick = onOpenSettings,
                modifier = Modifier.testTag("mic_open_settings_button")
            ) {
                Text(context.localizedString(R.string.call_open_settings_cta, isHindi))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onCancel,
                modifier = Modifier.testTag("mic_settings_cancel_button")
            ) {
                Text(context.localizedString(R.string.call_end_call_cta, isHindi))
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
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = context.localizedString(R.string.call_end_confirm_title, isHindi),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Text(
                text = context.localizedString(R.string.call_end_confirm_body, isHindi),
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirmEnd,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                modifier = Modifier.testTag("confirm_end_call_button")
            ) {
                Text(context.localizedString(R.string.call_end_call_cta, isHindi))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(context.localizedString(R.string.call_continue_cta, isHindi))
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
        modifier = Modifier.padding(top = 12.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = colorScheme.onBackground.copy(alpha = 0.10f),
            border = BorderStroke(1.dp, colorScheme.onBackground.copy(alpha = 0.16f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val dotColor = if (isCallConnected) colorScheme.online else colorScheme.primary
                Box(
                    modifier = Modifier
                        .size(9.dp)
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
                        color = colorScheme.onBackground
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Lock,
                contentDescription = null,
                tint = colorScheme.onSurfaceVariant,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = context.localizedString(R.string.call_private_secure_label, isHindi),
                style = MaterialTheme.typography.bodySmall.copy(
                    color = colorScheme.onSurfaceVariant
                )
            )
        }

        if (initialQuestion.isNotBlank()) {
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                color = colorScheme.surfaceContainerLow.copy(alpha = 0.85f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("call_question_note")
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Text(
                        text = context.localizedString(R.string.call_your_question_label, isHindi),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = colorScheme.onSurfaceVariant
                        )
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = initialQuestion.trim(),
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = colorScheme.onSurface
                        ),
                        maxLines = 3
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        SessionStatusBar(
            controller = sessionController,
            isHindi = isHindi,
            darkBackground = true,
            onAddBalance = onAddBalance
        )

        callError?.let { errorMsg ->
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                color = colorScheme.errorContainer,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, colorScheme.error.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("call_error_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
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

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(196.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(size.width / 2f, size.height / 2f)
                val baseR = 62.dp.toPx()
                val ringColor = if (isCallConnected) colorScheme.online else colorScheme.primary
                if (!isCallConnected) {
                    val r1 = baseR + rippleProgress * 34.dp.toPx()
                    val a1 = (1f - rippleProgress) * 0.45f
                    drawCircle(
                        color = ringColor.copy(alpha = a1),
                        radius = r1,
                        center = c,
                        style = Stroke(width = 2.dp.toPx())
                    )
                    val p2 = (rippleProgress + 0.5f) % 1f
                    val r2 = baseR + p2 * 34.dp.toPx()
                    val a2 = (1f - p2) * 0.35f
                    drawCircle(
                        color = ringColor.copy(alpha = a2),
                        radius = r2,
                        center = c,
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                } else {
                    drawCircle(
                        color = ringColor.copy(alpha = 0.25f),
                        radius = baseR + 12.dp.toPx(),
                        center = c,
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                    drawCircle(
                        color = ringColor.copy(alpha = 0.12f),
                        radius = baseR + 26.dp.toPx(),
                        center = c,
                        style = Stroke(width = 1.dp.toPx())
                    )
                }
            }

            SadhakAvatar(
                sadhak = sadhak,
                isHindi = isHindi,
                size = 122.dp,
                borderColor = if (isCallConnected) colorScheme.online else colorScheme.primary,
                borderWidth = 3.dp,
                backgroundColor = colorScheme.surfaceContainerHigh,
                initialTextColor = colorScheme.onSurface,
                initialFontSize = 44.sp,
                showOnlineBadge = false
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = if (isHindi) sadhak.nameHi else sadhak.nameEn,
            style = MaterialTheme.typography.headlineMedium.copy(
                color = colorScheme.onBackground
            ),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = if (isHindi) sadhak.titleHi else sadhak.titleEn,
            style = MaterialTheme.typography.bodyMedium.copy(
                color = colorScheme.secondary,
                fontWeight = FontWeight.Medium
            ),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(12.dp))

        Surface(
            color = colorScheme.onBackground.copy(alpha = 0.08f),
            border = BorderStroke(1.dp, colorScheme.onBackground.copy(alpha = 0.10f)),
            shape = CircleShape
        ) {
            Text(
                text = when {
                    isCallConnected -> context.localizedString(R.string.call_badge_live, isHindi)
                    callStatus == "REJECTED" -> context.localizedString(R.string.call_badge_busy, isHindi)
                    else -> context.localizedString(R.string.call_badge_ringing, isHindi)
                },
                style = MaterialTheme.typography.labelMedium.copy(
                    color = colorScheme.onSurface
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
    val colorScheme = MaterialTheme.colorScheme

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = colorScheme.onBackground.copy(alpha = 0.06f),
        border = BorderStroke(1.dp, colorScheme.onBackground.copy(alpha = 0.10f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = onToggleMute,
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(
                            if (isMuted) colorScheme.onBackground else colorScheme.onBackground.copy(alpha = 0.14f)
                        )
                        .testTag("call_mute_button")
                ) {
                    Icon(
                        imageVector = if (isMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                        contentDescription = context.localizedString(
                            if (isMuted) R.string.call_unmute_cd else R.string.call_mute_cd,
                            isHindi
                        ),
                        tint = if (isMuted) colorScheme.background else colorScheme.onBackground,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = context.localizedString(
                        if (isMuted) R.string.call_muted_label else R.string.call_mic_label,
                        isHindi
                    ),
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = colorScheme.onSurfaceVariant
                    )
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = onEndCallClick,
                    modifier = Modifier
                        .size(72.dp)
                        .shadow(10.dp, CircleShape)
                        .clip(CircleShape)
                        .background(ErrorRed)
                        .testTag("call_end_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.CallEnd,
                        contentDescription = context.localizedString(R.string.call_end_call_cta, isHindi),
                        tint = Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = context.localizedString(R.string.call_end_call_cta, isHindi),
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = colorScheme.error,
                        fontWeight = FontWeight.SemiBold
                    )
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = onToggleSpeaker,
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(
                            if (isSpeakerOn) colorScheme.primary else colorScheme.onBackground.copy(alpha = 0.14f)
                        )
                        .testTag("call_speaker_button")
                ) {
                    Icon(
                        imageVector = if (isSpeakerOn) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = context.localizedString(R.string.call_speaker_cd, isHindi),
                        tint = if (isSpeakerOn) colorScheme.onPrimary else colorScheme.onBackground,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = context.localizedString(
                        if (isSpeakerOn) R.string.call_speaker_on_label else R.string.call_speaker_label,
                        isHindi
                    ),
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = colorScheme.onSurfaceVariant
                    )
                )
            }
        }
    }
}
