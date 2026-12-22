package com.example.ui.screens

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.view.inputmethod.InputMethodManager
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.airbnb.lottie.LottieProperty
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.airbnb.lottie.compose.rememberLottieDynamicProperties
import com.airbnb.lottie.compose.rememberLottieDynamicProperty
import com.example.R
import com.example.ui.theme.DevbhashaTheme
import com.example.utils.LocalFeedbackHandler
import com.example.utils.UserManager
import com.example.utils.UserSession
import com.google.android.gms.auth.api.phone.SmsRetriever
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Status
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.AuthCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

@Immutable
data class CountryOption(
    val iso: String,
    val dialCode: String,
    @param:StringRes val nameRes: Int
)

val IndiaCountry = CountryOption(
    iso = "IN",
    dialCode = "+91",
    nameRes = R.string.login_country_india
)

val DefaultCountries: List<CountryOption> = listOf(IndiaCountry)

enum class LoginLanguage(
    val code: String,
    @param:StringRes val labelRes: Int
) {
    HINDI(code = "hi", labelRes = R.string.login_language_hi),
    ENGLISH(code = "en", labelRes = R.string.login_language_en);

    companion object {
        fun fromCode(code: String): LoginLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: HINDI
    }
}

@Immutable
data class LoginUiState(
    val selectedLanguage: LoginLanguage = LoginLanguage.HINDI,
    val selectedCountry: CountryOption = DefaultCountries.first(),
    val countries: List<CountryOption> = DefaultCountries,
    val phoneDigits: String = "",
    val isTermsAccepted: Boolean = false,
    val isSubmitting: Boolean = false,
    val isOtpRequestSuccess: Boolean = false,
    @param:StringRes val phoneErrorRes: Int? = null,
    val phoneErrorMessage: String? = null,
    @param:StringRes val consentErrorRes: Int? = null,
    @param:StringRes val snackbarMessageRes: Int? = null,
    val snackbarMessage: String? = null,
    val errorFeedbackCounter: Int = 0
)

sealed interface LoginEvent {
    data class LanguageSelected(val language: LoginLanguage) : LoginEvent
    data class CountrySelected(val country: CountryOption) : LoginEvent
    data class PhoneChanged(val rawInput: String) : LoginEvent
    data class TermsChanged(val accepted: Boolean) : LoginEvent
    data object TermsLinkClicked : LoginEvent
    data object PrivacyLinkClicked : LoginEvent
    data object GetOtpClicked : LoginEvent
    data object GoogleClicked : LoginEvent
    data object GuestClicked : LoginEvent
    data object SnackbarDismissed : LoginEvent
}

private enum class LegalDialogType {
    TERMS,
    PRIVACY
}

private enum class LoginFlowStep {
    LOGIN,
    OTP_VERIFY
}

private enum class OtpButtonVisualState {
    IDLE,
    LOADING,
    SUCCESS
}

/**
 * Formats raw 10-digit mobile numbers as 5+5 ("98765 43210") for display while storing digits only.
 */
private class FivePlusFivePhoneVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val digits = text.text.take(10)
        val formatted = if (digits.length > 5) {
            digits.substring(0, 5) + " " + digits.substring(5)
        } else {
            digits
        }
        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                val clamped = offset.coerceIn(0, digits.length)
                return if (clamped <= 5) clamped else clamped + 1
            }

            override fun transformedToOriginal(offset: Int): Int {
                val clamped = offset.coerceIn(0, formatted.length)
                val mapped = if (clamped <= 5) clamped else clamped - 1
                return mapped.coerceIn(0, digits.length)
            }
        }
        return TransformedText(AnnotatedString(formatted), offsetMapping)
    }
}

@StringRes
private fun validatePhoneDigits(digits: String): Int? = when {
    digits.isEmpty() -> R.string.login_error_phone_empty
    digits.length != 10 -> R.string.login_error_phone_length
    digits.first() !in '6'..'9' -> R.string.login_error_phone_invalid
    else -> null
}

/**
 * Thin stateful route wrapper owning form state via [rememberSaveable] and exposing typed callbacks.
 */
