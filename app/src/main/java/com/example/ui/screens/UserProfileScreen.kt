package com.example.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.res.Configuration
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.models.getAvatarById
import com.example.ui.theme.DevbhashaTheme
import com.example.utils.FirestoreProvider
import com.example.utils.LocalFeedbackHandler
import com.example.utils.UserSession
import com.example.utils.UserSessionViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.SetOptions
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageMetadata
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserProfileScreen(
    userId: String,
    userNameInitial: String = "",
    onBackClick: (() -> Unit)? = null,
    onOpenSettings: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {

    var showDiscardChangesDialog by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val feedbackHandler = LocalFeedbackHandler.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val userSession = remember { UserSession(context) }
    val isHindiLanguage = remember(userSession) { userSession.isHindi() }
    val localizedResources = remember(context, isHindiLanguage) {
        val config = Configuration(context.resources.configuration)
        config.setLocale(if (isHindiLanguage) Locale.forLanguageTag("hi") else Locale.ENGLISH)
        context.createConfigurationContext(config).resources
    }
    fun tr(@StringRes id: Int): String = localizedResources.getString(id)

    val authUser = FirebaseAuth.getInstance().currentUser
    val effectiveUserId = userId.ifBlank { authUser?.uid ?: userSession.getUserId() }
    val isAuthenticatedProfile = authUser != null &&
        effectiveUserId.isNotBlank() &&
        effectiveUserId != "guest_explorer" &&
        authUser.uid == effectiveUserId

    val initialName = remember(effectiveUserId, userNameInitial) {
        val raw = userNameInitial.ifBlank { userSession.getUserName() }.trim()
        if (raw.equals("Devotee", ignoreCase = true) || raw.equals("Guest", ignoreCase = true)) {
            ""
        } else {
            raw
        }
    }

    val initialForm = remember(effectiveUserId, initialName) {
        EditProfileFormState(
            name = initialName,
            dateOfBirth = userSession.getBirthDate(),
            timeOfBirth = userSession.getBirthTime(),
            placeOfBirth = userSession.getBirthPlace()
        )
    }

    var savedForm by remember(effectiveUserId) { mutableStateOf(initialForm) }
    var draftForm by remember(effectiveUserId) { mutableStateOf(initialForm) }
    var hasLocalEdits by remember(effectiveUserId) { mutableStateOf(false) }
    var nameTouched by remember(effectiveUserId) { mutableStateOf(false) }

    var phone by remember(effectiveUserId) {
        mutableStateOf(
            userSession.getPhoneNumber().ifBlank { authUser?.phoneNumber.orEmpty() }
        )
    }
    var avatarUrl by remember(effectiveUserId) { mutableStateOf("") }
    var isSaving by remember { mutableStateOf(false) }
    var isUploadingAvatar by remember { mutableStateOf(false) }
    var showAvatarOptionsSheet by remember { mutableStateOf(false) }
    var showAvatarPickerSheet by remember { mutableStateOf(false) }

    val handleBackNavigation: () -> Unit = {
        if (hasLocalEdits) {
            showDiscardChangesDialog = true
        } else {
            onBackClick?.invoke()
        }
    }

    BackHandler(enabled = onBackClick != null || hasLocalEdits) {
        handleBackNavigation()
    }

    val currentAvatarId by UserSessionViewModel.globalAvatarIdFlow.collectAsStateWithLifecycle()
    val hasSelectedPresetAvatar = userSession.isAuthenticatedUser() && currentAvatarId.startsWith("avatar_")
    val currentPresetAvatar = remember(currentAvatarId) { getAvatarById(currentAvatarId) }

    fun showMessage(message: String) {
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Short
            )
        }
    }

    // Observe Firestore users/{uid} document
    DisposableEffect(effectiveUserId) {
        val currentAuth = FirebaseAuth.getInstance().currentUser
        if (currentAuth == null || effectiveUserId.isBlank() || effectiveUserId == "guest_explorer" || currentAuth.uid != effectiveUserId) {
            return@DisposableEffect onDispose {}
        }

        val db = FirestoreProvider.get(context)
        val userReg = db.collection("users").document(effectiveUserId)
            .addSnapshotListener { snap, _ ->
                if (snap != null && snap.exists()) {
                    val remotePhone = snap.getString("phone")?.trim().orEmpty()
                    if (remotePhone.isNotBlank()) {
                        phone = remotePhone
                    }
                    val remoteAvatarUrl = (
                        snap.getString("avatarUrl")?.trim()?.takeIf { it.isNotBlank() }
                            ?: snap.getString("photoUrl")?.trim().orEmpty()
                        ).takeIf { it.startsWith("https://", ignoreCase = true) }.orEmpty()
                    avatarUrl = remoteAvatarUrl

                    val hasRemoteBirthDate = snap.contains("birthDate")
                    val hasRemoteBirthTime = snap.contains("birthTime")
                    val hasRemoteBirthPlace = snap.contains("birthPlace")
                    val remoteBirthDate = snap.getString("birthDate")?.trim().orEmpty()
                    val remoteBirthTime = snap.getString("birthTime")?.trim().orEmpty()
                    val remoteBirthPlace = snap.getString("birthPlace")?.trim().orEmpty()
                    if (hasRemoteBirthDate) userSession.setBirthDate(remoteBirthDate)
                    if (hasRemoteBirthTime) userSession.setBirthTime(remoteBirthTime)
                    if (hasRemoteBirthPlace) userSession.setBirthPlace(remoteBirthPlace)

                    val remoteForm = EditProfileFormState(
                        name = snap.getString("userName")?.trim().orEmpty().ifBlank { savedForm.name },
                        gender = GenderOption.normalize(snap.getString("gender").orEmpty()),
                        dateOfBirth = if (hasRemoteBirthDate) remoteBirthDate else savedForm.dateOfBirth,
                        timeOfBirth = if (hasRemoteBirthTime) remoteBirthTime else savedForm.timeOfBirth,
                        placeOfBirth = if (hasRemoteBirthPlace) remoteBirthPlace else savedForm.placeOfBirth,
                        currentAddress = snap.getString("currentAddress")?.trim().orEmpty(),
                        cityStateCountry = snap.getString("cityStateCountry")?.trim().orEmpty(),
                        pincode = snap.getString("pincode")?.trim().orEmpty().filter { it.isDigit() }.take(6)
                    )
                    savedForm = remoteForm
                    if (!hasLocalEdits) {
                        draftForm = remoteForm
                    }
                }
            }

        onDispose {
            userReg.remove()
        }
    }

    // Zero-permission Android Photo Picker for Firebase Storage avatar upload
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { selectedUri: Uri? ->
        if (selectedUri == null) return@rememberLauncherForActivityResult
        val authUid = FirebaseAuth.getInstance().currentUser?.uid
        if (authUid.isNullOrBlank() || !isAuthenticatedProfile) {
            showMessage(tr(R.string.profile_avatar_sign_in_required))
            return@rememberLauncherForActivityResult
        }

        isUploadingAvatar = true
        coroutineScope.launch {
            try {
                val jpegBytes = withContext(Dispatchers.IO) {
                    compressUriToJpegBytes(context, selectedUri)
                }
                if (jpegBytes == null || jpegBytes.isEmpty() || jpegBytes.size >= MAX_AVATAR_UPLOAD_BYTES) {
                    throw IllegalStateException("Image unavailable or exceeds upload limit")
                }

                val storageRef = FirebaseStorage.getInstance()
                    .reference
                    .child("users/$authUid/avatar.jpg")
                val metadata = StorageMetadata.Builder()
                    .setContentType("image/jpeg")
                    .build()

                storageRef.putBytes(jpegBytes, metadata).await()
                val downloadUrl = storageRef.downloadUrl.await().toString()

                val db = FirestoreProvider.get(context)
                db.collection("users").document(authUid)
                    .set(
                        mapOf(
                            "avatarUrl" to downloadUrl,
                            "photoUrl" to downloadUrl,
                            "updatedAt" to FieldValue.serverTimestamp()
                        ),
                        SetOptions.merge()
                    )
                    .await()

                avatarUrl = downloadUrl
                feedbackHandler.performSuccess()
                showMessage(tr(R.string.profile_avatar_updated))
            } catch (_: Exception) {
                feedbackHandler.performError()
                showMessage(tr(R.string.profile_avatar_upload_failed))
            } finally {
                isUploadingAvatar = false
            }
        }
    }

    fun openDatePicker() {
        focusManager.clearFocus()
        keyboardController?.hide()
        val calendar = parseDateToCalendar(draftForm.dateOfBirth)
        val dialog = DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val selected = Calendar.getInstance().apply {
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, month)
                    set(Calendar.DAY_OF_MONTH, dayOfMonth)
                }
                val formatted = SimpleDateFormat("dd-MMMM-yyyy", Locale.ENGLISH).format(selected.time)
                val updated = draftForm.copy(dateOfBirth = formatted)
                draftForm = updated
                hasLocalEdits = updated.normalized() != savedForm.normalized()
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        )
        dialog.datePicker.maxDate = System.currentTimeMillis()
        dialog.show()
    }

    fun openTimePicker() {
        focusManager.clearFocus()
        keyboardController?.hide()
        val (initialHour, initialMinute) = parseTimeToHourMinute(draftForm.timeOfBirth)
        TimePickerDialog(
            context,
            { _, hourOfDay, minute ->
                val selected = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, hourOfDay)
                    set(Calendar.MINUTE, minute)
                }
                val formatted = SimpleDateFormat("hh:mm a", Locale.ENGLISH).format(selected.time)
                val updated = draftForm.copy(timeOfBirth = formatted)
                draftForm = updated
                hasLocalEdits = updated.normalized() != savedForm.normalized()
            },
            initialHour,
            initialMinute,
            false
        ).show()
    }

    fun submitProfile() {
        focusManager.clearFocus()
        keyboardController?.hide()
        nameTouched = true

        val normalized = draftForm.normalized()
        if (normalized.name.isBlank()) {
            feedbackHandler.performError()
            return
        }
        if (normalized.pincode.isNotEmpty() && !normalized.pincode.matches(PINCODE_REGEX)) {
            feedbackHandler.performError()
            return
        }

        val currentAuth = FirebaseAuth.getInstance().currentUser
        if (currentAuth == null || !isAuthenticatedProfile) {
            userSession.setBirthDate(normalized.dateOfBirth)
            userSession.setBirthTime(normalized.timeOfBirth)
            userSession.setBirthPlace(normalized.placeOfBirth)
            savedForm = normalized
            draftForm = normalized
            hasLocalEdits = false
            feedbackHandler.performSuccess()
            showMessage(tr(R.string.profile_saved_local_only))
            return
        }

        val authUid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        isSaving = true

        val db = FirestoreProvider.get(context)
        val payload = hashMapOf<String, Any>(
            "userName" to normalized.name,
            "gender" to normalized.gender,
            "birthDate" to normalized.dateOfBirth,
            "birthTime" to normalized.timeOfBirth,
            "birthPlace" to normalized.placeOfBirth,
            "currentAddress" to normalized.currentAddress,
            "cityStateCountry" to normalized.cityStateCountry,
            "pincode" to normalized.pincode,
            "updatedAt" to FieldValue.serverTimestamp()
        )

        db.collection("users").document(authUid)
            .set(payload, SetOptions.merge())
            .addOnSuccessListener {
                userSession.saveUserSession(
                    userName = normalized.name,
                    isLoggedIn = true,
                    userId = authUid,
                    phoneNumber = phone
                )
                userSession.setBirthDate(normalized.dateOfBirth)
                userSession.setBirthTime(normalized.timeOfBirth)
                userSession.setBirthPlace(normalized.placeOfBirth)
                isSaving = false
                savedForm = normalized
                draftForm = normalized
                hasLocalEdits = false
                feedbackHandler.performSuccess()
                showMessage(tr(R.string.profile_saved_success))
            }
            .addOnFailureListener {
                isSaving = false
                feedbackHandler.performError()
                showMessage(tr(R.string.profile_save_failed))
            }
    }

    EditProfileScaffold(
        form = draftForm,
        savedForm = savedForm,
        nameTouched = nameTouched,
        maskedPhone = formatMaskedPhone(phone),
        avatarUrl = avatarUrl,
        presetAvatarRes = if (hasSelectedPresetAvatar) currentPresetAvatar.drawableRes else null,
        isSaving = isSaving,
        isUploadingAvatar = isUploadingAvatar,
        snackbarHostState = snackbarHostState,
        localizedResources = localizedResources,
        onBackClick = if (onBackClick != null) handleBackNavigation else null,
        onOpenSettings = onOpenSettings,
        onAvatarUploadClick = {
            feedbackHandler.performTap()
            if (isAuthenticatedProfile) {
                showAvatarOptionsSheet = true
            } else {
                showMessage(tr(R.string.profile_avatar_sign_in_required))
            }
        },
        onFormChange = { updated, touchedName ->
            if (touchedName) nameTouched = true
            draftForm = updated
            hasLocalEdits = updated.normalized() != savedForm.normalized()
        },
        onDobClick = {
            feedbackHandler.performTap()
            openDatePicker()
        },
        onTobClick = {
            feedbackHandler.performTap()
            openTimePicker()
        },
        onSubmitClick = {
            feedbackHandler.performTap()
            submitProfile()
        },
        modifier = modifier
    )

    if (showAvatarOptionsSheet) {
        ProfileAvatarOptionsSheet(
            title = tr(R.string.profile_avatar_sheet_title),
            galleryLabel = tr(R.string.profile_avatar_option_gallery),
            presetLabel = tr(R.string.profile_avatar_option_preset),
            onSelectGallery = {
                showAvatarOptionsSheet = false
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onSelectPreset = {
                showAvatarOptionsSheet = false
                showAvatarPickerSheet = true
            },
            onDismiss = { showAvatarOptionsSheet = false }
        )
    }

    if (showAvatarPickerSheet) {
        DevbhashaAvatarPickerSheet(
            currentAvatarId = if (hasSelectedPresetAvatar) currentPresetAvatar.id else "",
            onDismiss = { showAvatarPickerSheet = false },
            onAvatarSelected = { newAvatarId ->
                showAvatarPickerSheet = false
                if (userSession.setAvatarId(newAvatarId)) {
                    avatarUrl = ""
                    if (isAuthenticatedProfile) {
                        val db = FirestoreProvider.get(context)
                        db.collection("users").document(effectiveUserId)
                            .set(
                                mapOf(
                                    "avatarUrl" to "",
                                    "photoUrl" to "",
                                    "updatedAt" to FieldValue.serverTimestamp()
                                ),
                                SetOptions.merge()
                            )
                    }
                    feedbackHandler.performSuccess()
                    showMessage(tr(R.string.profile_avatar_updated))
                } else {
                    showMessage(tr(R.string.profile_avatar_sign_in_required))
                }
            }
        )
    }

    if (showDiscardChangesDialog) {
        ProfileDiscardChangesDialog(
            isHindiLanguage = isHindiLanguage,
            onConfirmDiscard = {
                showDiscardChangesDialog = false
                hasLocalEdits = false
                draftForm = savedForm
                onBackClick?.invoke()
            },
            onDismiss = { showDiscardChangesDialog = false }
        )
    }
}

