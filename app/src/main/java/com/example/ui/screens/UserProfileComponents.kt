package com.example.ui.screens

import android.content.Context
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.MainText
import com.example.ui.theme.ProfileButtonDisabled
import com.example.ui.theme.ProfileCanvasIvory
import com.example.ui.theme.ProfileDivider
import com.example.ui.theme.ProfileLabelMuted
import com.example.ui.theme.ProfilePlaceholderMuted
import com.example.ui.theme.ProfileSaffron
import com.example.ui.theme.ProfileSaffronPressed
import com.example.ui.theme.SaffronContainer
import com.example.ui.theme.SurfaceWhite
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Immutable
internal data class EditProfileFormState(
    val name: String = "",
    val gender: String = "",
    val dateOfBirth: String = "",
    val timeOfBirth: String = "",
    val placeOfBirth: String = "",
    val currentAddress: String = "",
    val cityStateCountry: String = "",
    val pincode: String = ""
) {
    fun normalized(): EditProfileFormState = copy(
        name = name.trim(),
        gender = gender.trim(),
        dateOfBirth = dateOfBirth.trim(),
        timeOfBirth = timeOfBirth.trim(),
        placeOfBirth = placeOfBirth.trim(),
        currentAddress = currentAddress.trim(),
        cityStateCountry = cityStateCountry.trim(),
        pincode = pincode.trim()
    )
}

internal enum class GenderOption(
    val canonicalValue: String,
    @param:StringRes val labelRes: Int,
    val tag: String
) {
    MALE("Male", R.string.profile_gender_male, "profile_gender_male"),
    FEMALE("Female", R.string.profile_gender_female, "profile_gender_female"),
    OTHER("Other", R.string.profile_gender_other, "profile_gender_other");

    companion object {
        fun normalize(raw: String): String {
            val cleaned = raw.trim()
            return when {
                cleaned.equals("Male", ignoreCase = true) || cleaned == "पुरुष" -> MALE.canonicalValue
                cleaned.equals("Female", ignoreCase = true) || cleaned == "महिला" -> FEMALE.canonicalValue
                cleaned.equals("Other", ignoreCase = true) || cleaned == "अन्य" -> OTHER.canonicalValue
                else -> ""
            }
        }
    }
}