@Composable
fun LoginRoute(
    onRequestOtp: (dialCode: String, phoneDigits: String) -> Unit,
    onGoogleSignIn: () -> Unit,
    onGuestExplore: () -> Unit,
    modifier: Modifier = Modifier,
    initialLanguage: LoginLanguage = LoginLanguage.HINDI,
    onLanguageChanged: (LoginLanguage) -> Unit = {},
    onOpenTerms: (() -> Unit)? = null,
    onOpenPrivacy: (() -> Unit)? = null,
    isSubmittingExternal: Boolean = false,
    isOtpRequestSuccessExternal: Boolean = false,
    @StringRes externalPhoneErrorRes: Int? = null,
    externalPhoneErrorMessage: String? = null,
    @StringRes externalSnackbarMessageRes: Int? = null,
    externalSnackbarMessage: String? = null,
    externalErrorCount: Int = 0,
    onExternalSnackbarDismissed: () -> Unit = {},
    onExternalPhoneErrorCleared: () -> Unit = {}
) {
    var selectedLanguageCode by rememberSaveable(initialLanguage) { mutableStateOf(initialLanguage.code) }
    var phoneDigits by rememberSaveable { mutableStateOf("") }
    var isTermsAccepted by rememberSaveable { mutableStateOf(false) }
    var localPhoneErrorRes by rememberSaveable { mutableStateOf<Int?>(null) }
    var localConsentErrorRes by rememberSaveable { mutableStateOf<Int?>(null) }
    var localSnackbarRes by rememberSaveable { mutableStateOf<Int?>(null) }
    var localErrorCount by rememberSaveable { mutableIntStateOf(0) }
    var activeLegalDialog by rememberSaveable { mutableStateOf<LegalDialogType?>(null) }

    val selectedLanguage = LoginLanguage.fromCode(selectedLanguageCode)
    val selectedCountry = IndiaCountry

    val uiState = LoginUiState(
        selectedLanguage = selectedLanguage,
        selectedCountry = selectedCountry,
        countries = DefaultCountries,
        phoneDigits = phoneDigits,
        isTermsAccepted = isTermsAccepted,
        isSubmitting = isSubmittingExternal,
        isOtpRequestSuccess = isOtpRequestSuccessExternal,
        phoneErrorRes = localPhoneErrorRes ?: externalPhoneErrorRes,
        phoneErrorMessage = if (localPhoneErrorRes != null) null else externalPhoneErrorMessage,
        consentErrorRes = localConsentErrorRes,
        snackbarMessageRes = localSnackbarRes ?: externalSnackbarMessageRes,
        snackbarMessage = if (localSnackbarRes != null) null else externalSnackbarMessage,
        errorFeedbackCounter = localErrorCount + externalErrorCount
    )

    LoginScreen(
        state = uiState,
        onEvent = { event ->
            when (event) {
                is LoginEvent.LanguageSelected -> {
                    selectedLanguageCode = event.language.code
                    onLanguageChanged(event.language)
                    localSnackbarRes = if (event.language == LoginLanguage.HINDI) {
                        R.string.login_language_switched_hi
                    } else {
                        R.string.login_language_switched_en
                    }
                }

                is LoginEvent.CountrySelected -> Unit

                is LoginEvent.PhoneChanged -> {
                    val sanitized = event.rawInput.filter { it.isDigit() }.take(10)
                    phoneDigits = sanitized
                    if (localPhoneErrorRes != null) localPhoneErrorRes = null
                    if (externalPhoneErrorRes != null || externalPhoneErrorMessage != null) {
                        onExternalPhoneErrorCleared()
                    }
                }

                is LoginEvent.TermsChanged -> {
                    isTermsAccepted = event.accepted
                    if (event.accepted && localConsentErrorRes != null) {
                        localConsentErrorRes = null
                    }
                }

                LoginEvent.TermsLinkClicked -> {
                    if (onOpenTerms != null) {
                        onOpenTerms()
                    } else {
                        activeLegalDialog = LegalDialogType.TERMS
                    }
                }

                LoginEvent.PrivacyLinkClicked -> {
                    if (onOpenPrivacy != null) {
                        onOpenPrivacy()
                    } else {
                        activeLegalDialog = LegalDialogType.PRIVACY
                    }
                }

                LoginEvent.GetOtpClicked -> {
                    val phoneErr = validatePhoneDigits(phoneDigits)
                    val consentErr = if (!isTermsAccepted) R.string.login_error_consent_required else null
                    localPhoneErrorRes = phoneErr
                    localConsentErrorRes = consentErr
                    if (phoneErr == null && consentErr == null) {
                        onRequestOtp(selectedCountry.dialCode, phoneDigits)
                    } else {
                        localErrorCount += 1
                    }
                }

                LoginEvent.GoogleClicked -> {
                    onGoogleSignIn()
                }

                LoginEvent.GuestClicked -> {
                    if (!isTermsAccepted) {
                        localConsentErrorRes = R.string.login_error_consent_required
                        localErrorCount += 1
                    } else {
                        localConsentErrorRes = null
                        onGuestExplore()
                    }
                }

                LoginEvent.SnackbarDismissed -> {
                    localSnackbarRes = null
                    onExternalSnackbarDismissed()
                }
            }
        },
        modifier = modifier
    )

    activeLegalDialog?.let { dialogType ->
        AlertDialog(
            onDismissRequest = { activeLegalDialog = null },
            title = {
                Text(
                    text = stringResource(
                        if (dialogType == LegalDialogType.TERMS) {
                            R.string.login_terms_dialog_title
                        } else {
                            R.string.login_privacy_dialog_title
                        }
                    ),
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    text = stringResource(
                        if (dialogType == LegalDialogType.TERMS) {
                            R.string.login_terms_dialog_body
                        } else {
                            R.string.login_privacy_dialog_body
                        }
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { activeLegalDialog = null },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(text = stringResource(R.string.login_dialog_close))
                }
            }
        )
    }
}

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
        ?: state.snackbarMessageRes?.let { stringResource(it) }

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
        ?: state.phoneErrorRes?.let { stringResource(it) }
    val resolvedConsentError = state.consentErrorRes?.let { stringResource(it) }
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
    val cardBottomPadding = if (isKeyboardVisible) 12.dp else 16.dp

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
        containerColor = MaterialTheme.colorScheme.surface,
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
                    onLanguageSelected = { language ->
                        feedbackHandler.performTap()
                        onEvent(LoginEvent.LanguageSelected(language))
                    }
                )

                Surface(
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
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
                                start = 24.dp,
                                end = 24.dp,
                                top = cardTopPadding,
                                bottom = cardBottomPadding
                            )
                    ) {
                        // a. Mobile Number label
                        Text(
                            text = stringResource(R.string.login_mobile_label),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // b. Fixed India (+91) country code + Phone number input
                        PhoneInputRow(
                            selectedCountry = IndiaCountry,
                            phoneDigits = state.phoneDigits,
                            isError = hasPhoneError,
                            enabled = !isBusy,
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
                                modifier = Modifier
                                    .padding(start = 48.dp, top = 2.dp)
                                    .testTag("consent_error_message")
                            )
                        }

                        Spacer(modifier = Modifier.height(cardSectionSpacing))

                        // e. Primary CTA button ("Get OTP") — always enabled except while submitting/transitioning
                        val ctaVisualState = when {
                            state.isOtpRequestSuccess -> OtpButtonVisualState.SUCCESS
                            state.isSubmitting -> OtpButtonVisualState.LOADING
                            else -> OtpButtonVisualState.IDLE
                        }
                        val ctaButtonColors = if (state.isOtpRequestSuccess) {
                            ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                disabledContainerColor = MaterialTheme.colorScheme.primary,
                                disabledContentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            ButtonDefaults.buttonColors()
                        }

                        Button(
                            onClick = {
                                hideKeyboardAndClearFocus()
                                feedbackHandler.performTap()
                                onEvent(LoginEvent.GetOtpClicked)
                            },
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
                                                text = stringResource(R.string.login_cta_otp_sent),
                                                style = MaterialTheme.typography.titleSmall
                                            )
                                        }

                                        OtpButtonVisualState.LOADING -> {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(20.dp),
                                                strokeWidth = 2.dp,
                                                color = MaterialTheme.colorScheme.onPrimary
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text(
                                                text = stringResource(R.string.login_cta_sending_otp),
                                                style = MaterialTheme.typography.titleSmall
                                            )
                                        }

                                        OtpButtonVisualState.IDLE -> {
                                            Text(
                                                text = stringResource(R.string.login_cta_get_otp),
                                                style = MaterialTheme.typography.titleSmall
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(cardSectionSpacing))

                        // f. "OR" divider
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HorizontalDivider(
                                modifier = Modifier.weight(1f),
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                            Text(
                                text = stringResource(R.string.login_or_divider),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )
                            HorizontalDivider(
                                modifier = Modifier.weight(1f),
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(cardSectionSpacing))

                        // g. Two equal-width OutlinedButtons ("Google" & "Guest"), 9dp apart
                        val googleA11yLabel = stringResource(R.string.login_btn_google_cd)
                        val guestA11yLabel = stringResource(R.string.login_btn_guest_cd)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    hideKeyboardAndClearFocus()
                                    feedbackHandler.performTap()
                                    onEvent(LoginEvent.GoogleClicked)
                                },
                                enabled = !isBusy,
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .weight(1f)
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
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.login_btn_google_short),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    hideKeyboardAndClearFocus()
                                    feedbackHandler.performTap()
                                    onEvent(LoginEvent.GuestClicked)
                                },
                                enabled = !isBusy,
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .semantics(mergeDescendants = true) {
                                        contentDescription = guestA11yLabel
                                    }
                                    .testTag("guest_login_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.login_btn_guest_short),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(cardSectionSpacing))

                        // h. Security note
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.login_security_note),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LoginHeroSection(
    selectedLanguage: LoginLanguage,
    isSubmitting: Boolean,
    isKeyboardVisible: Boolean = false,
    onLanguageSelected: (LoginLanguage) -> Unit
) {
    var languageMenuExpanded by remember { mutableStateOf(false) }
    val currentLanguageLabel = stringResource(selectedLanguage.labelRes)
    val languageToggleCd = stringResource(R.string.login_language_toggle_cd, currentLanguageLabel)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primaryContainer,
                        MaterialTheme.colorScheme.surface
                    )
                )
            )
            .padding(
                start = 24.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = if (isKeyboardVisible) 16.dp else 40.dp
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top-right language toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                TextButton(
                    onClick = { languageMenuExpanded = true },
                    enabled = !isSubmitting,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .semantics { contentDescription = languageToggleCd }
                        .testTag("language_toggle_button")
                ) {
                    Text(
                        text = currentLanguageLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }

                DropdownMenu(
                    expanded = languageMenuExpanded,
                    onDismissRequest = { languageMenuExpanded = false }
                ) {
                    LoginLanguage.entries.forEach { language ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = stringResource(language.labelRes),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (language == selectedLanguage) {
                                        FontWeight.SemiBold
                                    } else {
                                        FontWeight.Normal
                                    }
                                )
                            },
                            onClick = {
                                languageMenuExpanded = false
                                onLanguageSelected(language)
                            }
                        )
                    }
                }
            }
        }

        // Centred portrait logo (96dp tall) over a 148dp radial glow
        Box(
            modifier = Modifier
                .size(148.dp)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                            Color.Transparent
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.login_logo),
                contentDescription = stringResource(R.string.login_logo_cd),
                contentScale = ContentScale.Fit,
                modifier = Modifier.height(96.dp)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Centred brand heading
        Text(
            text = stringResource(R.string.login_brand_name),
            style = MaterialTheme.typography.displaySmall.copy(letterSpacing = (-0.5).sp),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() }
        )

        Spacer(modifier = Modifier.height(4.dp))

        // Centred subtitle
        Text(
            text = stringResource(R.string.login_hero_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun PhoneInputRow(
    selectedCountry: CountryOption,
    phoneDigits: String,
    isError: Boolean,
    enabled: Boolean,
    focusRequester: FocusRequester,
    onPhoneChanged: (String) -> Unit,
    onImeDone: () -> Unit,
    onPhoneFieldBoundsChanged: (Rect) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val selectedCountryName = stringResource(selectedCountry.nameRes)
    val countryCodeCd = stringResource(
        R.string.login_country_picker_cd,
        selectedCountryName,
        selectedCountry.dialCode
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                width = 1.dp,
                color = if (isError) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.outline
                }
            ),
            modifier = Modifier
                .heightIn(min = 56.dp)
                .defaultMinSize(minWidth = 60.dp)
                .clearAndSetSemantics { contentDescription = countryCodeCd }
                .testTag("country_code_picker")
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
            ) {
                Text(
                    text = selectedCountry.dialCode,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (enabled) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                    },
                    maxLines = 1
                )
            }
        }

        OutlinedTextField(
            value = phoneDigits,
            onValueChange = onPhoneChanged,
            enabled = enabled,
            isError = isError,
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            visualTransformation = remember { FivePlusFivePhoneVisualTransformation() },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Phone,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(onDone = { onImeDone() }),
            placeholder = {
                Text(
                    text = stringResource(R.string.login_phone_placeholder),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                color = MaterialTheme.colorScheme.onSurface
            ),
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 56.dp)
                .onPlaced { onPhoneFieldBoundsChanged(it.boundsInRoot()) }
                .focusRequester(focusRequester)
                .testTag("phone_number_input")
        )
    }
}

