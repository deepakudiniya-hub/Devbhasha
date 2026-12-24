package com.example.ui.screens

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.example.R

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

@StringRes
internal fun validatePhoneDigits(digits: String): Int? = when {
    digits.isEmpty() -> R.string.login_error_phone_empty
    digits.length != 10 -> R.string.login_error_phone_length
    digits.first() !in '6'..'9' -> R.string.login_error_phone_invalid
    else -> null
}
