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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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
import com.example.R
import com.example.ui.components.DevLogoIcon
import com.example.ui.theme.LocalDarkTheme
import com.example.ui.theme.online
import com.example.utils.HapticFeedbackHelper
import com.example.utils.localizedString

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
    val normalizedLang = com.example.utils.AppLocaleManager.normalize(currentLanguage)
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }
    val isOtpComplete = otpCode.length == 6 && otpCode.all { it.isDigit() }
    val formattedPhone = remember(phoneNumber) {
        val trimmed = phoneNumber.trim()
        if (trimmed.startsWith("+")) trimmed else "+91 $trimmed"
    }
    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val canvasBg = colorScheme.background
    val cardBg = colorScheme.surfaceContainerLowest
    val cardBorder = colorScheme.outline
    val insetBg = colorScheme.surfaceContainerLow
    val inputBg = colorScheme.surfaceContainerLowest
    val inputBorder = colorScheme.outline
    val titleInk = colorScheme.onSurface
    val mutedInk = colorScheme.onSurfaceVariant
    val primarySaffron = colorScheme.primary
    val verifiedColor = colorScheme.online
    val verifiedBg = colorScheme.online.copy(alpha = if (isDark) 0.22f else 0.12f)

    LaunchedEffect(Unit) {
        try {
            focusRequester.requestFocus()
        } catch (_: Exception) {
            // Focus fallback
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(canvasBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 480.dp),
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
                            .clip(MaterialTheme.shapes.medium)
                            .background(inputBg)
                            .border(1.dp, inputBorder, MaterialTheme.shapes.medium)
                            .testTag("otp_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = context.localizedString(R.string.otp_back_cd, normalizedLang),
                            tint = titleInk
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Brand Logo
                DevLogoIcon(
                    size = 64.dp,
                    elevation = if (isDark) 0.dp else 2.dp,
                    showGlow = false
                )

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = context.localizedString(R.string.otp_title, normalizedLang),
                    style = MaterialTheme.typography.headlineLarge,
                    color = titleInk,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = context.localizedString(R.string.otp_subtitle, normalizedLang),
                    style = MaterialTheme.typography.bodyMedium,
                    color = mutedInk,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                Spacer(modifier = Modifier.height(22.dp))

                // Minimal OTP Verification Card
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, cardBorder),
                    shadowElevation = if (isDark) 0.dp else 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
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
                                isError -> colorScheme.errorContainer.copy(alpha = if (isDark) 0.45f else 1f)
                                isOtpSent && !isLoading -> verifiedBg
                                else -> colorScheme.primaryContainer.copy(alpha = if (isDark) 0.35f else 1f)
                            }
                            val bannerBorder = when {
                                isError -> colorScheme.error.copy(alpha = 0.45f)
                                isOtpSent && !isLoading -> verifiedColor.copy(alpha = 0.35f)
                                else -> primarySaffron.copy(alpha = 0.35f)
                            }
                            val bannerTextColor = when {
                                isError -> colorScheme.onErrorContainer
                                isOtpSent && !isLoading -> verifiedColor
                                else -> colorScheme.onPrimaryContainer
                            }
                            val displayMessage = errorMessage
                                ?: statusMessage
                                ?: context.localizedString(R.string.otp_verifying_banner, normalizedLang)

                            Surface(
                                shape = MaterialTheme.shapes.medium,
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
                                            color = primarySaffron,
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
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.Medium
                                        ),
                                        color = bannerTextColor,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        // Phone Number Summary Pill + Edit Action
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = insetBg,
                            border = BorderStroke(1.dp, cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = context.localizedString(R.string.otp_mobile_label, normalizedLang),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Medium
                                        ),
                                        color = mutedInk
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = formattedPhone,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = titleInk
                                    )
                                }
                                TextButton(
                                    onClick = {
                                        HapticFeedbackHelper.playClick(haptic)
                                        onEditNumberClick()
                                    },
                                    enabled = !isLoading,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    shape = MaterialTheme.shapes.medium,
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
                                            contentDescription = context.localizedString(R.string.otp_edit_cd, normalizedLang),
                                            tint = primarySaffron,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = context.localizedString(R.string.otp_change_cta, normalizedLang),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = primarySaffron
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(22.dp))

                        // Label + Digit Progress
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = context.localizedString(R.string.otp_code_label, normalizedLang),
                                style = MaterialTheme.typography.titleSmall,
                                color = titleInk
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (isOtpComplete) {
                                    Icon(
                                        imageVector = Icons.Outlined.CheckCircle,
                                        contentDescription = null,
                                        tint = verifiedColor,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Text(
                                    text = if (isOtpComplete) {
                                        context.localizedString(R.string.otp_complete, normalizedLang)
                                    } else {
                                        "${otpCode.length}/6"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isOtpComplete) verifiedColor else mutedInk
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
                                            isOtpComplete -> verifiedColor
                                            isFocused -> primarySaffron
                                            isFilled -> primarySaffron
                                            else -> inputBorder
                                        },
                                        animationSpec = tween(durationMillis = 180),
                                        label = "otp_cell_border_$i"
                                    )

                                    val cellBgColor by animateColorAsState(
                                        targetValue = when {
                                            errorMessage != null -> colorScheme.errorContainer.copy(alpha = 0.25f)
                                            isFocused -> colorScheme.primaryContainer.copy(alpha = if (isDark) 0.35f else 0.55f)
                                            isFilled -> inputBg
                                            else -> insetBg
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
                                                style = MaterialTheme.typography.headlineMedium,
                                                color = titleInk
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
                                        contentDescription = context.localizedString(R.string.otp_input_cd, normalizedLang)
                                    }
                                    .testTag("otp_input_field")
                            )
                        }

                        Spacer(modifier = Modifier.height(18.dp))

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
                                    shape = MaterialTheme.shapes.small,
                                    color = insetBg,
                                    border = BorderStroke(1.dp, cardBorder)
                                ) {
                                    Text(
                                        text = context.localizedString(R.string.otp_resend_timer, normalizedLang, otpTimer),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Medium
                                        ),
                                        color = mutedInk,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                    )
                                }
                            } else {
                                Text(
                                    text = context.localizedString(R.string.otp_didnt_receive, normalizedLang),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = mutedInk
                                )
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(MaterialTheme.shapes.medium)
                                        .clickable(enabled = !isLoading) {
                                            HapticFeedbackHelper.playClick(haptic)
                                            onResendOtpClick()
                                        }
                                        .padding(horizontal = 10.dp)
                                        .testTag("resend_otp_button")
                                ) {
                                    Text(
                                        text = context.localizedString(R.string.otp_resend_cta, normalizedLang),
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = primarySaffron
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        // Primary Brand CTA Button: "Verify & Continue"
                        Button(
                            onClick = {
                                HapticFeedbackHelper.playClick(haptic)
                                focusManager.clearFocus()
                                onVerifyOtpClick()
                            },
                            enabled = !isLoading && isOtpComplete,
                            shape = RoundedCornerShape(15.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = primarySaffron,
                                contentColor = colorScheme.onPrimary,
                                disabledContainerColor = primarySaffron.copy(alpha = 0.45f),
                                disabledContentColor = colorScheme.onPrimary.copy(alpha = 0.85f)
                            ),
                            elevation = ButtonDefaults.buttonElevation(
                                defaultElevation = 0.dp,
                                pressedElevation = 2.dp
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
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
                                        text = context.localizedString(R.string.otp_verifying_cta, normalizedLang),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colorScheme.onPrimary
                                    )
                                }
                            } else {
                                Text(
                                    text = context.localizedString(R.string.otp_verify_continue, normalizedLang),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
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
