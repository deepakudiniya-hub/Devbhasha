package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.DevLogoIcon
import com.example.ui.theme.*
import com.example.utils.HapticFeedbackHelper

@Composable
fun OtpVerificationScreen(
    phoneNumber: String,
    otpCode: String,
    onOtpChange: (String) -> Unit,
    otpTimer: Int = 30,
    isTimerRunning: Boolean = false,
    onVerifyOtpClick: () -> Unit,
    onResendOtpClick: () -> Unit,
    onBackClick: () -> Unit,
    onEditNumberClick: () -> Unit,
    isLoading: Boolean = false,
    isOtpSent: Boolean = true,
    errorMessage: String? = null,
    statusMessage: String? = null,
    currentLanguage: String = "hi",
    modifier: Modifier = Modifier
) {
    com.example.security.SecureScreenEffect(enabled = true)
    BackHandler { onBackClick() }
    val isHindi = currentLanguage == "hi"
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }
    val isOtpComplete = otpCode.length == 6 && otpCode.all { it.isDigit() }
    val formattedPhone = remember(phoneNumber) {
        val trimmed = phoneNumber.trim()
        if (trimmed.startsWith("+")) trimmed else "+91 $trimmed"
    }
    val colorScheme = MaterialTheme.colorScheme

    LaunchedEffect(Unit) {
        try {
            focusRequester.requestFocus()
        } catch (e: Exception) {
            // Focus fallback
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        colorScheme.surfaceContainerLow,
                        colorScheme.background,
                        colorScheme.background
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Minimal Top Bar: Back Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Start
                ) {
                    IconButton(
                        onClick = {
                            HapticFeedbackHelper.playClick(haptic)
                            onBackClick()
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(colorScheme.surface)
                            .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                            .testTag("otp_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = if (isHindi) "मोबाइल नंबर पर वापस जाएं" else "Back to mobile input",
                            tint = colorScheme.onSurface
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Brand Logo
                DevLogoIcon(
                    size = 64.dp,
                    elevation = 2.dp,
                    showGlow = false
                )

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = if (isHindi) "ओटीपी सत्यापित करें" else "Verify Your Number",
                    fontFamily = ManropeHindFontFamily,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                    lineHeight = 32.sp
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = if (isHindi)
                        "हमने आपके मोबाइल नंबर पर 6-अंकों का सत्यापन कोड भेजा है"
                    else
                        "Enter the 6-digit verification code sent to your mobile number",
                    fontFamily = ManropeHindFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Normal,
                    color = colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                Spacer(modifier = Modifier.height(28.dp))

                // Minimal OTP Verification Card
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = colorScheme.surface,
                    border = BorderStroke(1.dp, colorScheme.outlineVariant),
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Sign-In / Verification State Feedback Banner
                        AnimatedVisibility(
                            visible = errorMessage != null || isLoading || statusMessage != null,
                            enter = fadeIn(tween(180)) + expandVertically(tween(180)),
                            exit = fadeOut(tween(150)) + shrinkVertically(tween(150))
                        ) {
                            val isError = errorMessage != null
                            val bannerBg = when {
                                isError -> colorScheme.errorContainer
                                isOtpSent && !isLoading -> VerifiedGreen.copy(alpha = 0.12f)
                                else -> colorScheme.primaryContainer
                            }
                            val bannerBorder = when {
                                isError -> colorScheme.error.copy(alpha = 0.4f)
                                isOtpSent && !isLoading -> VerifiedGreen.copy(alpha = 0.35f)
                                else -> colorScheme.primary.copy(alpha = 0.35f)
                            }
                            val bannerTextColor = when {
                                isError -> colorScheme.onErrorContainer
                                isOtpSent && !isLoading -> VerifiedGreen
                                else -> colorScheme.onPrimaryContainer
                            }
                            val displayMessage = errorMessage
                                ?: statusMessage
                                ?: if (isHindi) "ओटीपी सत्यापित किया जा रहा है..." else "Verifying code..."

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = bannerBg,
                                border = BorderStroke(1.dp, bannerBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 16.dp)
                                    .testTag("otp_state_feedback_banner")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (isLoading && !isError) {
                                        CircularProgressIndicator(
                                            color = colorScheme.primary,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = if (isError) Icons.Default.Info else Icons.Default.Check,
                                            contentDescription = null,
                                            tint = bannerTextColor,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Text(
                                        text = displayMessage,
                                        fontFamily = ManropeHindFontFamily,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = bannerTextColor,
                                        lineHeight = 18.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        // Phone Number Summary Pill + Edit Action
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isHindi) "मोबाइल नंबर" else "Mobile number",
                                        fontFamily = ManropeHindFontFamily,
                                        fontSize = 12.sp,
                                        color = colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = formattedPhone,
                                        fontFamily = ManropeHindFontFamily,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colorScheme.onSurface
                                    )
                                }
                                TextButton(
                                    onClick = {
                                        HapticFeedbackHelper.playClick(haptic)
                                        onEditNumberClick()
                                    },
                                    enabled = !isLoading,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("edit_phone_number_button")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = if (isHindi) "मोबाइल नंबर बदलें" else "Edit phone number",
                                            tint = colorScheme.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = if (isHindi) "बदलें" else "Change",
                                            fontFamily = ManropeHindFontFamily,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(24.dp))

                        // Label + Digit Progress
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isHindi) "6-अंकों का कोड" else "6-Digit Code",
                                fontFamily = ManropeHindFontFamily,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colorScheme.onSurface
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (isOtpComplete) {
                                    Icon(
                                        imageVector = Icons.Outlined.CheckCircle,
                                        contentDescription = null,
                                        tint = VerifiedGreen,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Text(
                                    text = if (isOtpComplete) {
                                        if (isHindi) "पूर्ण" else "Complete"
                                    } else {
                                        "${otpCode.length}/6"
                                    },
                                    fontFamily = ManropeHindFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isOtpComplete) VerifiedGreen else colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // 6-Digit OTP Cells with Animated State Colors
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                for (i in 0 until 6) {
                                    val charAtPos = otpCode.getOrNull(i)?.toString() ?: ""
                                    val isFocused = otpCode.length == i || (otpCode.length == 6 && i == 5)
                                    val isFilled = charAtPos.isNotEmpty()

                                    val cellBorderColor by animateColorAsState(
                                        targetValue = when {
                                            errorMessage != null -> colorScheme.error
                                            isOtpComplete -> VerifiedGreen
                                            isFocused -> colorScheme.primary
                                            isFilled -> colorScheme.primary
                                            else -> colorScheme.outlineVariant
                                        },
                                        animationSpec = tween(durationMillis = 180),
                                        label = "otp_cell_border_$i"
                                    )

                                    val cellBgColor by animateColorAsState(
                                        targetValue = when {
                                            errorMessage != null -> colorScheme.errorContainer.copy(alpha = 0.25f)
                                            isFocused -> colorScheme.primaryContainer.copy(alpha = 0.35f)
                                            isFilled -> colorScheme.surface
                                            else -> colorScheme.surfaceContainerLow
                                        },
                                        animationSpec = tween(durationMillis = 180),
                                        label = "otp_cell_bg_$i"
                                    )

                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = cellBgColor,
                                        border = BorderStroke(
                                            width = if (isFocused || isOtpComplete || errorMessage != null) 1.5.dp else 1.dp,
                                            color = cellBorderColor
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(54.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = charAtPos,
                                                fontFamily = ManropeHindFontFamily,
                                                fontSize = 20.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }

                            BasicTextField(
                                value = otpCode,
                                onValueChange = { raw ->
                                    if (!isLoading) {
                                        val digits = raw.filter { c -> c.isDigit() }.take(6)
                                        if (digits != otpCode) {
                                            onOtpChange(digits)
                                            if (digits.length == 6) {
                                                focusManager.clearFocus()
                                            }
                                        }
                                    }
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.NumberPassword,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        if (!isLoading && isOtpComplete) {
                                            focusManager.clearFocus()
                                            onVerifyOtpClick()
                                        }
                                    }
                                ),
                                textStyle = TextStyle(color = Color.Transparent),
                                modifier = Modifier
                                    .matchParentSize()
                                    .focusRequester(focusRequester)
                                    .semantics {
                                        contentDescription = if (isHindi) {
                                            "6-अंकों का ओटीपी कोड दर्ज करें"
                                        } else {
                                            "Enter 6-digit OTP code"
                                        }
                                    }
                                    .testTag("otp_input_field")
                            )
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        // Resend Timer / Action
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isTimerRunning && otpTimer > 0) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, colorScheme.outlineVariant)
                                ) {
                                    Text(
                                        text = if (isHindi) "पुनः OTP भेजें: ${otpTimer}s" else "Resend code in ${otpTimer}s",
                                        fontFamily = ManropeHindFontFamily,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                    )
                                }
                            } else {
                                Text(
                                    text = if (isHindi) "ओटीपी नहीं मिला? " else "Didn't receive the code? ",
                                    fontFamily = ManropeHindFontFamily,
                                    fontSize = 13.5.sp,
                                    color = colorScheme.onSurfaceVariant
                                )
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(enabled = !isLoading) {
                                            HapticFeedbackHelper.playClick(haptic)
                                            onResendOtpClick()
                                        }
                                        .padding(horizontal = 10.dp)
                                        .testTag("resend_otp_button")
                                ) {
                                    Text(
                                        text = if (isHindi) "पुनः भेजें" else "Resend OTP",
                                        fontFamily = ManropeHindFontFamily,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colorScheme.primary
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        // Primary Brand CTA Button: "Verify & Continue"
                        Button(
                            onClick = {
                                HapticFeedbackHelper.playClick(haptic)
                                focusManager.clearFocus()
                                onVerifyOtpClick()
                            },
                            enabled = !isLoading && isOtpComplete,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colorScheme.primary,
                                contentColor = colorScheme.onPrimary,
                                disabledContainerColor = colorScheme.primary.copy(alpha = 0.35f),
                                disabledContentColor = colorScheme.onPrimary.copy(alpha = 0.8f)
                            ),
                            elevation = ButtonDefaults.buttonElevation(
                                defaultElevation = 0.dp,
                                pressedElevation = 2.dp
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("verify_otp_button")
                        ) {
                            if (isLoading) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CircularProgressIndicator(
                                        color = colorScheme.onPrimary,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = if (isHindi) "सत्यापित किया जा रहा है..." else "Verifying...",
                                        fontFamily = ManropeHindFontFamily,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colorScheme.onPrimary
                                    )
                                }
                            } else {
                                Text(
                                    text = if (isHindi) "सत्यापित करें और आगे बढ़ें" else "Verify & Continue",
                                    fontFamily = ManropeHindFontFamily,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.onPrimary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
