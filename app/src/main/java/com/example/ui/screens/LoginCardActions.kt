package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.airbnb.lottie.LottieComposition
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieDynamicProperties
import com.example.R

internal enum class OtpButtonVisualState {
    IDLE,
    LOADING,
    SUCCESS
}

@Composable
internal fun LoginPrimaryOtpButton(
    isOtpRequestSuccess: Boolean,
    isSubmitting: Boolean,
    isBusy: Boolean,
    isInspectionMode: Boolean,
    selectedLanguage: LoginLanguage,
    primarySaffron: Color,
    otpSuccessComposition: LottieComposition?,
    otpSuccessProgress: Float,
    otpSuccessDynamicProperties: LottieDynamicProperties,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val ctaVisualState = when {
        isOtpRequestSuccess -> OtpButtonVisualState.SUCCESS
        isSubmitting -> OtpButtonVisualState.LOADING
        else -> OtpButtonVisualState.IDLE
    }
    val ctaButtonColors = ButtonDefaults.buttonColors(
        containerColor = primarySaffron,
        contentColor = colorScheme.onPrimary,
        disabledContainerColor = if (isOtpRequestSuccess) {
            primarySaffron
        } else {
            primarySaffron.copy(alpha = 0.65f)
        },
        disabledContentColor = colorScheme.onPrimary
    )

    Button(
        onClick = onClick,
        enabled = !isBusy,
        shape = CircleShape,
        colors = ctaButtonColors,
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
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    OtpButtonVisualState.LOADING -> {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = loginText(R.string.login_cta_sending_otp, selectedLanguage),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    OtpButtonVisualState.IDLE -> {
                        Text(
                            text = loginText(R.string.login_cta_get_otp, selectedLanguage),
                            style = MaterialTheme.typography.labelLarge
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
    inputBorder: Color,
    mutedInk: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            thickness = 1.dp,
            color = inputBorder
        )
        Text(
            text = loginText(R.string.login_or_divider, selectedLanguage),
            style = MaterialTheme.typography.labelSmall,
            color = mutedInk,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            thickness = 1.dp,
            color = inputBorder
        )
    }
}

@Composable
internal fun LoginSocialAndGuestActions(
    isBusy: Boolean,
    selectedLanguage: LoginLanguage,
    inputBg: Color,
    inputBorder: Color,
    titleInk: Color,
    mutedInk: Color,
    onGoogleClick: () -> Unit,
    onGuestClick: () -> Unit
) {
    val googleA11yLabel = loginText(R.string.login_btn_google_cd, selectedLanguage)
    val guestA11yLabel = loginText(R.string.login_btn_guest_cd, selectedLanguage)

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        OutlinedButton(
            onClick = onGoogleClick,
            enabled = !isBusy,
            shape = CircleShape,
            border = BorderStroke(1.dp, inputBorder),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = inputBg,
                contentColor = titleInk
            ),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .semantics(mergeDescendants = true) {
                    contentDescription = googleA11yLabel
                }
                .testTag("google_sign_in_button")
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_google_logo),
                contentDescription = null,
                tint = Color.Unspecified,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = loginText(R.string.login_btn_google_short, selectedLanguage),
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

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
    mutedInk: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Outlined.Lock,
            contentDescription = null,
            tint = mutedInk,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = loginText(R.string.login_security_note, selectedLanguage),
            style = MaterialTheme.typography.labelSmall,
            color = mutedInk,
            textAlign = TextAlign.Center
        )
    }
}
