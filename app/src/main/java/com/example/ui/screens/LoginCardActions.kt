package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.airbnb.lottie.LottieComposition
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieDynamicProperties
import com.example.R
import com.example.ui.theme.LocalDarkTheme

internal enum class OtpButtonVisualState {
    IDLE,
    LOADING,
    SUCCESS
}

@Composable
internal fun LoginPrimaryOtpButton(
    isPhoneValid: Boolean,
    isOtpRequestSuccess: Boolean,
    isSubmitting: Boolean,
    isBusy: Boolean,
    isInspectionMode: Boolean,
    selectedLanguage: LoginLanguage,
    primarySaffron: Color,
    activeContentColor: Color = MaterialTheme.colorScheme.onPrimary,
    otpSuccessComposition: LottieComposition?,
    otpSuccessProgress: Float,
    otpSuccessDynamicProperties: LottieDynamicProperties,
    onClick: () -> Unit
) {
    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val ctaVisualState = when {
        isOtpRequestSuccess -> OtpButtonVisualState.SUCCESS
        isSubmitting -> OtpButtonVisualState.LOADING
        else -> OtpButtonVisualState.IDLE
    }
    val isActiveVisual = isPhoneValid || isOtpRequestSuccess || isSubmitting
    val disabledContainerColor = if (isDark) colorScheme.surfaceContainerHigh else colorScheme.surfaceContainer
    val animatedContainerColor by animateColorAsState(
        targetValue = if (isActiveVisual) primarySaffron else disabledContainerColor,
        animationSpec = tween(durationMillis = 220),
        label = "otp_cta_container_color"
    )
    val animatedContentColor by animateColorAsState(
        targetValue = if (isActiveVisual) activeContentColor else colorScheme.onSurfaceVariant,
        animationSpec = tween(durationMillis = 220),
        label = "otp_cta_content_color"
    )

    val ctaButtonColors = ButtonDefaults.buttonColors(
        containerColor = animatedContainerColor,
        contentColor = animatedContentColor,
        disabledContainerColor = animatedContainerColor,
        disabledContentColor = animatedContentColor
    )

    Button(
        onClick = onClick,
        enabled = isPhoneValid && !isBusy,
        shape = RoundedCornerShape(14.dp),
        colors = ctaButtonColors,
        border = if (isActiveVisual) null else BorderStroke(1.dp, colorScheme.outline),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = if (isActiveVisual && !isDark) 1.5.dp else 0.dp,
            disabledElevation = 0.dp
        ),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .testTag("get_otp_button")
    ) {
        AnimatedContent(
            targetState = ctaVisualState,
            transitionSpec = {
                (fadeIn(animationSpec = tween(180)) +
                    scaleIn(initialScale = 0.92f, animationSpec = tween(180)))
                    .togetherWith(fadeOut(animationSpec = tween(140)))
            },
            label = "get_otp_button_content"
        ) { visualState ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                when (visualState) {
                    OtpButtonVisualState.SUCCESS -> {
                        LottieAnimation(
                            composition = otpSuccessComposition,
                            progress = { if (isInspectionMode) 1f else otpSuccessProgress },
                            dynamicProperties = otpSuccessDynamicProperties,
                            modifier = Modifier
                                .size(26.dp)
                                .testTag("otp_success_lottie")
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = loginText(R.string.login_cta_otp_sent, selectedLanguage),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    OtpButtonVisualState.LOADING -> {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = animatedContentColor
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = loginText(R.string.login_cta_sending_otp, selectedLanguage),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    OtpButtonVisualState.IDLE -> {
                        Text(
                            text = loginText(R.string.login_cta_get_otp, selectedLanguage),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun LoginOrDivider(
    selectedLanguage: LoginLanguage,
    dividerColor: Color,
    mutedInk: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            thickness = 1.dp,
            color = dividerColor
        )
        Text(
            text = loginText(R.string.login_or_divider, selectedLanguage),
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
            color = mutedInk,
            modifier = Modifier.padding(horizontal = 14.dp)
        )
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            thickness = 1.dp,
            color = dividerColor
        )
    }
}

@Composable
internal fun LoginSocialAndGuestActions(
    isBusy: Boolean,
    selectedLanguage: LoginLanguage,
    cardBg: Color,
    outlineColor: Color,
    titleInk: Color,
    mutedInk: Color,
    onGoogleClick: () -> Unit,
    onGuestClick: () -> Unit,
    googleButtonBg: Color = cardBg
) {
    val isDark = LocalDarkTheme.current
    val googleLabel = loginText(R.string.login_btn_google_cd, selectedLanguage)
    val guestA11yLabel = loginText(R.string.login_btn_guest_cd, selectedLanguage)

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            onClick = onGoogleClick,
            enabled = !isBusy,
            shape = RoundedCornerShape(14.dp),
            color = if (isBusy) googleButtonBg.copy(alpha = 0.65f) else googleButtonBg,
            border = BorderStroke(
                width = 1.dp,
                color = if (isBusy) outlineColor.copy(alpha = 0.6f) else outlineColor
            ),
            shadowElevation = if (isDark || isBusy) 0.dp else 1.5.dp,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .semantics(mergeDescendants = true) {
                    contentDescription = googleLabel
                }
                .testTag("google_sign_in_button")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_google_logo),
                    contentDescription = null,
                    tint = Color.Unspecified,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = googleLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isBusy) titleInk.copy(alpha = 0.55f) else titleInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        TextButton(
            onClick = onGuestClick,
            enabled = !isBusy,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .heightIn(min = 48.dp)
                .semantics(mergeDescendants = true) {
                    contentDescription = guestA11yLabel
                }
                .testTag("guest_login_button")
        ) {
            Text(
                text = loginText(R.string.login_btn_guest_short, selectedLanguage),
                style = MaterialTheme.typography.labelLarge,
                color = mutedInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun LoginSecurityFooter(
    selectedLanguage: LoginLanguage,
    mutedInk: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Outlined.Lock,
            contentDescription = null,
            tint = mutedInk.copy(alpha = 0.85f),
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = loginText(R.string.login_security_note, selectedLanguage),
            style = MaterialTheme.typography.labelSmall,
            color = mutedInk.copy(alpha = 0.9f),
            textAlign = TextAlign.Center
        )
    }
}
