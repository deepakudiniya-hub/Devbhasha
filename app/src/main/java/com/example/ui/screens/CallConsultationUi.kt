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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.SessionController
import com.example.ui.models.SadhakItem
import com.example.ui.theme.BackgroundDark
import com.example.ui.theme.DevbhashaTheme
import com.example.ui.theme.OfferAntiqueGold
import com.example.ui.theme.OfferCharcoalStart
import com.example.ui.theme.OfferTerracottaEnd
import com.example.ui.theme.online
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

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
                animation = tween(2400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "callRipple"
        )

        Scaffold(
            modifier = Modifier.testTag("call_consultation_screen"),
            containerColor = BackgroundDark
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                OfferCharcoalStart,
                                OfferTerracottaEnd,
                                BackgroundDark
                            )
                        )
                    )
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("call_ambient_canvas")
                ) {
                    val center = Offset(size.width / 2f, size.height * 0.44f)
                    val glowColor = if (isCallConnected) colorScheme.online else OfferAntiqueGold
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                glowColor.copy(alpha = 0.16f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = size.minDimension * 0.68f
                        ),
                        center = center,
                        radius = size.minDimension * 0.68f
                    )

                    // Subtle antique-gold concentric mandala watermark
                    val outerRadius = size.minDimension * 0.46f
                    val innerRadius = size.minDimension * 0.34f
                    val strokeColor = OfferAntiqueGold.copy(alpha = 0.08f)
                    drawCircle(
                        color = strokeColor,
                        radius = outerRadius,
                        center = center,
                        style = Stroke(width = 1.dp.toPx())
                    )
                    drawCircle(
                        color = strokeColor,
                        radius = innerRadius,
                        center = center,
                        style = Stroke(width = 0.8.dp.toPx())
                    )
                    val rayCount = 12
                    val tickInner = innerRadius + 6.dp.toPx()
                    val tickOuter = outerRadius - 6.dp.toPx()
                    for (i in 0 until rayCount) {
                        val angle = (i * 360.0 / rayCount) * (PI / 180.0)
                        val start = Offset(
                            x = center.x + (cos(angle) * tickInner).toFloat(),
                            y = center.y + (sin(angle) * tickInner).toFloat()
                        )
                        val end = Offset(
                            x = center.x + (cos(angle) * tickOuter).toFloat(),
                            y = center.y + (sin(angle) * tickOuter).toFloat()
                        )
                        drawLine(
                            color = OfferAntiqueGold.copy(alpha = 0.06f),
                            start = start,
                            end = end,
                            strokeWidth = 1.dp.toPx()
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(horizontal = 16.dp, vertical = 14.dp)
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
