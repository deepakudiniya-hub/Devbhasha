package com.example.ui.screens

import android.content.res.Resources
import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.LocalDarkTheme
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
    val colors = MaterialTheme.colorScheme
    val isDark = LocalDarkTheme.current
    val cardBg = if (isDark) colors.surfaceContainerLow else colors.surfaceContainerLowest
    val submitContainerColor by animateColorAsState(
        targetValue = when {
            !isSubmitEnabled -> colors.surfaceContainerHigh
            isSubmitPressed -> colors.primary.copy(alpha = 0.85f)
            else -> colors.primary
        },
        animationSpec = tween(durationMillis = 150),
        label = "submit_btn_color"
    )

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            EditProfileTopBar(
                title = label(R.string.profile_title),
                backCd = label(R.string.profile_back_cd),
                settingsCd = label(R.string.profile_settings_cd),
                onBackClick = onBackClick,
                onOpenSettings = onOpenSettings
            )
        },
        bottomBar = {
            EditProfileBottomBar(
                isSubmitEnabled = isSubmitEnabled,
                isSaving = isSaving,
                savingLabel = label(R.string.profile_saving),
                submitLabel = label(R.string.profile_submit),
                submitContainerColor = submitContainerColor,
                submitInteractionSource = submitInteractionSource,
                onSubmitClick = onSubmitClick
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .padding(innerPadding)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                EditProfileAvatarHeader(
                    avatarUrl = avatarUrl,
                    presetAvatarRes = presetAvatarRes,
                    maskedPhone = maskedPhone,
                    isUploadingAvatar = isUploadingAvatar,
                    avatarCd = label(R.string.profile_avatar_cd),
                    uploadCd = label(R.string.profile_avatar_upload_cd),
                    onAvatarUploadClick = onAvatarUploadClick
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Section 1: Personal Details
                ProfileFormSectionCard(
                    title = label(R.string.profile_section_personal),
                    cardBg = cardBg
                ) {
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

                    Spacer(modifier = Modifier.height(14.dp))

                    // 2. Gender (horizontal radio row)
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = label(R.string.profile_label_gender),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Medium
                            ),
                            color = colors.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .selectableGroup(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                                            selectedColor = colors.primary,
                                            unselectedColor = colors.onSurfaceVariant
                                        )
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = label(option.labelRes),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Section 2: Birth Details
                ProfileFormSectionCard(
                    title = label(R.string.profile_section_birth),
                    cardBg = cardBg
                ) {
                    // 3. Date of Birth (read-only clickable row opening DatePickerDialog)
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

                    Spacer(modifier = Modifier.height(14.dp))

                    // 4. Time of Birth (read-only clickable row opening TimePickerDialog)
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

                    Spacer(modifier = Modifier.height(14.dp))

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
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Section 3: Location Details
                ProfileFormSectionCard(
                    title = label(R.string.profile_section_location),
                    cardBg = cardBg
                ) {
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

                    Spacer(modifier = Modifier.height(14.dp))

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

                    Spacer(modifier = Modifier.height(14.dp))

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
                }

                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun ProfileFormSectionCard(
    title: String,
    cardBg: androidx.compose.ui.graphics.Color,
    content: @Composable () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cardBg,
        border = BorderStroke(1.dp, colors.outline),
        shadowElevation = 0.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.SemiBold
                ),
                color = colors.primary,
                modifier = Modifier
                    .padding(bottom = 12.dp)
                    .semantics { heading() }
            )
            content()
        }
    }
}
