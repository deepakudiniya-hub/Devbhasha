package com.example.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.example.R
import com.example.ui.theme.DevbhashaTheme

@Preview(name = "1. Empty State (Muted CTA)", showSystemUi = true)
@Composable
private fun LoginScreenEmptyPreview() {
    DevbhashaTheme(darkTheme = false) {
        LoginScreen(
            state = LoginUiState(),
            onEvent = {}
        )
    }
}

@Preview(name = "2. Valid Number (Active Saffron CTA)", showSystemUi = true)
@Composable
private fun LoginScreenValidPhonePreview() {
    DevbhashaTheme(darkTheme = false) {
        LoginScreen(
            state = LoginUiState(
                phoneDigits = "9876543210"
            ),
            onEvent = {}
        )
    }
}

@Preview(name = "3. Loading State", showSystemUi = true)
@Composable
private fun LoginScreenLoadingPreview() {
    DevbhashaTheme(darkTheme = false) {
        LoginScreen(
            state = LoginUiState(
                phoneDigits = "9876543210",
                isSubmitting = true
            ),
            onEvent = {}
        )
    }
}

@Preview(name = "4. Phone Field Error", showSystemUi = true)
@Composable
private fun LoginScreenPhoneErrorPreview() {
    DevbhashaTheme(darkTheme = false) {
        LoginScreen(
            state = LoginUiState(
                phoneDigits = "1234567890",
                phoneErrorRes = R.string.login_error_phone_invalid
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
                phoneDigits = "9876543210"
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
                isOtpRequestSuccess = true
            ),
            onEvent = {}
        )
    }
}
