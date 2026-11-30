package com.example.ui.screens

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
    val isHindi = currentLanguage == "hi"
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }
    val isOtpComplete = otpCode.length == 6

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
                        SaffronSurface,
                        SurfaceWhite,
                        SurfaceWhite
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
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
                            .background(SurfaceWhite)
                            .border(1.dp, OutlineGray, RoundedCornerShape(14.dp))
                            .testTag("otp_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to mobile input",
                            tint = SlateDark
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
                    color = SlateDark,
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
                    color = SlateLight,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                Spacer(modifier = Modifier.height(28.dp))

                // Minimal OTP Verification Card
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = SurfaceWhite,
                    border = BorderStroke(1.dp, OutlineGray),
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
                                isError -> ErrorRed.copy(alpha = 0.08f)
                                isOtpSent && !isLoading -> VerifiedGreen.copy(alpha = 0.08f)
                                else -> SaffronContainer.copy(alpha = 0.65f)
                            }
                            val bannerBorder = when {
                                isError -> ErrorRed.copy(alpha = 0.3f)
                                isOtpSent && !isLoading -> VerifiedGreen.copy(alpha = 0.3f)
                                else -> SaffronPrimary.copy(alpha = 0.35f)
                            }
                            val bannerTextColor = when {
                                isError -> ErrorRed
                                isOtpSent && !isLoading -> VerifiedGreen
                                else -> SaffronDark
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
                                            color = SaffronPrimary,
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
                            color = SurfaceAlt,
                            border = BorderStroke(1.dp, OutlineGray),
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
                                        color = SlateLight
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "+91 $phoneNumber",
                                        fontFamily = ManropeHindFontFamily,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SlateDark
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
                                    modifier = Modifier.testTag("edit_phone_number_button")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "Edit phone number",
                                            tint = SaffronDeep,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = if (isHindi) "बदलें" else "Change",
                                            fontFamily = ManropeHindFontFamily,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = SaffronDeep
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
                                color = SlateDark
                            )
                            Text(
                                text = if (isOtpComplete) {
                                    if (isHindi) "✓ पूर्ण" else "✓ Complete"
                                } else {
                                    "${otpCode.length}/6"
                                },
                                fontFamily = ManropeHindFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isOtpComplete) VerifiedGreen else SlateLight
                            )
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
                                            errorMessage != null -> ErrorRed
                                            isOtpComplete -> VerifiedGreen
                                            isFocused -> SaffronPrimary
                                            isFilled -> SaffronDeep
                                            else -> OutlineGray
                                        },
                                        animationSpec = tween(durationMillis = 180),
                                        label = "otp_cell_border_$i"
                                    )

                                    val cellBgColor by animateColorAsState(
                                        targetValue = when {
                                            errorMessage != null -> ErrorRed.copy(alpha = 0.04f)
                                            isFocused -> SaffronSurface
                                            isFilled -> SurfaceWhite
                                            else -> SurfaceAlt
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
                                                color = SlateDark
                                            )
                                        }
                                    }
                                }
                            }

                            BasicTextField(
                                value = otpCode,
                                onValueChange = {
                                    if (!isLoading && it.length <= 6 && it.all { c -> c.isDigit() }) {
                                        onOtpChange(it)
                                        if (it.length == 6) {
                                            focusManager.clearFocus()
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
                                    .testTag("otp_input_field")
                            )
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        // Resend Timer / Action
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 40.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isTimerRunning && otpTimer > 0) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = SurfaceAlt,
                                    border = BorderStroke(1.dp, OutlineGray)
                                ) {
                                    Text(
                                        text = if (isHindi) "पुनः OTP भेजें: ${otpTimer}s" else "Resend code in ${otpTimer}s",
                                        fontFamily = ManropeHindFontFamily,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = SlateLight,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                    )
                                }
                            } else {
                                Text(
                                    text = if (isHindi) "ओटीपी नहीं मिला? " else "Didn't receive the code? ",
                                    fontFamily = ManropeHindFontFamily,
                                    fontSize = 13.5.sp,
                                    color = SlateLight
                                )
                                Text(
                                    text = if (isHindi) "पुनः भेजें" else "Resend OTP",
                                    fontFamily = ManropeHindFontFamily,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SaffronDeep,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(enabled = !isLoading) {
                                            HapticFeedbackHelper.playClick(haptic)
                                            onResendOtpClick()
                                        }
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                        .testTag("resend_otp_button")
                                )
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
                                containerColor = SaffronPrimary,
                                contentColor = Color.White,
                                disabledContainerColor = SaffronPrimary.copy(alpha = 0.35f),
                                disabledContentColor = Color.White.copy(alpha = 0.8f)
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
                                        color = Color.White,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = if (isHindi) "सत्यापित किया जा रहा है..." else "Verifying...",
                                        fontFamily = ManropeHindFontFamily,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White
                                    )
                                }
                            } else {
                                Text(
                                    text = if (isHindi) "सत्यापित करें और आगे बढ़ें" else "Verify & Continue",
                                    fontFamily = ManropeHindFontFamily,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
