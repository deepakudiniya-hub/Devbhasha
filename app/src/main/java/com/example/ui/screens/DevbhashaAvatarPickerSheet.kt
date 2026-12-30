package com.example.ui.screens

import com.example.ui.components.DevSheetDragHandle

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.models.ALL_AVATAR_OPTIONS
import com.example.utils.HapticFeedbackHelper
import com.example.utils.UserSession
import com.example.utils.localizedString

/**
 * Devbhasha Profile Avatar Picker Bottom Sheet
 * 3-column grid of the monogram default + 15 sacred avatars with a primary save button.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DevbhashaAvatarPickerSheet(
    currentAvatarId: String,
    onDismiss: () -> Unit,
    onAvatarSelected: (String) -> Unit,
    isHindi: Boolean = UserSession(LocalContext.current).isHindi(),
    userInitial: String = "S"
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    var selectedId by remember(currentAvatarId) {
        mutableStateOf(if (currentAvatarId.startsWith("avatar_")) currentAvatarId else "")
    }
    val haptic = LocalHapticFeedback.current
    val displayInitial = userInitial.trim().take(1).uppercase().ifBlank { "S" }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colorScheme.background,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { DevSheetDragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = context.localizedString(R.string.avatar_picker_title, isHindi),
                    style = MaterialTheme.typography.titleLarge,
                    color = colorScheme.onSurface,
                    modifier = Modifier.semantics { heading() }
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("avatar_picker_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = context.localizedString(R.string.settings_close, isHindi),
                        tint = colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = context.localizedString(R.string.avatar_picker_subtitle, isHindi),
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(14.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(vertical = 6.dp)
            ) {
                item(key = "avatar_picker_monogram") {
                    val isSelected = selectedId.isBlank()
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .semantics { selected = isSelected }
                                .clickable(role = Role.Button) {
                                    HapticFeedbackHelper.playClick(haptic)
                                    selectedId = ""
                                }
                                .testTag("avatar_option_monogram")
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = colorScheme.primaryContainer,
                                border = BorderStroke(
                                    width = if (isSelected) 3.dp else 1.dp,
                                    color = if (isSelected) colorScheme.primary else colorScheme.outline
                                ),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    Text(
                                        text = displayInitial,
                                        style = MaterialTheme.typography.headlineMedium.copy(
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = colorScheme.onPrimaryContainer
                                    )
                                }
                            }

                            if (isSelected) {
                                AvatarSelectedBadge(
                                    contentDescription = context.localizedString(R.string.avatar_selected_cd, isHindi),
                                    modifier = Modifier.align(Alignment.BottomEnd)
                                )
                            }
                        }
                    }
                }

                items(ALL_AVATAR_OPTIONS, key = { it.id }) { avatar ->
                    val isSelected = avatar.id == selectedId
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .semantics { selected = isSelected }
                                .clickable(role = Role.Button) {
                                    HapticFeedbackHelper.playClick(haptic)
                                    selectedId = avatar.id
                                }
                                .testTag("avatar_option_${avatar.id}")
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = avatar.bgColor,
                                border = BorderStroke(
                                    width = if (isSelected) 3.dp else 1.dp,
                                    color = if (isSelected) colorScheme.primary else colorScheme.outline
                                ),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Image(
                                    painter = painterResource(id = avatar.drawableRes),
                                    contentDescription = if (isHindi) avatar.nameHi else avatar.nameEn,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                )
                            }

                            if (isSelected) {
                                AvatarSelectedBadge(
                                    contentDescription = context.localizedString(R.string.avatar_selected_cd, isHindi),
                                    modifier = Modifier.align(Alignment.BottomEnd)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = {
                    HapticFeedbackHelper.playSuccess(haptic)
                    onAvatarSelected(selectedId)
                    onDismiss()
                },
                shape = RoundedCornerShape(15.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colorScheme.primary,
                    contentColor = colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("avatar_picker_save_button")
            ) {
                Text(
                    text = context.localizedString(R.string.avatar_picker_save_button, isHindi),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }
    }
}

@Composable
private fun AvatarSelectedBadge(
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = CircleShape,
        color = colorScheme.primary,
        border = BorderStroke(1.5.dp, colorScheme.background),
        modifier = modifier.size(24.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = contentDescription,
                tint = colorScheme.onPrimary,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}