@Preview(name = "Edit Profile - English", showSystemUi = true)
@Composable
private fun EditProfileEnglishPreview() {
    DevbhashaTheme(darkTheme = false) {
        val sample = EditProfileFormState(
            name = "Aarav Sharma",
            gender = "Male",
            dateOfBirth = "14-August-1995",
            timeOfBirth = "07:30 AM",
            placeOfBirth = "Varanasi",
            currentAddress = "402, Shanti Residency",
            cityStateCountry = "Jaipur, Rajasthan, India",
            pincode = "302001"
        )
        EditProfileScaffold(
            form = sample,
            savedForm = sample.copy(placeOfBirth = ""),
            nameTouched = false,
            maskedPhone = "+91-999xxxx171",
            avatarUrl = "",
            presetAvatarRes = null,
            isSaving = false,
            isUploadingAvatar = false,
            snackbarHostState = remember { SnackbarHostState() },
            localizedResources = null,
            onBackClick = {},
            onOpenSettings = {},
            onAvatarUploadClick = {},
            onFormChange = { _, _ -> },
            onDobClick = {},
            onTobClick = {},
            onSubmitClick = {}
        )
    }
}

@Preview(name = "Edit Profile - Hindi", showSystemUi = true, locale = "hi")
@Composable
private fun EditProfileHindiPreview() {
    DevbhashaTheme(darkTheme = false) {
        val sample = EditProfileFormState(
            name = "आरव शर्मा",
            gender = "Male",
            dateOfBirth = "14-August-1995",
            timeOfBirth = "07:30 AM",
            placeOfBirth = "वाराणसी",
            currentAddress = "",
            cityStateCountry = "",
            pincode = ""
        )
        EditProfileScaffold(
            form = sample,
            savedForm = sample,
            nameTouched = false,
            maskedPhone = "+91-999xxxx171",
            avatarUrl = "",
            presetAvatarRes = null,
            isSaving = false,
            isUploadingAvatar = false,
            snackbarHostState = remember { SnackbarHostState() },
            localizedResources = null,
            onBackClick = {},
            onOpenSettings = {},
            onAvatarUploadClick = {},
            onFormChange = { _, _ -> },
            onDobClick = {},
            onTobClick = {},
            onSubmitClick = {}
        )
    }
}