internal val PINCODE_REGEX = Regex("^\\d{6}$")
internal const val MAX_AVATAR_UPLOAD_BYTES = 5 * 1024 * 1024

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EditProfileScaffold(
    form: EditProfileFormState,
    savedForm: EditProfileFormState,
    nameTouched: Boolean,
    maskedPhone: String,
    avatarUrl: String,
    presetAvatarRes: Int?,
    isSaving: Boolean,
    isUploadingAvatar: Boolean,
    snackbarHostState: SnackbarHostState,
    localizedResources: Resources?,
    onBackClick: (() -> Unit)?,
    onOpenSettings: (() -> Unit)?,
    onAvatarUploadClick: () -> Unit,
    onFormChange: (updated: EditProfileFormState, touchedName: Boolean) -> Unit,
    onDobClick: () -> Unit,
    onTobClick: () -> Unit,
    onSubmitClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isInspection = LocalInspectionMode.current
    @Composable
    fun label(@StringRes id: Int): String =
        if (isInspection || localizedResources == null) stringResource(id) else localizedResources.getString(id)

    val isNameInvalid = form.name.trim().isBlank()
    val showNameError = nameTouched && isNameInvalid
    val isPincodeInvalid = form.pincode.isNotEmpty() && !form.pincode.matches(PINCODE_REGEX)
    val hasChanges = form.normalized() != savedForm.normalized()
    val isSubmitEnabled = hasChanges && !isNameInvalid && !isPincodeInvalid && !isSaving && !isUploadingAvatar

    val submitInteractionSource = remember { MutableInteractionSource() }
    val isSubmitPressed by submitInteractionSource.collectIsPressedAsState()
    val submitContainerColor by animateColorAsState(
        targetValue = when {
            !isSubmitEnabled -> ProfileButtonDisabled
            isSubmitPressed -> ProfileSaffronPressed
            else -> ProfileSaffron
        },
        animationSpec = tween(durationMillis = 150),
        label = "submit_btn_color"
    )

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = ProfileCanvasIvory,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            Surface(
                color = SurfaceWhite,
                shadowElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (onBackClick != null) {
                            IconButton(
                                onClick = onBackClick,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("profile_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = label(R.string.profile_back_cd),
                                    tint = MainText
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.width(16.dp))
                        }

                        Text(
                            text = label(R.string.profile_title),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = MainText,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 8.dp)
                        )

                        if (onOpenSettings != null) {
                            IconButton(
                                onClick = onOpenSettings,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("profile_settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Settings,
                                    contentDescription = label(R.string.profile_settings_cd),
                                    tint = MainText
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.width(12.dp))
                        }
                    }
                    HorizontalDivider(color = ProfileDivider, thickness = 1.dp)
                }
            }
        },
        bottomBar = {
            Surface(
                color = SurfaceWhite,
                shadowElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                ) {
                    HorizontalDivider(color = ProfileDivider, thickness = 1.dp)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Button(
                            onClick = onSubmitClick,
                            enabled = isSubmitEnabled,
                            interactionSource = submitInteractionSource,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = submitContainerColor,
                                contentColor = SurfaceWhite,
                                disabledContainerColor = ProfileButtonDisabled,
                                disabledContentColor = SurfaceWhite
                            ),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 560.dp)
                                .heightIn(min = 48.dp)
                                .testTag("profile_submit_button")
                        ) {
                            if (isSaving) {
                                CircularProgressIndicator(
                                    color = SurfaceWhite,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = label(R.string.profile_saving),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                            } else {
                                Text(
                                    text = label(R.string.profile_submit),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(ProfileCanvasIvory)
                .padding(innerPadding)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .padding(horizontal = 20.dp, vertical = 24.dp)
            ) {
                // Header: Centered 92dp circular avatar + bottom-right cloud upload button + masked phone
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier.size(104.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = SaffronContainer,
                            border = BorderStroke(
                                width = 1.5.dp,
                                color = if (avatarUrl.isNotBlank() || presetAvatarRes != null) ProfileSaffron else ProfileDivider
                            ),
                            modifier = Modifier
                                .size(92.dp)
                                .clip(CircleShape)
                                .clickable(enabled = !isUploadingAvatar, onClick = onAvatarUploadClick)
                                .testTag("profile_avatar_image")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                when {
                                    avatarUrl.isNotBlank() -> {
                                        AsyncImage(
                                            model = avatarUrl,
                                            contentDescription = label(R.string.profile_avatar_cd),
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(CircleShape)
                                        )
                                    }

                                    presetAvatarRes != null -> {
                                        Image(
                                            painter = painterResource(id = presetAvatarRes),
                                            contentDescription = label(R.string.profile_avatar_cd),
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(CircleShape)
                                        )
                                    }

                                    else -> {
                                        Icon(
                                            imageVector = Icons.Outlined.Person,
                                            contentDescription = label(R.string.profile_avatar_cd),
                                            tint = ProfileSaffron,
                                            modifier = Modifier.size(40.dp)
                                        )
                                    }
                                }

                                if (isUploadingAvatar) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(MainText.copy(alpha = 0.35f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(
                                            color = SurfaceWhite,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Small bottom-right white cloud-upload circular button (48dp touch target)
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(48.dp)
                                .clickable(
                                    enabled = !isUploadingAvatar,
                                    onClick = onAvatarUploadClick
                                )
                                .testTag("profile_avatar_upload_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = SurfaceWhite,
                                border = BorderStroke(1.dp, ProfileDivider),
                                shadowElevation = 2.dp,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.CloudUpload,
                                        contentDescription = label(R.string.profile_avatar_upload_cd),
                                        tint = ProfileSaffron,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (maskedPhone.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = maskedPhone,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 0.2.sp
                            ),
                            color = ProfileLabelMuted,
                            modifier = Modifier.testTag("profile_masked_phone")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))

                // 1. Name* (required, inline error if blank)
                UnderlineTextField(
                    label = label(R.string.profile_label_name),
                    required = true,
                    value = form.name,
                    placeholder = label(R.string.profile_placeholder_name),
                    errorText = if (showNameError) label(R.string.profile_error_name_required) else null,
                    enabled = !isSaving,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    ),
                    onValueChange = { onFormChange(form.copy(name = it), true) },
                    fieldTestTag = "profile_name_input"
                )

                Spacer(modifier = Modifier.height(20.dp))

                // 2. Gender (horizontal radio row: Male, Female, Other with #D9631A ring/fill)
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = label(R.string.profile_label_gender),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Medium
                        ),
                        color = ProfileLabelMuted
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectableGroup(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        GenderOption.entries.forEach { option ->
                            val selected = form.gender.equals(option.canonicalValue, ignoreCase = true)
                            Row(
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .selectable(
                                        selected = selected,
                                        enabled = !isSaving,
                                        role = Role.RadioButton,
                                        onClick = {
                                            onFormChange(
                                                form.copy(gender = option.canonicalValue),
                                                false
                                            )
                                        }
                                    )
                                    .padding(end = 8.dp)
                                    .testTag(option.tag),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = selected,
                                    onClick = null,
                                    enabled = !isSaving,
                                    colors = RadioButtonDefaults.colors(
                                        selectedColor = ProfileSaffron,
                                        unselectedColor = ProfileLabelMuted.copy(alpha = 0.65f)
                                    )
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = label(option.labelRes),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MainText
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = ProfileDivider, thickness = 1.dp)
                }

                Spacer(modifier = Modifier.height(20.dp))

                // 3. Date of Birth (read-only clickable row opening DatePickerDialog, dd-MMMM-yyyy)
                UnderlineClickableField(
                    label = label(R.string.profile_label_dob),
                    value = form.dateOfBirth,
                    placeholder = label(R.string.profile_placeholder_dob),
                    trailingIcon = Icons.Outlined.CalendarToday,
                    trailingIconCd = label(R.string.profile_calendar_cd),
                    enabled = !isSaving,
                    onClick = onDobClick,
                    fieldTestTag = "profile_dob_field"
                )

                Spacer(modifier = Modifier.height(20.dp))

                // 4. Time of Birth (read-only clickable row opening TimePickerDialog, hh:mm a)
                UnderlineClickableField(
                    label = label(R.string.profile_label_tob),
                    value = form.timeOfBirth,
                    placeholder = label(R.string.profile_placeholder_tob),
                    trailingIcon = Icons.Outlined.Schedule,
                    trailingIconCd = label(R.string.profile_clock_cd),
                    enabled = !isSaving,
                    onClick = onTobClick,
                    fieldTestTag = "profile_tob_field"
                )

                Spacer(modifier = Modifier.height(20.dp))

                // 5. Place of Birth
                UnderlineTextField(
                    label = label(R.string.profile_label_pob),
                    value = form.placeOfBirth,
                    placeholder = label(R.string.profile_placeholder_pob),
                    enabled = !isSaving,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    ),
                    onValueChange = { onFormChange(form.copy(placeOfBirth = it), false) },
                    fieldTestTag = "profile_pob_input"
                )

                Spacer(modifier = Modifier.height(20.dp))

                // 6. Current Address
                UnderlineTextField(
                    label = label(R.string.profile_label_current_address),
                    value = form.currentAddress,
                    placeholder = label(R.string.profile_placeholder_current_address),
                    enabled = !isSaving,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    ),
                    onValueChange = { onFormChange(form.copy(currentAddress = it), false) },
                    fieldTestTag = "profile_address_input"
                )

                Spacer(modifier = Modifier.height(20.dp))

                // 7. City, State, Country
                UnderlineTextField(
                    label = label(R.string.profile_label_city_state_country),
                    value = form.cityStateCountry,
                    placeholder = label(R.string.profile_placeholder_city_state_country),
                    enabled = !isSaving,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    ),
                    onValueChange = { onFormChange(form.copy(cityStateCountry = it), false) },
                    fieldTestTag = "profile_city_state_country_input"
                )

                Spacer(modifier = Modifier.height(20.dp))

                // 8. Pincode (6-digit numeric validation)
                UnderlineTextField(
                    label = label(R.string.profile_label_pincode),
                    value = form.pincode,
                    placeholder = label(R.string.profile_placeholder_pincode),
                    errorText = if (isPincodeInvalid) label(R.string.profile_error_pincode_invalid) else null,
                    enabled = !isSaving,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (isSubmitEnabled) onSubmitClick()
                        }
                    ),
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }.take(6)
                        onFormChange(form.copy(pincode = digits), false)
                    },
                    fieldTestTag = "profile_pincode_input"
                )

                Spacer(modifier = Modifier.height(28.dp))
            }
        }
    }
}

