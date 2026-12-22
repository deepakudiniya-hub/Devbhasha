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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.security.SecureScreenEffect
import com.example.ui.models.getAvatarById
import com.example.ui.theme.DevbhashaTheme
import com.example.ui.theme.MainText
import com.example.ui.theme.ProfileDivider
import com.example.ui.theme.ProfileSaffron
import com.example.ui.theme.SurfaceWhite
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
    onLogoutClick: (() -> Unit)? = null,
    onOpenWallet: (() -> Unit)? = null,
    onOpenHelpSupport: (() -> Unit)? = null,
    onOpenSettings: (() -> Unit)? = null,
    onOpenConsultationHistory: (() -> Unit)? = null,
    isDarkTheme: Boolean = false,
    onThemeToggle: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    // Preserve unused navigation parameters cleanly for caller compatibility
    @Suppress("UNUSED_EXPRESSION")
    onLogoutClick
    @Suppress("UNUSED_EXPRESSION")
    onOpenWallet
    @Suppress("UNUSED_EXPRESSION")
    onOpenHelpSupport
    @Suppress("UNUSED_EXPRESSION")
    onOpenConsultationHistory
    @Suppress("UNUSED_EXPRESSION")
    isDarkTheme
    @Suppress("UNUSED_EXPRESSION")
    onThemeToggle

    BackHandler(enabled = onBackClick != null) {
        onBackClick?.invoke()
    }

    // Prevent screenshots and recent-apps thumbnail leaks of personal details
    SecureScreenEffect(enabled = true)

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
        onBackClick = onBackClick,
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
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showAvatarOptionsSheet = false },
            sheetState = sheetState,
            containerColor = SurfaceWhite,
            contentColor = MainText
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 8.dp)
            ) {
                Text(
                    text = tr(R.string.profile_avatar_sheet_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MainText
                )
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = ProfileDivider, thickness = 1.dp)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clickable {
                            showAvatarOptionsSheet = false
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                        .padding(vertical = 12.dp)
                        .testTag("profile_avatar_gallery_option"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PhotoLibrary,
                        contentDescription = null,
                        tint = ProfileSaffron,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = tr(R.string.profile_avatar_option_gallery),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MainText
                    )
                }

                HorizontalDivider(color = ProfileDivider, thickness = 1.dp)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clickable {
                            showAvatarOptionsSheet = false
                            showAvatarPickerSheet = true
                        }
                        .padding(vertical = 12.dp)
                        .testTag("profile_avatar_preset_option"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Face,
                        contentDescription = null,
                        tint = ProfileSaffron,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = tr(R.string.profile_avatar_option_preset),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MainText
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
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