@Composable
private fun ConsentRow(
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onTermsClick: () -> Unit,
    onPrivacyClick: () -> Unit
) {
    val checkboxCd = stringResource(R.string.login_consent_checkbox_cd)
    val prefix = stringResource(R.string.login_consent_prefix)
    val termsLabel = stringResource(R.string.login_consent_terms)
    val conjunction = stringResource(R.string.login_consent_and)
    val privacyLabel = stringResource(R.string.login_consent_privacy)

    val linkStyles = TextLinkStyles(
        style = SpanStyle(
            color = MaterialTheme.colorScheme.primary,
            textDecoration = TextDecoration.Underline,
            fontWeight = FontWeight.Medium
        )
    )

    val consentAnnotatedText = buildAnnotatedString {
        append(prefix)
        withLink(
            LinkAnnotation.Clickable(
                tag = "terms",
                styles = linkStyles,
                linkInteractionListener = { onTermsClick() }
            )
        ) {
            append(termsLabel)
        }
        append(conjunction)
        withLink(
            LinkAnnotation.Clickable(
                tag = "privacy",
                styles = linkStyles,
                linkInteractionListener = { onPrivacyClick() }
            )
        ) {
            append(privacyLabel)
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .semantics { contentDescription = checkboxCd }
                .testTag("terms_checkbox")
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 48.dp)
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                text = consentAnnotatedText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun InlineErrorRow(
    message: String,
    modifier: Modifier = Modifier
) {
    val errorIconCd = stringResource(R.string.login_error_icon_cd)

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier
                .padding(top = 1.dp)
                .defaultMinSize(minWidth = 18.dp, minHeight = 18.dp)
                .clearAndSetSemantics { contentDescription = errorIconCd }
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = 5.dp)
            ) {
                Text(
                    text = "!",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onError
                )
            }
        }
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.weight(1f)
        )
    }
}