@Composable
internal fun UnderlineTextField(
    label: String,
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit,
    fieldTestTag: String,
    required: Boolean = false,
    errorText: String? = null,
    enabled: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    var isFocused by remember { mutableStateOf(false) }
    val hasError = !errorText.isNullOrBlank()

    val underlineColor by animateColorAsState(
        targetValue = when {
            hasError -> ErrorRed
            isFocused -> ProfileSaffron
            else -> ProfileDivider
        },
        animationSpec = tween(durationMillis = 150),
        label = "underline_color"
    )
    val underlineThickness by animateDpAsState(
        targetValue = if (isFocused || hasError) 1.5.dp else 1.dp,
        animationSpec = tween(durationMillis = 150),
        label = "underline_thickness"
    )

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = buildAnnotatedString {
                append(label)
                if (required) {
                    withStyle(SpanStyle(color = ProfileSaffron, fontWeight = FontWeight.SemiBold)) {
                        append("*")
                    }
                }
            },
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Medium
            ),
            color = if (isFocused) ProfileSaffron else ProfileLabelMuted
        )

        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = true,
            textStyle = TextStyle(
                color = MainText,
                fontSize = 15.sp,
                fontWeight = FontWeight.Normal
            ),
            cursorBrush = SolidColor(ProfileSaffron),
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .onFocusChanged { isFocused = it.isFocused }
                .testTag(fieldTestTag),
            decorationBox = { innerTextField ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                            color = ProfilePlaceholderMuted
                        )
                    }
                    innerTextField()
                }
            }
        )

        HorizontalDivider(
            color = underlineColor,
            thickness = underlineThickness
        )

        AnimatedVisibility(
            visible = hasError,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Text(
                text = errorText.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = ErrorRed,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
internal fun UnderlineClickableField(
    label: String,
    value: String,
    placeholder: String,
    trailingIcon: ImageVector,
    trailingIconCd: String,
    enabled: Boolean,
    onClick: () -> Unit,
    fieldTestTag: String
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Medium
            ),
            color = ProfileLabelMuted
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .clickable(enabled = enabled, onClick = onClick)
                .padding(vertical = 12.dp)
                .testTag(fieldTestTag),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = value.ifBlank { placeholder },
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                color = if (value.isBlank()) ProfilePlaceholderMuted else MainText,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = trailingIcon,
                contentDescription = trailingIconCd,
                tint = ProfileLabelMuted,
                modifier = Modifier.size(18.dp)
            )
        }

        HorizontalDivider(
            color = ProfileDivider,
            thickness = 1.dp
        )
    }
}

