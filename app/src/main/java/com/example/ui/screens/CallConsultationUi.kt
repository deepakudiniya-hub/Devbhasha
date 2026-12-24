package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.SessionController
import com.example.ui.models.SadhakItem
import com.example.ui.theme.DevbhashaTheme
import com.example.ui.theme.online

@Composable
internal fun CallConsultationDialogs(
    isHindi: Boolean,
    hasMicPermission: Boolean,
    showMicRationaleDialog: Boolean,
    showMicSettingsDialog: Boolean,
    showEndCallConfirmDialog: Boolean,
    onAllowMicPermission: () -> Unit,
    onOpenMicSettings: () -> Unit,
    onCancelCall: () -> Unit,
    onDismissRationale: () -> Unit,
    onDismissSettings: () -> Unit,
    onConfirmEndCall: () -> Unit,
    onDismissEndCall: () -> Unit
) {
    if (showMicRationaleDialog && !hasMicPermission) {
        Box(modifier = Modifier.testTag("call_mic_rationale_dialog")) {
            CallPermissionRationaleDialog(
                isHindi = isHindi,
                onAllow = onAllowMicPermission,
                onCancel = onCancelCall,
                onDismiss = onDismissRationale
            )
        }
    }

    if (showMicSettingsDialog && !hasMicPermission) {
        Box(modifier = Modifier.testTag("call_mic_settings_dialog")) {
            CallPermissionSettingsDialog(
                isHindi = isHindi,
                onOpenSettings = onOpenMicSettings,
                onCancel = onCancelCall,
                onDismiss = onDismissSettings
            )
        }
    }

    if (showEndCallConfirmDialog) {
        Box(modifier = Modifier.testTag("call_end_confirm_dialog")) {
            EndCallConfirmDialog(
                isHindi = isHindi,
                onConfirmEnd = onConfirmEndCall,
                onDismiss = onDismissEndCall
            )
        }
    }
}

@Composable
internal fun LiveCallContent(
    sadhak: SadhakItem,
    isCallConnected: Boolean,
    callStatus: String,
    formattedDuration: String,
    initialQuestion: String,
    callError: String?,
    sessionController: SessionController,
    isMuted: Boolean,
    isSpeakerOn: Boolean,
    isHindi: Boolean,
    onAddBalance: () -> Unit,
    onToggleMute: () -> Unit,
    onEndCallClick: () -> Unit,
    onToggleSpeaker: () -> Unit
) {
    DevbhashaTheme(darkTheme = true) {
        val colorScheme = MaterialTheme.colorScheme
        val infiniteTransition = rememberInfiniteTransition(label = "call_ambient")
        val pulseAlpha by infiniteTransition.animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(900, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "callPulseAlpha"
        )
        val rippleProgress by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(2200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "callRipple"
        )

        Scaffold(
            modifier = Modifier.testTag("call_consultation_screen"),
            containerColor = colorScheme.surfaceContainerLowest
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                colorScheme.surfaceContainerLow,
                                colorScheme.background,
                                colorScheme.surfaceContainerLowest
                            )
                        )
                    )
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("call_ambient_canvas")
                ) {
                    val center = Offset(size.width / 2f, size.height * 0.45f)
                    val glowColor = if (isCallConnected) colorScheme.online else colorScheme.primary
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                glowColor.copy(alpha = 0.20f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = size.minDimension * 0.65f
                        ),
                        center = center,
                        radius = size.minDimension * 0.65f
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(horizontal = 24.dp, vertical = 20.dp)
                        .testTag("call_content_column"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(modifier = Modifier.testTag("call_status_header")) {
                        CallStatusHeader(
                            isCallConnected = isCallConnected,
                            callStatus = callStatus,
                            formattedDuration = formattedDuration,
                            initialQuestion = initialQuestion,
                            callError = callError,
                            pulseAlpha = pulseAlpha,
                            sessionController = sessionController,
                            isHindi = isHindi,
                            onAddBalance = onAddBalance
                        )
                    }

                    Box(modifier = Modifier.testTag("call_avatar_stage")) {
                        CallAvatarStage(
                            sadhak = sadhak,
                            isCallConnected = isCallConnected,
                            callStatus = callStatus,
                            rippleProgress = rippleProgress,
                            isHindi = isHindi
                        )
                    }

                    Box(modifier = Modifier.testTag("call_controls_tray")) {
                        CallControlsTray(
                            isMuted = isMuted,
                            isSpeakerOn = isSpeakerOn,
                            isHindi = isHindi,
                            onToggleMute = onToggleMute,
                            onEndCallClick = onEndCallClick,
                            onToggleSpeaker = onToggleSpeaker
                        )
                    }
                }
            }
        }
    }
}
