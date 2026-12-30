package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.models.AvatarOption
import com.example.ui.theme.DeepSaffron
import com.example.ui.theme.LocalDarkTheme
import com.example.ui.theme.OnPrimaryLight
import com.example.utils.localizedString

@Composable
internal fun ProfileHeaderRow(
    cleanDisplayName: String,
    cleanInitial: String,
    profileSubtitle: String,
    hasSelectedAvatar: Boolean,
    avatar: AvatarOption,
    isHi: Boolean,
    showEditBadge: Boolean = true,
    onAvatarClick: () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme

    val isDark = LocalDarkTheme.current
    val badgeBg = if (isDark) DeepSaffron else colorScheme.primary
    val badgeFg = if (isDark) OnPrimaryLight else colorScheme.onPrimary

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .size(62.dp)
                .clip(CircleShape)
                .clickable(
                    role = Role.Button,
                    onClickLabel = context.localizedString(R.string.profile_sheet_edit_avatar_cd, isHi),
                    onClick = onAvatarClick
                )
                .testTag("profile_header_avatar_button"),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = CircleShape,
                color = if (hasSelectedAvatar) avatar.bgColor else colorScheme.primaryContainer,
                border = BorderStroke(1.5.dp, colorScheme.primary),
                shadowElevation = 0.dp,
                modifier = Modifier.size(56.dp)
            ) {
                if (hasSelectedAvatar) {
                    Image(
                        painter = painterResource(id = avatar.drawableRes),
                        contentDescription = if (isHi) avatar.nameHi else avatar.nameEn,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                    )
                } else {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Text(
                            text = cleanInitial,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.onPrimaryContainer
                            )
                        )
                    }
                }
            }
            if (showEditBadge) {
                Surface(
                    shape = CircleShape,
                    color = badgeBg,
                    border = BorderStroke(1.5.dp, colorScheme.background),
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(22.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = context.localizedString(R.string.profile_sheet_edit_avatar_cd, isHi),
                            tint = badgeFg,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = cleanDisplayName,
                    style = MaterialTheme.typography.titleLarge.copy(
                        color = colorScheme.onBackground
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() }
                )
            }
            Text(
                text = profileSubtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = colorScheme.onSurfaceVariant
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("profile_sheet_subtitle")
            )
        }
    }
}

@Composable
internal fun ProfileStatBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    badgeContainerColor: Color? = null,
    badgeContentColor: Color? = null,
    actionHint: String? = null,
    actionHintTestTag: String? = null,
    onClick: (() -> Unit)? = null
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = LocalDarkTheme.current
    val cardBg = if (isDark) colorScheme.surfaceContainerLow else colorScheme.surfaceContainerLowest
    val isBadgeValue = badgeContainerColor != null && badgeContentColor != null
    val pillBg = if (isDark) DeepSaffron else colorScheme.primary
    val pillFg = if (isDark) OnPrimaryLight else colorScheme.onPrimary
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cardBg,
        border = BorderStroke(1.dp, colorScheme.outline),
        shadowElevation = 0.dp,
        modifier = modifier.then(
            if (onClick != null) {
                Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(role = Role.Button) { onClick() }
            } else {
                Modifier
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 12.dp, horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(6.dp))
            if (isBadgeValue) {
                Surface(
                    shape = CircleShape,
                    color = badgeContainerColor,
                    modifier = Modifier.padding(vertical = 2.dp)
                ) {
                    Text(
                        text = value,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = badgeContentColor
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            } else {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onSurface
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!actionHint.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = CircleShape,
                    color = pillBg,
                    modifier = if (actionHintTestTag != null) {
                        Modifier.testTag(actionHintTestTag)
                    } else {
                        Modifier
                    }
                ) {
                    Text(
                        text = actionHint,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = pillFg,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}

@Composable
internal fun ProfileMenuRow(
    icon: ImageVector,
    title: String,
    isDestructive: Boolean = false,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = LocalDarkTheme.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(role = Role.Button) { onClick() }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = if (isDestructive) colorScheme.errorContainer else colorScheme.primaryContainer.copy(alpha = if (isDark) 0.85f else 0.7f),
            modifier = Modifier.size(34.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isDestructive) colorScheme.onErrorContainer else colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(17.dp)
                )
            }
        }

        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontWeight = FontWeight.Medium,
                color = if (isDestructive) colorScheme.error else colorScheme.onSurface
            ),
            modifier = Modifier.weight(1f)
        )

        if (!isDestructive) {
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