internal fun formatMaskedPhone(rawPhone: String): String {
    val trimmed = rawPhone.trim()
    if (trimmed.isBlank()) return ""
    val digitsOnly = trimmed.filter { it.isDigit() }
    if (digitsOnly.length < 6) return trimmed

    val (countryCode, localDigits) = when {
        digitsOnly.length == 10 -> "+91" to digitsOnly
        digitsOnly.length == 12 && digitsOnly.startsWith("91") -> "+91" to digitsOnly.substring(2)
        digitsOnly.length > 10 -> "+${digitsOnly.dropLast(10)}" to digitsOnly.takeLast(10)
        else -> "" to digitsOnly
    }

    val maskedLocal = if (localDigits.length == 10) {
        "${localDigits.take(3)}xxxx${localDigits.takeLast(3)}"
    } else {
        "${localDigits.take(2)}xxxx${localDigits.takeLast(2)}"
    }
    return if (countryCode.isNotBlank()) "$countryCode-$maskedLocal" else maskedLocal
}

internal fun parseDateToCalendar(rawDate: String): Calendar {
    val fallback = Calendar.getInstance().apply {
        set(1995, Calendar.JANUARY, 1)
    }
    val cleaned = rawDate.trim()
    if (cleaned.isBlank()) return fallback

    val patterns = listOf("dd-MMMM-yyyy", "dd-MMM-yyyy", "dd/MM/yyyy", "yyyy-MM-dd", "dd-MM-yyyy")
    for (pattern in patterns) {
        try {
            val parsed = SimpleDateFormat(pattern, Locale.ENGLISH).apply { isLenient = false }.parse(cleaned)
            if (parsed != null) {
                return Calendar.getInstance().apply { time = parsed }
            }
        } catch (_: Exception) {
            // Try next format
        }
    }
    return fallback
}