/**
 * App integration entry point wiring [LoginRoute] to Firebase Phone Auth, Google Sign-In,
 * Guest exploration, language persistence, and [OtpVerificationScreen].
 */
@Composable
fun LoginScreen(
    onLoginSuccess: (uid: String, userName: String, phone: String, role: String) -> Unit,
    onSkip: ((role: String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val coroutineScope = rememberCoroutineScope()
    val userSession = remember { UserSession(context) }
    val auth = remember { FirebaseAuth.getInstance() }

    var flowStep by remember { mutableStateOf(LoginFlowStep.LOGIN) }
    var selectedLanguage by remember { mutableStateOf(LoginLanguage.fromCode(userSession.getLanguage())) }
    var activeDialCode by remember { mutableStateOf(DefaultCountries.first().dialCode) }
    var activePhoneDigits by remember { mutableStateOf("") }
    var otpCode by remember { mutableStateOf("") }
    var isOtpSent by remember { mutableStateOf(false) }
    var isOtpRequestSuccess by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var otpTimer by remember { mutableIntStateOf(30) }
    var isTimerRunning by remember { mutableStateOf(false) }
    var verificationId by remember { mutableStateOf("") }
    var resendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }

    var externalPhoneErrorRes by remember { mutableStateOf<Int?>(null) }
    var externalPhoneErrorMessage by remember { mutableStateOf<String?>(null) }
    var externalSnackbarRes by remember { mutableStateOf<Int?>(null) }
    var externalSnackbarMessage by remember { mutableStateOf<String?>(null) }
    var externalErrorCount by remember { mutableIntStateOf(0) }
    var otpErrorMessage by remember { mutableStateOf<String?>(null) }
    var otpStatusMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(isOtpRequestSuccess, flowStep) {
        if (isOtpRequestSuccess && flowStep == LoginFlowStep.LOGIN) {
            delay(950L)
            flowStep = LoginFlowStep.OTP_VERIFY
            isOtpRequestSuccess = false
        }
    }

    LaunchedEffect(isTimerRunning, otpTimer) {
        if (isTimerRunning && otpTimer > 0) {
            delay(1000L)
            otpTimer -= 1
        } else if (otpTimer == 0) {
            isTimerRunning = false
        }
    }

    fun startTimer() {
        otpTimer = 30
        isTimerRunning = true
    }

    // Persistent login: if Firebase already has a signed-in user, proceed directly.
    LaunchedEffect(Unit) {
        val existing = auth.currentUser
        if (existing != null) {
            val savedSessionName = if (userSession.getUserId() == existing.uid) {
                userSession.getUserName().takeUnless {
                    it.isBlank() || it.equals("Devotee", ignoreCase = true) || it.equals("Sadhak", ignoreCase = true)
                }
            } else {
                null
            }
            val name = existing.displayName?.takeIf { it.isNotBlank() }
                ?: savedSessionName
                ?: existing.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
                ?: existing.phoneNumber?.takeIf { it.isNotBlank() }
                ?: context.getString(R.string.login_guest_name)
            onLoginSuccess(existing.uid, name, existing.phoneNumber ?: "", "user")
        }
    }

    fun handleAuthException(e: Exception?) {
        externalErrorCount += 1
        when (e) {
            is FirebaseNetworkException -> {
                externalSnackbarRes = R.string.login_error_network
                otpErrorMessage = context.getString(R.string.login_error_network)
            }

            is FirebaseTooManyRequestsException -> {
                externalSnackbarRes = R.string.login_error_rate_limit
                otpErrorMessage = context.getString(R.string.login_error_rate_limit)
            }

            is FirebaseAuthInvalidCredentialsException -> {
                externalPhoneErrorRes = R.string.login_otp_invalid
                otpErrorMessage = context.getString(R.string.login_otp_invalid)
            }

            is FirebaseAuthUserCollisionException -> {
                val collisionMsg = e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: context.getString(R.string.login_error_generic)
                externalSnackbarMessage = collisionMsg
                otpErrorMessage = collisionMsg
            }

            else -> {
                val message = e?.localizedMessage?.takeIf { it.isNotBlank() }
                if (message != null) {
                    externalSnackbarMessage = message
                    otpErrorMessage = message
                } else {
                    externalSnackbarRes = R.string.login_error_generic
                    otpErrorMessage = context.getString(R.string.login_error_generic)
                }
            }
        }
    }

    fun authenticateOrLinkCredential(
        credential: AuthCredential,
        onAuthenticated: (FirebaseUser) -> Unit,
        onFailed: (Exception?) -> Unit
    ) {
        val existingUser = auth.currentUser?.takeIf { !it.isAnonymous }
        if (existingUser != null) {
            existingUser.linkWithCredential(credential).addOnCompleteListener { linkTask ->
                val linkedUser = linkTask.result?.user ?: auth.currentUser
                if (linkTask.isSuccessful && linkedUser != null) {
                    onAuthenticated(linkedUser)
                } else if (linkTask.exception is FirebaseAuthUserCollisionException) {
                    auth.signInWithCredential(credential).addOnCompleteListener { signInTask ->
                        val signedInUser = signInTask.result?.user ?: auth.currentUser
                        if (signInTask.isSuccessful && signedInUser != null) {
                            onAuthenticated(signedInUser)
                        } else {
                            onFailed(signInTask.exception)
                        }
                    }
                } else {
                    onFailed(linkTask.exception)
                }
            }
        } else {
            auth.signInWithCredential(credential).addOnCompleteListener { task ->
                val signedInUser = task.result?.user ?: auth.currentUser
                if (task.isSuccessful && signedInUser != null) {
                    onAuthenticated(signedInUser)
                } else {
                    onFailed(task.exception)
                }
            }
        }
    }

    fun signInWithPhoneCredential(credential: PhoneAuthCredential) {
        isSubmitting = true
        otpErrorMessage = null
        authenticateOrLinkCredential(
            credential = credential,
            onAuthenticated = { firebaseUser ->
                val resolvedPhone = if (activePhoneDigits.isNotBlank()) {
                    "$activeDialCode$activePhoneDigits"
                } else {
                    firebaseUser.phoneNumber ?: ""
                }
                val savedName = if (userSession.getUserId() == firebaseUser.uid) {
                    userSession.getUserName().takeUnless {
                        it.isBlank() || it.equals("Devotee", ignoreCase = true) || it.equals("Sadhak", ignoreCase = true)
                    }
                } else {
                    null
                }
                val finalName = savedName
                    ?: firebaseUser.displayName?.takeIf { it.isNotBlank() }
                    ?: resolvedPhone.ifBlank { context.getString(R.string.login_guest_name) }
                UserManager.initializeOrSyncUser(
                    uid = firebaseUser.uid,
                    userName = finalName,
                    phoneNumber = resolvedPhone,
                    email = firebaseUser.email.orEmpty()
                ) {
                    isSubmitting = false
                    onLoginSuccess(firebaseUser.uid, finalName, resolvedPhone, "user")
                }
            },
            onFailed = { exception ->
                isSubmitting = false
                otpCode = ""
                otpStatusMessage = null
                handleAuthException(exception)
            }
        )
    }

    fun triggerVerifyOtp() {
        if (otpCode.length != 6 || !otpCode.all { it.isDigit() }) {
            otpErrorMessage = context.getString(R.string.login_otp_verify_error)
            return
        }
        if (verificationId.isBlank()) {
            otpErrorMessage = context.getString(R.string.login_otp_request_first)
            return
        }
        val credential = PhoneAuthProvider.getCredential(verificationId, otpCode)
        signInWithPhoneCredential(credential)
    }

    val callbacks = remember {
        object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                isOtpRequestSuccess = false
                credential.smsCode?.let { otpCode = it }
                signInWithPhoneCredential(credential)
            }

            override fun onVerificationFailed(e: FirebaseException) {
                isSubmitting = false
                isOtpRequestSuccess = false
                verificationId = ""
                otpStatusMessage = null
                handleAuthException(e)
            }

            override fun onCodeSent(id: String, token: PhoneAuthProvider.ForceResendingToken) {
                verificationId = id
                resendToken = token
                isSubmitting = false
                isOtpSent = true
                otpErrorMessage = null
                otpStatusMessage = context.getString(R.string.login_otp_sent_toast)
                startTimer()
                if (flowStep == LoginFlowStep.LOGIN) {
                    isOtpRequestSuccess = true
                } else {
                    flowStep = LoginFlowStep.OTP_VERIFY
                }
            }
        }
    }

    fun triggerSendOtp(dialCode: String, digits: String, isResend: Boolean = false) {
        val activity = context as? Activity
        if (activity == null) {
            externalSnackbarRes = R.string.login_error_generic
            return
        }
        activeDialCode = dialCode
        activePhoneDigits = digits
        isOtpRequestSuccess = false
        isSubmitting = true
        externalPhoneErrorRes = null
        externalPhoneErrorMessage = null
        externalSnackbarRes = null
        externalSnackbarMessage = null
        otpErrorMessage = null

        try {
            SmsRetriever.getClient(activity).startSmsUserConsent(null)
        } catch (_: Exception) {
            // SMS user consent is optional; manual entry remains available.
        }

        try {
            val builder = PhoneAuthOptions.newBuilder(auth)
                .setPhoneNumber("$dialCode$digits")
                .setTimeout(60L, TimeUnit.SECONDS)
                .setActivity(activity)
                .setCallbacks(callbacks)
            val token = resendToken
            if (isResend && token != null) {
                builder.setForceResendingToken(token)
            }
            PhoneAuthProvider.verifyPhoneNumber(builder.build())
        } catch (e: Exception) {
            isSubmitting = false
            handleAuthException(e)
        }
    }

    // SMS Retriever listener for automatic OTP fill
    DisposableEffect(context, isOtpSent) {
        if (!isOtpSent) return@DisposableEffect onDispose {}

        val smsReceiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent?.action == SmsRetriever.SMS_RETRIEVED_ACTION) {
                    val extras = intent.extras
                    @Suppress("DEPRECATION")
                    val status = extras?.get(SmsRetriever.EXTRA_STATUS) as? Status
                    if (status?.statusCode == CommonStatusCodes.SUCCESS) {
                        @Suppress("DEPRECATION")
                        val message = extras.get(SmsRetriever.EXTRA_SMS_MESSAGE) as? String
                        val extractedCode = message?.let { Regex("\\b\\d{6}\\b").find(it)?.value }
                        if (!extractedCode.isNullOrEmpty()) {
                            otpCode = extractedCode
                            otpStatusMessage = context.getString(R.string.login_otp_auto_detected)
                        }
                    }
                }
            }
        }

        val filter = IntentFilter(SmsRetriever.SMS_RETRIEVED_ACTION)
        try {
            androidx.core.content.ContextCompat.registerReceiver(
                context,
                smsReceiver,
                filter,
                "com.google.android.gms.auth.api.phone.permission.SEND",
                null,
                androidx.core.content.ContextCompat.RECEIVER_EXPORTED
            )
        } catch (_: Exception) {
            // Ignore duplicate registration
        }

        onDispose {
            try {
                context.unregisterReceiver(smsReceiver)
            } catch (_: Exception) {
                // Ignore if already unregistered
            }
        }
    }

    LaunchedEffect(otpCode, isOtpSent) {
        if (isOtpSent && otpCode.length == 6 && otpCode.all { it.isDigit() } && !isSubmitting && verificationId.isNotBlank()) {
            delay(200L)
            triggerVerifyOtp()
        }
    }

    fun triggerGoogleSignIn() {
        val activity = context as? Activity
        if (activity == null) {
            externalSnackbarRes = R.string.login_error_google_failed
            return
        }
        coroutineScope.launch {
            isSubmitting = true
            externalSnackbarRes = null
            externalSnackbarMessage = null
            try {
                val credentialManager = CredentialManager.create(context)
                val clientId = context.getString(R.string.default_web_client_id)
                val signInOption = GetSignInWithGoogleOption.Builder(clientId).build()
                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(signInOption)
                    .build()

                val result = credentialManager.getCredential(activity, request)
                val credential = result.credential
                if (credential is CustomCredential &&
                    credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                ) {
                    val googleCredential = GoogleIdTokenCredential.createFrom(credential.data)
                    val idToken = googleCredential.idToken
                    if (idToken.isNotBlank()) {
                        val firebaseCred = GoogleAuthProvider.getCredential(idToken, null)
                        authenticateOrLinkCredential(
                            credential = firebaseCred,
                            onAuthenticated = { user ->
                                val resolvedEmail = googleCredential.id.ifBlank { user.email ?: "" }
                                val savedSessionName = if (userSession.getUserId() == user.uid) {
                                    userSession.getUserName().takeUnless {
                                        it.isBlank() || it.equals("Devotee", ignoreCase = true) || it.equals("Sadhak", ignoreCase = true)
                                    }
                                } else {
                                    null
                                }
                                val finalName = (googleCredential.displayName ?: "").trim().ifBlank {
                                    user.displayName?.trim()?.takeIf { it.isNotBlank() }
                                        ?: savedSessionName
                                        ?: resolvedEmail.substringBefore("@").trim().takeIf { it.isNotBlank() }
                                        ?: context.getString(R.string.login_guest_name)
                                }
                                UserManager.initializeOrSyncUser(
                                    uid = user.uid,
                                    userName = finalName,
                                    phoneNumber = user.phoneNumber ?: "",
                                    email = resolvedEmail
                                ) {
                                    isSubmitting = false
                                    onLoginSuccess(user.uid, finalName, user.phoneNumber ?: "", "user")
                                }
                            },
                            onFailed = { e ->
                                isSubmitting = false
                                handleAuthException(e)
                            }
                        )
                    } else {
                        isSubmitting = false
                        externalErrorCount += 1
                        externalSnackbarRes = R.string.login_error_google_failed
                    }
                } else {
                    isSubmitting = false
                    externalErrorCount += 1
                    externalSnackbarRes = R.string.login_error_google_failed
                }
            } catch (_: GetCredentialCancellationException) {
                isSubmitting = false
            } catch (e: Exception) {
                isSubmitting = false
                handleAuthException(e)
            }
        }
    }

    Crossfade(
        targetState = flowStep,
        label = "login_flow_crossfade",
        modifier = modifier.fillMaxSize()
    ) { step ->
        when (step) {
            LoginFlowStep.LOGIN -> {
                LoginRoute(
                    initialLanguage = selectedLanguage,
                    onLanguageChanged = { language ->
                        selectedLanguage = language
                        userSession.setLanguage(language.code)
                    },
                    onRequestOtp = { dialCode, digits ->
                        triggerSendOtp(dialCode = dialCode, digits = digits, isResend = false)
                    },
                    onGoogleSignIn = { triggerGoogleSignIn() },
                    onGuestExplore = {
                        val guestName = context.getString(R.string.login_guest_name)
                        onSkip?.invoke("guest")
                        onLoginSuccess("guest_explorer", guestName, "", "guest")
                    },
                    isSubmittingExternal = isSubmitting,
                    isOtpRequestSuccessExternal = isOtpRequestSuccess,
                    externalPhoneErrorRes = externalPhoneErrorRes,
                    externalPhoneErrorMessage = externalPhoneErrorMessage,
                    externalSnackbarMessageRes = externalSnackbarRes,
                    externalSnackbarMessage = externalSnackbarMessage,
                    externalErrorCount = externalErrorCount,
                    onExternalSnackbarDismissed = {
                        externalSnackbarRes = null
                        externalSnackbarMessage = null
                    },
                    onExternalPhoneErrorCleared = {
                        externalPhoneErrorRes = null
                        externalPhoneErrorMessage = null
                    }
                )
            }

            LoginFlowStep.OTP_VERIFY -> {
                OtpVerificationScreen(
                    phoneNumber = activePhoneDigits,
                    otpCode = otpCode,
                    onOtpChange = {
                        otpCode = it
                        if (otpErrorMessage != null) otpErrorMessage = null
                        if (it.length == 6) {
                            focusManager.clearFocus()
                            triggerVerifyOtp()
                        }
                    },
                    otpTimer = otpTimer,
                    isTimerRunning = isTimerRunning,
                    onVerifyOtpClick = {
                        focusManager.clearFocus()
                        triggerVerifyOtp()
                    },
                    onResendOtpClick = {
                        otpErrorMessage = null
                        triggerSendOtp(
                            dialCode = activeDialCode,
                            digits = activePhoneDigits,
                            isResend = true
                        )
                    },
                    onBackClick = {
                        isOtpSent = false
                        isOtpRequestSuccess = false
                        isSubmitting = false
                        otpCode = ""
                        verificationId = ""
                        otpErrorMessage = null
                        otpStatusMessage = null
                        flowStep = LoginFlowStep.LOGIN
                    },
                    onEditNumberClick = {
                        isOtpSent = false
                        isOtpRequestSuccess = false
                        isSubmitting = false
                        otpCode = ""
                        verificationId = ""
                        otpErrorMessage = null
                        otpStatusMessage = null
                        flowStep = LoginFlowStep.LOGIN
                    },
                    isLoading = isSubmitting,
                    isOtpSent = isOtpSent,
                    errorMessage = otpErrorMessage,
                    statusMessage = otpStatusMessage,
                    currentLanguage = selectedLanguage.code
                )
            }
        }
    }
}

