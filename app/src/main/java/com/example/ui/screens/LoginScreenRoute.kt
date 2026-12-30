package com.example.ui.screens

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.example.utils.AppLocaleManager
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

private enum class LoginFlowStep {
    LOGIN,
    OTP_VERIFY
}

/**
 * App integration entry point wiring [LoginRoute] to Firebase Phone Auth, Google Sign-In,
 * Guest exploration, language persistence, and [OtpVerificationScreen].
 */
@Composable
fun LoginScreen(
    onLoginSuccess: (uid: String, userName: String, phone: String, role: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val coroutineScope = rememberCoroutineScope()
    val userSession = remember { UserSession(context) }
    val auth = remember { FirebaseAuth.getInstance() }

    var flowStep by rememberSaveable { mutableStateOf(LoginFlowStep.LOGIN) }
    var selectedLanguage by remember { mutableStateOf(LoginLanguage.fromCode(userSession.getLanguage())) }
    var activeDialCode by rememberSaveable { mutableStateOf(DefaultCountries.first().dialCode) }
    var activePhoneDigits by rememberSaveable { mutableStateOf("") }
    var otpCode by rememberSaveable { mutableStateOf("") }
    var isOtpSent by rememberSaveable { mutableStateOf(false) }
    var isOtpRequestSuccess by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var otpTimer by rememberSaveable { mutableIntStateOf(30) }
    var isTimerRunning by rememberSaveable { mutableStateOf(false) }
    var verificationId by rememberSaveable { mutableStateOf("") }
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
        when {
            isTimerRunning && otpTimer > 0 -> {
                delay(1000L)
                otpTimer -= 1
            }
            otpTimer == 0 -> isTimerRunning = false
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
                android.util.Log.w("LoginScreen", "Auth account collision", e)
                externalSnackbarRes = R.string.login_error_generic
                otpErrorMessage = context.getString(R.string.login_error_generic)
            }

            else -> {
                if (e != null) android.util.Log.w("LoginScreen", "Auth error", e)
                externalSnackbarRes = R.string.login_error_generic
                otpErrorMessage = context.getString(R.string.login_error_generic)
            }
        }
    }

    fun authenticateOrLinkCredential(
        credential: AuthCredential,
        onAuthenticated: (FirebaseUser) -> Unit,
        onFailed: (Exception?) -> Unit
    ) {
        fun signInDirectly() {
            auth.signInWithCredential(credential).addOnCompleteListener { task ->
                val signedInUser = task.result?.user ?: auth.currentUser
                if (task.isSuccessful && signedInUser != null) {
                    onAuthenticated(signedInUser)
                } else {
                    onFailed(task.exception)
                }
            }
        }

        val existingUser = auth.currentUser?.takeIf { !it.isAnonymous } ?: return signInDirectly()
        existingUser.linkWithCredential(credential).addOnCompleteListener { linkTask ->
            val linkedUser = linkTask.result?.user ?: auth.currentUser
            when {
                linkTask.isSuccessful && linkedUser != null -> onAuthenticated(linkedUser)
                linkTask.exception is FirebaseAuthUserCollisionException -> signInDirectly()
                else -> onFailed(linkTask.exception)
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

    val latestSignIn by rememberUpdatedState(::signInWithPhoneCredential)
    val latestHandleError by rememberUpdatedState(::handleAuthException)
    val latestStartTimer by rememberUpdatedState(::startTimer)
    val latestFlowStep by rememberUpdatedState(flowStep)

    val callbacks = remember {
        object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                isOtpRequestSuccess = false
                credential.smsCode?.let { otpCode = it }
                latestSignIn(credential)
            }

            override fun onVerificationFailed(e: FirebaseException) {
                isSubmitting = false
                isOtpRequestSuccess = false
                verificationId = ""
                otpStatusMessage = null
                latestHandleError(e)
            }

            override fun onCodeSent(id: String, token: PhoneAuthProvider.ForceResendingToken) {
                verificationId = id
                resendToken = token
                isSubmitting = false
                isOtpSent = true
                otpErrorMessage = null
                otpStatusMessage = context.getString(R.string.login_otp_sent_toast)
                latestStartTimer()
                if (latestFlowStep == LoginFlowStep.LOGIN) {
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

    // SMS User Consent API launcher for automatic OTP fill
    val smsConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val message = result.data?.getStringExtra(SmsRetriever.EXTRA_SMS_MESSAGE).orEmpty()
            val extractedCode = Regex("\\b\\d{6}\\b").find(message)?.value.orEmpty()
            if (extractedCode.isNotEmpty()) {
                otpCode = extractedCode
                otpStatusMessage = context.getString(R.string.login_otp_auto_detected)
            }
        }
    }

    // SMS User Consent listener for automatic OTP fill
    DisposableEffect(context, isOtpSent) {
        if (!isOtpSent) return@DisposableEffect onDispose {}

        val smsReceiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent?.action != SmsRetriever.SMS_RETRIEVED_ACTION) return
                val extras = intent.extras ?: return
                val status = IntentCompat.getParcelableExtra(
                    intent,
                    SmsRetriever.EXTRA_STATUS,
                    Status::class.java
                ) ?: return
                if (status.statusCode != CommonStatusCodes.SUCCESS) return
                val consentIntent = IntentCompat.getParcelableExtra(
                    intent,
                    SmsRetriever.EXTRA_CONSENT_INTENT,
                    Intent::class.java
                )
                if (consentIntent != null) {
                    runCatching { smsConsentLauncher.launch(consentIntent) }
                } else {
                    val message = extras.getString(SmsRetriever.EXTRA_SMS_MESSAGE).orEmpty()
                    val extractedCode = Regex("\\b\\d{6}\\b").find(message)?.value.orEmpty()
                    if (extractedCode.isNotEmpty()) {
                        otpCode = extractedCode
                        otpStatusMessage = context.getString(R.string.login_otp_auto_detected)
                    }
                }
            }
        }

        val filter = IntentFilter(SmsRetriever.SMS_RETRIEVED_ACTION)
        val receiverFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Context.RECEIVER_EXPORTED
        } else {
            ContextCompat.RECEIVER_EXPORTED
        }
        runCatching {
            ContextCompat.registerReceiver(
                context,
                smsReceiver,
                filter,
                "com.google.android.gms.auth.api.phone.permission.SEND",
                null,
                receiverFlags
            )
        }

        onDispose {
            runCatching { context.unregisterReceiver(smsReceiver) }
        }
    }

    LaunchedEffect(otpCode, isOtpSent) {
        if (isOtpSent && otpCode.length == 6 && otpCode.all { it.isDigit() } && !isSubmitting && verificationId.isNotBlank()) {
            delay(200L)
            triggerVerifyOtp()
        }
    }

    fun triggerGoogleSignIn() {
        val activity = context as? Activity ?: run {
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

                val credential = credentialManager.getCredential(activity, request).credential
                val customCredential = (credential as? CustomCredential)
                    ?.takeIf { it.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL }
                if (customCredential == null) {
                    isSubmitting = false
                    externalErrorCount += 1
                    externalSnackbarRes = R.string.login_error_google_failed
                    return@launch
                }

                val googleCredential = GoogleIdTokenCredential.createFrom(customCredential.data)
                val idToken = googleCredential.idToken
                if (idToken.isBlank()) {
                    isSubmitting = false
                    externalErrorCount += 1
                    externalSnackbarRes = R.string.login_error_google_failed
                    return@launch
                }

                val firebaseCred = GoogleAuthProvider.getCredential(idToken, null)
                authenticateOrLinkCredential(
                    credential = firebaseCred,
                    onAuthenticated = { user ->
                        val resolvedEmail = googleCredential.id.ifBlank { user.email.orEmpty() }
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
                            phoneNumber = user.phoneNumber.orEmpty(),
                            email = resolvedEmail
                        ) {
                            isSubmitting = false
                            onLoginSuccess(user.uid, finalName, user.phoneNumber.orEmpty(), "user")
                        }
                    },
                    onFailed = { e ->
                        isSubmitting = false
                        handleAuthException(e)
                    }
                )
            } catch (_: GetCredentialCancellationException) {
                isSubmitting = false
            } catch (_: NoCredentialException) {
                isSubmitting = false
                externalErrorCount += 1
                externalSnackbarRes = R.string.login_error_no_google_account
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
                        AppLocaleManager.applyAppLocale(context, language.code)
                    },
                    onRequestOtp = { dialCode, digits ->
                        triggerSendOtp(dialCode = dialCode, digits = digits, isResend = false)
                    },
                    onGoogleSignIn = { triggerGoogleSignIn() },
                    onGuestExplore = {
                        val guestName = context.getString(R.string.login_guest_name)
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