internal fun parseTimeToHourMinute(rawTime: String): Pair<Int, Int> {
    val cleaned = rawTime.trim()
    if (cleaned.isBlank()) return 9 to 0

    val patterns = listOf("hh:mm a", "h:mm a", "HH:mm", "H:mm")
    for (pattern in patterns) {
        try {
            val parsed = SimpleDateFormat(pattern, Locale.ENGLISH).apply { isLenient = false }.parse(cleaned)
            if (parsed != null) {
                val cal = Calendar.getInstance().apply { time = parsed }
                return cal.get(Calendar.HOUR_OF_DAY) to cal.get(Calendar.MINUTE)
            }
        } catch (_: Exception) {
            // Try next format
        }
    }
    return 9 to 0
}

private fun readExifTransformMatrix(context: Context, uri: Uri): Matrix? {
    val orientation = try {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            ExifInterface(stream).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        } ?: ExifInterface.ORIENTATION_NORMAL
    } catch (_: Exception) {
        ExifInterface.ORIENTATION_NORMAL
    }

    val matrix = Matrix()
    when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
        ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
        ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
        ExifInterface.ORIENTATION_TRANSPOSE -> {
            matrix.postRotate(90f)
            matrix.preScale(-1f, 1f)
        }
        ExifInterface.ORIENTATION_TRANSVERSE -> {
            matrix.postRotate(270f)
            matrix.preScale(-1f, 1f)
        }
        else -> return null
    }
    return matrix
}

internal fun compressUriToJpegBytes(context: Context, uri: Uri): ByteArray? {
    val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, boundsOptions)
    }
    if (boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0) return null

    val maxDim = 1024
    var sampleSize = 1
    while (boundsOptions.outWidth / sampleSize > maxDim * 2 || boundsOptions.outHeight / sampleSize > maxDim * 2) {
        sampleSize *= 2
    }

    val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, decodeOptions)
    } ?: return null

    var finalBitmap: Bitmap? = null
    return try {
        val scale = minOf(
            1f,
            maxDim.toFloat() / maxOf(decoded.width, decoded.height).toFloat()
        )
        val exifMatrix = readExifTransformMatrix(context, uri)
        finalBitmap = if (scale < 1f || exifMatrix != null) {
            val transform = Matrix().apply {
                if (scale < 1f) {
                    postScale(scale, scale)
                }
                if (exifMatrix != null) {
                    postConcat(exifMatrix)
                }
            }
            Bitmap.createBitmap(
                decoded,
                0,
                0,
                decoded.width,
                decoded.height,
                transform,
                true
            )
        } else {
            decoded
        }

        val output = ByteArrayOutputStream()
        finalBitmap.compress(Bitmap.CompressFormat.JPEG, 85, output)
        output.toByteArray()
    } finally {
        if (finalBitmap != null && finalBitmap !== decoded && !finalBitmap.isRecycled) {
            finalBitmap.recycle()
        }
        if (!decoded.isRecycled) {
            decoded.recycle()
        }
    }
}