// ============================================================================
// Previews (6 variants covering all 5 states + large-font accessibility)
// ============================================================================

@Preview(name = "1. Empty State", showSystemUi = true)
@Composable
private fun LoginScreenEmptyPreview() {
    DevbhashaTheme(darkTheme = false) {
        LoginScreen(
            state = LoginUiState(),
            onEvent = {}
        )
    }
}

@Preview(name = "2. Loading State", showSystemUi = true)
@Composable
private fun LoginScreenLoadingPreview() {
    DevbhashaTheme(darkTheme = false) {
        LoginScreen(
            state = LoginUiState(
                phoneDigits = "9876543210",
                isTermsAccepted = true,
                isSubmitting = true
            ),
            onEvent = {}
        )
    }
}

@Preview(name = "3. Phone Field Error", showSystemUi = true)
@Composable
private fun LoginScreenPhoneErrorPreview() {
    DevbhashaTheme(darkTheme = false) {
        LoginScreen(
            state = LoginUiState(
                phoneDigits = "1234567890",
                isTermsAccepted = true,
                phoneErrorRes = R.string.login_error_phone_invalid
            ),
            onEvent = {}
        )
    }
}

@Preview(name = "4. Consent Error", showSystemUi = true)
@Composable
private fun LoginScreenConsentErrorPreview() {
    DevbhashaTheme(darkTheme = false) {
        LoginScreen(
            state = LoginUiState(
                phoneDigits = "9876543210",
                isTermsAccepted = false,
                consentErrorRes = R.string.login_error_consent_required
            ),
            onEvent = {}
        )
    }
}

