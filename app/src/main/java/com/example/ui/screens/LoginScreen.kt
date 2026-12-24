package com.example.ui.screens

import android.content.Context
import android.view.inputmethod.InputMethodManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.airbnb.lottie.LottieProperty
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.airbnb.lottie.compose.rememberLottieDynamicProperties
import com.airbnb.lottie.compose.rememberLottieDynamicProperty
import com.example.R
import com.example.ui.theme.LocalDarkTheme
import com.example.utils.LocalFeedbackHandler
import kotlinx.coroutines.delay

/**
 * Stateless Material 3 "hero + sheet" login screen for Devbhasha.
 */
@Composable
fun LoginScreen(
    state: LoginUiState,
    onEvent: (LoginEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val view = LocalView.current
    val feedbackHandler = LocalFeedbackHandler.current
    val isInspectionMode = LocalInspectionMode.current
    val phoneFocusRequester = remember { FocusRequester() }
    var hasAutoFocused by rememberSaveable { mutableStateOf(false) }
    var rootLayoutCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var phoneFieldBoundsInRoot by remember { mutableStateOf(Rect.Zero) }

    fun hideKeyboardAndClearFocus() {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        val imm = view.context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        view.windowToken?.let { imm?.hideSoftInputFromWindow(it, 0) }
    }

    val isBusy = state.isSubmitting || state.isOtpRequestSuccess

    LaunchedEffect(Unit) {
        if (!hasAutoFocused && !isInspectionMode && !isBusy) {
            hasAutoFocused = true
            delay(150L)
            try {
                phoneFocusRequester.requestFocus()
                keyboardController?.show()
            } catch (_: IllegalStateException) {
                // Node not yet attached; skip safely
            }
        }
    }

    // Preload subtle Lottie success animation so it plays immediately upon OTP request success
    val otpSuccessComposition by rememberLottieComposition(
        LottieCompositionSpec.RawRes(R.raw.lottie_otp_success)
    )
    val otpSuccessProgress by animateLottieCompositionAsState(
        composition = otpSuccessComposition,
        isPlaying = state.isOtpRequestSuccess && !isInspectionMode,
        iterations = 1,
        restartOnPlay = true
    )
    val onPrimaryArgb = MaterialTheme.colorScheme.onPrimary.toArgb()
    val otpSuccessDynamicProperties = rememberLottieDynamicProperties(
        rememberLottieDynamicProperty(
            property = LottieProperty.STROKE_COLOR,
            value = onPrimaryArgb,
            "**"
        )
    )

    var lastOtpSuccessState by remember { mutableStateOf(state.isOtpRequestSuccess) }
    LaunchedEffect(state.isOtpRequestSuccess) {
        if (state.isOtpRequestSuccess && !lastOtpSuccessState) {
            feedbackHandler.performSuccess()
        }
        lastOtpSuccessState = state.isOtpRequestSuccess
    }

    val resolvedSnackbarText = state.snackbarMessage
        ?: state.snackbarMessageRes?.let { loginText(it, state.selectedLanguage) }

    LaunchedEffect(resolvedSnackbarText) {
        if (!resolvedSnackbarText.isNullOrBlank()) {
            snackbarHostState.showSnackbar(
                message = resolvedSnackbarText,
                duration = SnackbarDuration.Short
            )
            onEvent(LoginEvent.SnackbarDismissed)
        }
    }

    val resolvedPhoneError = state.phoneErrorMessage
        ?: state.phoneErrorRes?.let { loginText(it, state.selectedLanguage) }
    val resolvedConsentError = state.consentErrorRes?.let { loginText(it, state.selectedLanguage) }
    val hasPhoneError = !resolvedPhoneError.isNullOrBlank()

    // Trigger tactile error feedback whenever a validation or auth error occurs
    val currentErrorKey = remember(resolvedPhoneError, resolvedConsentError, state.errorFeedbackCounter) {
        Triple(resolvedPhoneError, resolvedConsentError, state.errorFeedbackCounter)
    }
    var lastErrorKey by remember { mutableStateOf(currentErrorKey) }
    LaunchedEffect(currentErrorKey) {
        if (currentErrorKey != lastErrorKey) {
            lastErrorKey = currentErrorKey
            val hasActiveError = state.errorFeedbackCounter > 0 ||
                !resolvedPhoneError.isNullOrBlank() ||
                !resolvedConsentError.isNullOrBlank()
            if (hasActiveError) {
                feedbackHandler.performError()
            }
        }
    }

    // Subtle horizontal shake on mobile number input when phone validation fails
    var phoneShakeTarget by remember { mutableStateOf(0.dp) }
    val phoneShakeOffset by animateDpAsState(
        targetValue = phoneShakeTarget,
        animationSpec = tween(durationMillis = 55),
        label = "phone_error_shake_offset"
    )
    val phoneErrorTriggerKey = remember(resolvedPhoneError, state.errorFeedbackCounter) {
        resolvedPhoneError to state.errorFeedbackCounter
    }
    var lastPhoneErrorKey by remember { mutableStateOf(phoneErrorTriggerKey) }
    LaunchedEffect(phoneErrorTriggerKey) {
        if (phoneErrorTriggerKey != lastPhoneErrorKey) {
            lastPhoneErrorKey = phoneErrorTriggerKey
            if (!resolvedPhoneError.isNullOrBlank()) {
                try {
                    val shakeKeyframes = listOf((-8).dp, 8.dp, (-6).dp, 6.dp, (-3).dp, 0.dp)
                    for (offsetStep in shakeKeyframes) {
                        phoneShakeTarget = offsetStep
                        delay(55L)
                    }
                } finally {
                    phoneShakeTarget = 0.dp
                }
            }
        }
    }

    val density = LocalDensity.current
    val isKeyboardVisible = WindowInsets.ime.getBottom(density) > 0
    val cardSectionSpacing = if (isKeyboardVisible) 12.dp else 18.dp
    val cardTopPadding = if (isKeyboardVisible) 16.dp else 22.dp
    val cardBottomPadding = if (isKeyboardVisible) 12.dp else 18.dp

    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val canvasBg = colorScheme.background
    val cardBg = colorScheme.surfaceContainerLowest
    val cardBorder = colorScheme.outlineVariant
    val inputBorder = colorScheme.outline
    val inputBg = colorScheme.surfaceContainerLowest
    val titleInk = colorScheme.onSurface
    val mutedInk = colorScheme.onSurfaceVariant
    val primarySaffron = colorScheme.primary

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .onPlaced { rootLayoutCoordinates = it }
            .pointerInput(Unit) {
                val touchSlop = viewConfiguration.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(
                        requireUnconsumed = false,
                        pass = PointerEventPass.Initial
                    )
                    val downPosition = down.position
                    var movedBeyondSlop = false
                    var upPosition = downPosition

                    while (true) {
                        val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        upPosition = change.position
                        if ((change.position - downPosition).getDistance() > touchSlop) {
                            movedBeyondSlop = true
                        }
                        if (!change.pressed) {
                            if (!movedBeyondSlop) {
                                val tapInRoot = rootLayoutCoordinates?.localToRoot(upPosition)
                                    ?: upPosition
                                if (!phoneFieldBoundsInRoot.contains(tapInRoot)) {
                                    hideKeyboardAndClearFocus()
                                }
                            }
                            break
                        }
                    }
                }
            },
        containerColor = canvasBg,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 480.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                LoginHeroSection(
                    selectedLanguage = state.selectedLanguage,
                    isSubmitting = isBusy,
                    isKeyboardVisible = isKeyboardVisible,
                    titleInk = titleInk,
                    mutedInk = mutedInk,
                    onLanguageSelected = { language ->
                        feedbackHandler.performTap()
                        onEvent(LoginEvent.LanguageSelected(language))
                    }
                )

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, cardBorder),
                    shadowElevation = if (isDark) 0.dp else 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .animateContentSize(
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = 20.dp,
                                end = 20.dp,
                                top = cardTopPadding,
                                bottom = cardBottomPadding
                            )
                    ) {
                        // a. Mobile Number label
                        Text(
                            text = loginText(R.string.login_mobile_label, state.selectedLanguage),
                            style = MaterialTheme.typography.labelLarge,
                            color = titleInk
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // b. Fixed India (+91) country code + Phone number input
                        PhoneInputRow(
                            selectedCountry = IndiaCountry,
                            language = state.selectedLanguage,
                            phoneDigits = state.phoneDigits,
                            isError = hasPhoneError,
                            enabled = !isBusy,
                            inputBg = inputBg,
                            inputBorder = inputBorder,
                            titleInk = titleInk,
                            mutedInk = mutedInk,
                            focusRequester = phoneFocusRequester,
                            onPhoneChanged = { onEvent(LoginEvent.PhoneChanged(it)) },
                            onImeDone = {
                                hideKeyboardAndClearFocus()
                                feedbackHandler.performTap()
                                onEvent(LoginEvent.GetOtpClicked)
                            },
                            onPhoneFieldBoundsChanged = { phoneFieldBoundsInRoot = it },
                            modifier = Modifier.offset(x = phoneShakeOffset)
                        )

                        // Inline phone error slot
                        AnimatedVisibility(
                            visible = hasPhoneError,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            InlineErrorRow(
                                message = resolvedPhoneError.orEmpty(),
                                language = state.selectedLanguage,
                                modifier = Modifier
                                    .padding(top = 6.dp)
                                    .testTag("phone_error_message")
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // c. Consent row (independent links; tapping links does not toggle checkbox)
                        ConsentRow(
                            checked = state.isTermsAccepted,
                            enabled = !isBusy,
                            language = state.selectedLanguage,
                            mutedInk = mutedInk,
                            onCheckedChange = { onEvent(LoginEvent.TermsChanged(it)) },
                            onTermsClick = { onEvent(LoginEvent.TermsLinkClicked) },
                            onPrivacyClick = { onEvent(LoginEvent.PrivacyLinkClicked) }
                        )

                        // d. Inline consent error slot, aligned with checkbox label
                        AnimatedVisibility(
                            visible = !resolvedConsentError.isNullOrBlank(),
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            InlineErrorRow(
                                message = resolvedConsentError.orEmpty(),
                                language = state.selectedLanguage,
                                modifier = Modifier
                                    .padding(start = 48.dp, top = 2.dp)
                                    .testTag("consent_error_message")
                            )
                        }

                        Spacer(modifier = Modifier.height(cardSectionSpacing))

                        LoginPrimaryOtpButton(
                            isOtpRequestSuccess = state.isOtpRequestSuccess,
                            isSubmitting = state.isSubmitting,
                            isBusy = isBusy,
                            isInspectionMode = isInspectionMode,
                            selectedLanguage = state.selectedLanguage,
                            primarySaffron = primarySaffron,
                            otpSuccessComposition = otpSuccessComposition,
                            otpSuccessProgress = otpSuccessProgress,
                            otpSuccessDynamicProperties = otpSuccessDynamicProperties,
                            onClick = {
                                hideKeyboardAndClearFocus()
                                feedbackHandler.performTap()
                                onEvent(LoginEvent.GetOtpClicked)
                            }
                        )

                        Spacer(modifier = Modifier.height(cardSectionSpacing))

                        LoginOrDivider(
                            selectedLanguage = state.selectedLanguage,
                            inputBorder = inputBorder,
                            mutedInk = mutedInk
                        )

                        Spacer(modifier = Modifier.height(cardSectionSpacing))

                        LoginSocialAndGuestActions(
                            isBusy = isBusy,
                            selectedLanguage = state.selectedLanguage,
                            inputBg = inputBg,
                            inputBorder = inputBorder,
                            titleInk = titleInk,
                            mutedInk = mutedInk,
                            onGoogleClick = {
                                hideKeyboardAndClearFocus()
                                feedbackHandler.performTap()
                                onEvent(LoginEvent.GoogleClicked)
                            },
                            onGuestClick = {
                                hideKeyboardAndClearFocus()
                                feedbackHandler.performTap()
                                onEvent(LoginEvent.GuestClicked)
                            }
                        )

                        Spacer(modifier = Modifier.height(cardSectionSpacing))

                        LoginSecurityFooter(
                            selectedLanguage = state.selectedLanguage,
                            mutedInk = mutedInk
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

