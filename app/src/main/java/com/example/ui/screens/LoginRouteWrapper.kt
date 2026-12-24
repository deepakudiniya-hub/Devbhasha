package com.example.ui.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.R

private enum class LegalDialogType {
    TERMS,
    PRIVACY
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
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = loginText(
                        if (dialogType == LegalDialogType.TERMS) {
                            R.string.login_terms_dialog_title
                        } else {
                            R.string.login_privacy_dialog_title
                        },
                        selectedLanguage
                    ),
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    text = loginText(
                        if (dialogType == LegalDialogType.TERMS) {
                            R.string.login_terms_dialog_body
                        } else {
                            R.string.login_privacy_dialog_body
                        },
                        selectedLanguage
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
                    Text(text = loginText(R.string.login_dialog_close, selectedLanguage))
                }
            }
        )
    }
}