@Preview(name = "5. Network / Rate-Limit Error", showSystemUi = true)
@Composable
private fun LoginScreenNetworkErrorPreview() {
    DevbhashaTheme(darkTheme = false) {
        LoginScreen(
            state = LoginUiState(
                phoneDigits = "9876543210",
                isTermsAccepted = true,
                snackbarMessageRes = R.string.login_error_rate_limit
            ),
            onEvent = {}
        )
    }
}

@Preview(name = "6. Font Scale 2.0x Accessibility", showSystemUi = true, fontScale = 2.0f)
@Composable
private fun LoginScreenLargeFontPreview() {
    DevbhashaTheme(darkTheme = false) {
        LoginScreen(
            state = LoginUiState(
                phoneDigits = "9876543210",
                isTermsAccepted = false,
                consentErrorRes = R.string.login_error_consent_required
            ),
            onEvent = {}
        )
    }
}

@Preview(name = "7. OTP Sent Success Lottie", showSystemUi = true)
@Composable
private fun LoginScreenOtpSuccessPreview() {
    DevbhashaTheme(darkTheme = false) {
        LoginScreen(
            state = LoginUiState(
                phoneDigits = "9876543210",
                isTermsAccepted = true,
                isOtpRequestSuccess = true
            ),
            onEvent = {}
        )
    }
}
