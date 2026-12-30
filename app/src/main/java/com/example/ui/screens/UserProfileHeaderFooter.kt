package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ui.components.devShimmerBrush
import com.example.ui.theme.LocalDarkTheme

@Composable
internal fun EditProfileTopBar(
    title: String,
    backCd: String,
    settingsCd: String,
    onBackClick: (() -> Unit)?,
    onOpenSettings: (() -> Unit)?
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        color = colors.background,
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
                            contentDescription = backCd,
                            tint = colors.onSurface
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(16.dp))
                }

                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = colors.onSurface,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                        .semantics { heading() }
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
                            contentDescription = settingsCd,
                            tint = colors.onSurface
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(12.dp))
                }
            }
            HorizontalDivider(color = colors.outline, thickness = 1.dp)
        }
    }
}

@Composable
internal fun EditProfileBottomBar(
    isSubmitEnabled: Boolean,
    isSaving: Boolean,
    savingLabel: String,
    submitLabel: String,
    submitContainerColor: Color,
    submitInteractionSource: MutableInteractionSource,
    onSubmitClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        color = colors.background,
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
        ) {
            HorizontalDivider(color = colors.outline, thickness = 1.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Button(
                    onClick = onSubmitClick,
                    enabled = isSubmitEnabled,
                    interactionSource = submitInteractionSource,
                    shape = RoundedCornerShape(15.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = submitContainerColor,
                        contentColor = colors.onPrimary,
                        disabledContainerColor = colors.surfaceContainerHigh,
                        disabledContentColor = colors.onSurfaceVariant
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
                            color = colors.onPrimary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = savingLabel,
                            style = MaterialTheme.typography.labelLarge
                        )
                    } else {
                        Text(
                            text = submitLabel,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun EditProfileAvatarHeader(
    avatarUrl: String,
    presetAvatarRes: Int?,
    maskedPhone: String,
    isUploadingAvatar: Boolean,
    avatarCd: String,
    uploadCd: String,
    onAvatarUploadClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val isDark = LocalDarkTheme.current
    val cardBg = if (isDark) colors.surfaceContainerLow else colors.surfaceContainerLowest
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
                color = colors.primaryContainer,
                border = BorderStroke(
                    width = 1.5.dp,
                    color = if (avatarUrl.isNotBlank() || presetAvatarRes != null) colors.primary else colors.outline
                ),
                shadowElevation = 0.dp,
                modifier = Modifier
                    .size(92.dp)
                    .clip(CircleShape)
                    .clickable(
                        enabled = !isUploadingAvatar,
                        role = Role.Button,
                        onClickLabel = uploadCd,
                        onClick = onAvatarUploadClick
                    )
                    .testTag("profile_avatar_image")
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    when {
                        avatarUrl.isNotBlank() -> {
                            AsyncImage(
                                model = avatarUrl,
                                contentDescription = avatarCd,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                            )
                        }

                        presetAvatarRes != null -> {
                            Image(
                                painter = painterResource(id = presetAvatarRes),
                                contentDescription = avatarCd,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                            )
                        }

                        else -> {
                            Icon(
                                imageVector = Icons.Outlined.Person,
                                contentDescription = avatarCd,
                                tint = colors.onPrimaryContainer,
                                modifier = Modifier.size(40.dp)
                            )
                        }
                    }

                    if (isUploadingAvatar) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(devShimmerBrush()),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                color = colors.primary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(
                        enabled = !isUploadingAvatar,
                        role = Role.Button,
                        onClickLabel = uploadCd,
                        onClick = onAvatarUploadClick
                    )
                    .testTag("profile_avatar_upload_button"),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = cardBg,
                    border = BorderStroke(1.dp, colors.outline),
                    shadowElevation = 0.dp,
                    modifier = Modifier.size(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.CloudUpload,
                            contentDescription = uploadCd,
                            tint = colors.primary,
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
                    fontWeight = FontWeight.Medium
                ),
                color = colors.onSurfaceVariant,
                modifier = Modifier.testTag("profile_masked_phone")
            )
        }
    }
}
