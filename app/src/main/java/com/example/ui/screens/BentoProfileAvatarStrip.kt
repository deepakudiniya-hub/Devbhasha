package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.models.ALL_AVATAR_OPTIONS
import com.example.ui.theme.LocalDarkTheme
import com.example.utils.HapticFeedbackHelper
import com.example.utils.UserSession
import com.example.utils.localizedString

@Composable
internal fun ProfileAvatarQuickStrip(
    isHi: Boolean,
    cleanInitial: String,
    hasSelectedAvatar: Boolean,
    currentAvatarId: String,
    userSession: UserSession,
    onSeeAllClick: () -> Unit,
    onAvatarUpdated: (String, String) -> Unit,
    onUnauthenticatedClick: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val colorScheme = MaterialTheme.colorScheme
    val isDark = LocalDarkTheme.current
    val cardBg = if (isDark) colorScheme.surfaceContainerLow else colorScheme.surfaceContainerLowest

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cardBg,
        border = BorderStroke(1.dp, colorScheme.outline),
        shadowElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = context.localizedString(R.string.profile_sheet_choose_avatar, isHi),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = colorScheme.onSurface
                    )
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(role = Role.Button) {
                            HapticFeedbackHelper.playClick(haptic)
                            onSeeAllClick()
                        }
                        .padding(horizontal = 8.dp)
                        .testTag("profile_avatar_see_all")
                ) {
                    Text(
                        text = context.localizedString(R.string.profile_sheet_see_all, isHi),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = colorScheme.primary
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item(key = "avatar_monogram_default") {
                    val isMonogramSelected = !hasSelectedAvatar
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .semantics { selected = isMonogramSelected }
                            .clickable(role = Role.Button) {
                                HapticFeedbackHelper.playClick(haptic)
                                if (userSession.setAvatarId("")) {
                                    onAvatarUpdated(
                                        "",
                                        context.localizedString(R.string.profile_sheet_using_initials, isHi)
                                    )
                                } else {
                                    onUnauthenticatedClick()
                                }
                            }
                            .testTag("profile_avatar_monogram")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = colorScheme.primaryContainer,
                            border = BorderStroke(
                                width = if (isMonogramSelected) 2.5.dp else 1.dp,
                                color = if (isMonogramSelected) colorScheme.primary else colorScheme.outline
                            ),
                            modifier = Modifier.size(46.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                Text(
                                    text = cleanInitial,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = colorScheme.onPrimaryContainer
                                    )
                                )
                            }
                        }
                        if (isMonogramSelected) {
                            Surface(
                                shape = CircleShape,
                                color = colorScheme.primary,
                                border = BorderStroke(1.5.dp, cardBg),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(16.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = context.localizedString(R.string.profile_sheet_selected_cd, isHi),
                                        tint = colorScheme.onPrimary,
                                        modifier = Modifier.size(10.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                items(ALL_AVATAR_OPTIONS, key = { it.id }) { opt ->
                    val isSelected = hasSelectedAvatar && (opt.id == currentAvatarId)
                    val optDescription = if (isHi) opt.nameHi else opt.nameEn
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .semantics { selected = isSelected }
                            .clickable(role = Role.Button) {
                                HapticFeedbackHelper.playClick(haptic)
                                if (userSession.setAvatarId(opt.id)) {
                                    onAvatarUpdated(
                                        opt.id,
                                        context.localizedString(R.string.profile_sheet_avatar_updated, isHi)
                                    )
                                } else {
                                    onUnauthenticatedClick()
                                }
                            }
                            .testTag("profile_avatar_${opt.id}")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = opt.bgColor,
                            border = BorderStroke(
                                width = if (isSelected) 2.5.dp else 1.dp,
                                color = if (isSelected) colorScheme.primary else colorScheme.outline
                            ),
                            modifier = Modifier.size(46.dp)
                        ) {
                            Image(
                                painter = painterResource(id = opt.drawableRes),
                                contentDescription = optDescription,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                            )
                        }
                        if (isSelected) {
                            Surface(
                                shape = CircleShape,
                                color = colorScheme.primary,
                                border = BorderStroke(1.5.dp, cardBg),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(16.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = context.localizedString(R.string.profile_sheet_selected_cd, isHi),
                                        tint = colorScheme.onPrimary,
                                        modifier = Modifier.size(10.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
