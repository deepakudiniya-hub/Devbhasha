package com.example.ui.screens

import android.content.Context
import android.view.inputmethod.InputMethodManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import com.airbnb.lottie.LottieProperty
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.airbnb.lottie.compose.rememberLottieDynamicProperties
import com.airbnb.lottie.compose.rememberLottieDynamicProperty
import com.example.R
import com.example.ui.theme.DeepSaffron
import com.example.ui.theme.LocalDarkTheme
import com.example.ui.theme.OnPrimaryLight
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
    val isPhoneValid = isPhoneValidForOtp(state.phoneDigits)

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

    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val canvasBg = colorScheme.background
    val cardBg = if (isDark) colorScheme.surfaceContainerLow else colorScheme.surfaceContainerLowest
    val inputBg = if (isDark) colorScheme.surfaceContainer else colorScheme.surfaceContainerLowest
    val googleButtonBg = if (isDark) colorScheme.surfaceContainer else colorScheme.surfaceContainerLowest
    val cardBorder = colorScheme.outline
    val inputBorder = colorScheme.outline
    val dividerColor = colorScheme.outline.copy(alpha = if (isDark) 0.55f else 0.72f)
    val titleInk = colorScheme.onSurface
    val mutedInk = colorScheme.onSurfaceVariant
    val primarySaffron = if (isDark) DeepSaffron else colorScheme.primary
    val activeOtpContent = if (isDark) OnPrimaryLight else colorScheme.onPrimary

    val otpSuccessComposition by rememberLottieComposition(
        LottieCompositionSpec.RawRes(R.raw.lottie_otp_success)
    )
    val otpSuccessProgress by animateLottieCompositionAsState(
        composition = otpSuccessComposition,
        isPlaying = state.isOtpRequestSuccess && !isInspectionMode,
        iterations = 1,
        restartOnPlay = true
    )
    val activeOtpContentArgb = activeOtpContent.toArgb()
    val otpSuccessDynamicProperties = rememberLottieDynamicProperties(
        rememberLottieDynamicProperty(
            property = LottieProperty.STROKE_COLOR,
            value = activeOtpContentArgb,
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
    val hasPhoneError = !resolvedPhoneError.isNullOrBlank()

    var phoneShakeTarget by remember { mutableStateOf(0.dp) }
    val phoneShakeOffset by animateDpAsState(
        targetValue = phoneShakeTarget,
        animationSpec = tween(durationMillis = 55),
        label = "phone_error_shake_offset"
    )
    val currentErrorKey = remember(resolvedPhoneError, state.errorFeedbackCounter) {
        resolvedPhoneError to state.errorFeedbackCounter
    }
    var lastErrorKey by remember { mutableStateOf(currentErrorKey) }
    LaunchedEffect(currentErrorKey) {
        if (currentErrorKey != lastErrorKey) {
            lastErrorKey = currentErrorKey
            val hasPhoneErr = !resolvedPhoneError.isNullOrBlank()
            if (state.errorFeedbackCounter > 0 || hasPhoneErr) {
                feedbackHandler.performError()
            }
            if (hasPhoneErr) {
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
    val cardSectionSpacing = if (isKeyboardVisible) 12.dp else 16.dp
    val cardPaddingVertical = if (isKeyboardVisible) 16.dp else 22.dp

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
        contentWindowInsets = WindowInsets.safeDrawing.exclude(WindowInsets.ime),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.imePadding()
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
        ) {
            val minViewportHeight = maxHeight

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 480.dp)
                        .heightIn(min = minViewportHeight),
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
                        shape = RoundedCornerShape(20.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, cardBorder),
                        shadowElevation = 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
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
                                    horizontal = 18.dp,
                                    vertical = cardPaddingVertical
                                )
                        ) {
                            Text(
                                text = loginText(R.string.login_mobile_label, state.selectedLanguage),
                                style = MaterialTheme.typography.labelLarge,
                                color = titleInk
                            )

                            Spacer(modifier = Modifier.height(10.dp))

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

                            AnimatedVisibility(
                                visible = hasPhoneError,
                                enter = fadeIn() + expandVertically(),
                                exit = fadeOut() + shrinkVertically()
                            ) {
                                InlineErrorRow(
                                    message = resolvedPhoneError.orEmpty(),
                                    language = state.selectedLanguage,
                                    modifier = Modifier
                                        .padding(top = 8.dp)
                                        .testTag("phone_error_message")
                                )
                            }

                            Spacer(modifier = Modifier.height(cardSectionSpacing))

                            LoginPrimaryOtpButton(
                                isPhoneValid = isPhoneValid,
                                isOtpRequestSuccess = state.isOtpRequestSuccess,
                                isSubmitting = state.isSubmitting,
                                isBusy = isBusy,
                                isInspectionMode = isInspectionMode,
                                selectedLanguage = state.selectedLanguage,
                                primarySaffron = primarySaffron,
                                activeContentColor = activeOtpContent,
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
                                dividerColor = dividerColor,
                                mutedInk = mutedInk
                            )

                            Spacer(modifier = Modifier.height(cardSectionSpacing))

                            LoginSocialAndGuestActions(
                                isBusy = isBusy,
                                selectedLanguage = state.selectedLanguage,
                                cardBg = cardBg,
                                googleButtonBg = googleButtonBg,
                                outlineColor = inputBorder,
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
                        }
                    }

                    LoginLegalNotice(
                        language = state.selectedLanguage,
                        mutedInk = mutedInk,
                        onTermsClick = { onEvent(LoginEvent.TermsLinkClicked) },
                        onPrivacyClick = { onEvent(LoginEvent.PrivacyLinkClicked) },
                        modifier = Modifier.padding(
                            horizontal = 20.dp,
                            vertical = if (isKeyboardVisible) 10.dp else 14.dp
                        )
                    )

                    Spacer(modifier = Modifier.weight(1f))

                    LoginSecurityFooter(
                        selectedLanguage = state.selectedLanguage,
                        mutedInk = mutedInk,
                        modifier = Modifier.padding(
                            horizontal = 20.dp,
                            vertical = if (isKeyboardVisible) 12.dp else 16.dp
                        )
                    )
                }
            }
        }
    }
}
