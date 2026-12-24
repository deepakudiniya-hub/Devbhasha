package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.ui.models.ALL_AVATAR_OPTIONS
import com.example.ui.models.PublicDreamItem
import com.example.ui.models.SadhakCommentSnippet
import com.example.ui.models.getAvatarById
import com.example.ui.theme.LocalDarkTheme
import com.example.ui.theme.online
import com.example.utils.localizedString
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Reusable circular avatar for Community Dream authors & commenters.
 */
@Composable
fun CommunityAuthorAvatar(
    name: String,
    avatarId: String,
    photoUrl: String,
    size: Dp,
    isHindi: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val safeName = name.trim()
        .takeIf { it.isNotBlank() && !it.equals("Anonymous", ignoreCase = true) }
        ?: context.localizedString(R.string.dream_seeker_default, isHindi)
    val initial = safeName.take(1).uppercase(Locale.getDefault())
    val safePhotoUrl = photoUrl.trim().takeIf { it.startsWith("https://") && it.length <= 1024 }
    val preset = remember(avatarId) {
        val trimmed = avatarId.trim()
        if (trimmed.isNotEmpty() && ALL_AVATAR_OPTIONS.any { it.id == trimmed }) {
            getAvatarById(trimmed)
        } else {
            null
        }
    }
    val initialTextStyle = if (size <= 30.dp) {
        MaterialTheme.typography.labelMedium
    } else {
        MaterialTheme.typography.titleMedium
    }

    @Composable
    fun InitialFallback() {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initial,
                style = initialTextStyle.copy(fontWeight = FontWeight.Bold),
                color = colorScheme.primary
            )
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .border(1.dp, colorScheme.primary.copy(alpha = 0.25f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        when {
            safePhotoUrl != null -> {
                SubcomposeAsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(safePhotoUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = context.localizedString(R.string.dream_author_avatar_cd, isHindi, safeName),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape),
                    loading = { InitialFallback() },
                    error = { InitialFallback() }
                )
            }
            preset != null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = preset.drawableRes),
                        contentDescription = context.localizedString(R.string.dream_author_avatar_cd, isHindi, safeName),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                    )
                }
            }
            else -> InitialFallback()
        }
    }
}

@Composable
fun ShareDreamSheetContent(
    seekerName: String,
    isPosting: Boolean,
    isHindi: Boolean,
    onShareDream: (text: String, isAnonymous: Boolean, onSuccess: () -> Unit) -> Unit,
    onAskSadhakPrivate: (text: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var dreamInput by remember { mutableStateOf("") }
    var isAnonymous by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val colorScheme = MaterialTheme.colorScheme

    val resolvedName = if (isAnonymous) {
        context.localizedString(R.string.dream_anonymous_author, isHindi)
    } else {
        seekerName.trim()
            .takeIf { it.isNotBlank() && !it.equals("Anonymous", ignoreCase = true) }
            ?: context.localizedString(R.string.dream_seeker_default, isHindi)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 24.dp)
            .padding(bottom = 24.dp)
            .testTag("post_dream_input_sheet")
    ) {
        Text(
            text = context.localizedString(R.string.dream_share_title, isHindi),
            style = MaterialTheme.typography.headlineSmall,
            color = colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = context.localizedString(R.string.dream_share_subtitle, isHindi, resolvedName),
            style = MaterialTheme.typography.bodySmall,
            color = colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(enabled = !isPosting) { isAnonymous = !isAnonymous },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = context.localizedString(R.string.dream_post_anonymously, isHindi),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = colorScheme.onSurface
            )
            Switch(
                checked = isAnonymous,
                onCheckedChange = { isAnonymous = it },
                enabled = !isPosting,
                modifier = Modifier.testTag("dream_anonymous_switch")
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = dreamInput,
            onValueChange = { dreamInput = it },
            enabled = !isPosting,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("dream_text_input"),
            placeholder = {
                Text(
                    text = context.localizedString(R.string.dream_composer_hint, isHindi),
                    style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                    color = colorScheme.onSurfaceVariant
                )
            },
            minLines = 4,
            maxLines = 6,
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colorScheme.primary,
                unfocusedBorderColor = colorScheme.outlineVariant,
                focusedContainerColor = colorScheme.background,
                unfocusedContainerColor = colorScheme.background,
                focusedTextColor = colorScheme.onSurface,
                unfocusedTextColor = colorScheme.onSurface
            )
        )

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = {
                focusManager.clearFocus()
                val textToPost = dreamInput
                onShareDream(textToPost, isAnonymous) {
                    dreamInput = ""
                    isAnonymous = false
                }
            },
            enabled = !isPosting && dreamInput.isNotBlank(),
            shape = RoundedCornerShape(15.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = colorScheme.primary,
                contentColor = colorScheme.onPrimary,
                disabledContainerColor = colorScheme.primary.copy(alpha = 0.4f),
                disabledContentColor = colorScheme.onPrimary.copy(alpha = 0.85f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .testTag("post_dream_button")
        ) {
            if (isPosting) {
                CircularProgressIndicator(
                    color = colorScheme.onPrimary,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = context.localizedString(R.string.dream_sharing_progress, isHindi),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
            } else {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = context.localizedString(R.string.dream_post_as_cta, isHindi, resolvedName),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            TextButton(
                onClick = {
                    focusManager.clearFocus()
                    onAskSadhakPrivate(dreamInput)
                },
                enabled = !isPosting,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("ask_sadhak_private_link")
            ) {
                Text(
                    text = context.localizedString(R.string.dream_private_poocha_link, isHindi),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = colorScheme.primary
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = colorScheme.primary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
fun DreamConsultationCard(
    dream: PublicDreamItem,
    isSaved: Boolean = false,
    isOwner: Boolean = false,
    isHindi: Boolean = false,
    onCardClick: () -> Unit = {},
    onPranamClick: () -> Unit,
    onDiscussClick: () -> Unit,
    onSaveClick: () -> Unit = {},
    onShareClick: () -> Unit = {},
    onConsultClick: () -> Unit,
    onDeleteClick: () -> Unit = {},
    onReportClick: () -> Unit = {},
    onBlockClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var menuExpanded by remember { mutableStateOf(false) }
    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme

    val displayAuthor = if (dream.isAnonymous) {
        context.localizedString(R.string.dream_anonymous_author, isHindi)
    } else {
        dream.authorName.trim()
            .takeIf { it.isNotBlank() && !it.equals("Anonymous", ignoreCase = true) }
            ?: context.localizedString(R.string.dream_seeker_default, isHindi)
    }
    val timeLabel = formatDreamRelativeTime(dream.timestamp, isHindi = isHindi)
    val metaLine = if (!dream.isAnonymous && dream.authorCity.isNotBlank()) "${dream.authorCity} · $timeLabel" else timeLabel

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outlineVariant),
        shadowElevation = if (isDark) 0.dp else 1.5.dp,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onCardClick)
            .testTag("dream_card_${dream.dreamId}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!dream.isAnonymous) {
                    CommunityAuthorAvatar(
                        name = displayAuthor,
                        avatarId = dream.authorAvatarId,
                        photoUrl = dream.authorPhotoUrl,
                        size = 40.dp,
                        isHindi = isHindi
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayAuthor,
                        style = MaterialTheme.typography.titleMedium,
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = metaLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                val hasDrishti = dream.topSadhakComment != null
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (hasDrishti) colorScheme.secondaryContainer else colorScheme.surfaceVariant
                ) {
                    Text(
                        text = if (hasDrishti) {
                            if (isHindi) "दृष्टि प्राप्त" else "Drishti Added"
                        } else {
                            if (isHindi) "दृष्टि प्रतीक्षित" else "Awaiting Drishti"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (hasDrishti) colorScheme.onSecondaryContainer else colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("dream_menu_button_${dream.dreamId}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreHoriz,
                            contentDescription = context.localizedString(R.string.dream_options_cd, isHindi),
                            tint = colorScheme.onSurfaceVariant
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = colorScheme.surfaceContainerLow
                    ) {
                        if (isOwner) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = context.localizedString(R.string.dream_menu_delete, isHindi),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colorScheme.error
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onDeleteClick()
                                },
                                modifier = Modifier.testTag("dream_delete_button_${dream.dreamId}")
                            )
                        } else {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = context.localizedString(R.string.dream_menu_report, isHindi),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colorScheme.error
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onReportClick()
                                },
                                modifier = Modifier.testTag("dream_report_button_${dream.dreamId}")
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = context.localizedString(R.string.dream_menu_block, isHindi),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colorScheme.onSurface
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onBlockClick()
                                },
                                modifier = Modifier.testTag("dream_block_button_${dream.dreamId}")
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = dream.dreamText,
                style = MaterialTheme.typography.bodyLarge,
                color = colorScheme.onSurface
            )

            if (dream.topSadhakComment != null) {
                Spacer(modifier = Modifier.height(14.dp))
                VerifiedSadhakDrishtiInset(
                    sadhakComment = dream.topSadhakComment,
                    showDeepLink = false,
                    isHindi = isHindi,
                    onDeepConsultClick = onConsultClick
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .clickable(onClick = onPranamClick)
                            .padding(horizontal = 10.dp)
                            .testTag("pranam_button_${dream.dreamId}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.VolunteerActivism,
                                contentDescription = context.localizedString(R.string.dream_pranam_cd, isHindi),
                                tint = if (dream.isLikedByMe) colorScheme.primary else colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = context.localizedString(R.string.dream_pranam_count, isHindi, dream.likeCount),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (dream.isLikedByMe) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (dream.isLikedByMe) colorScheme.primary else colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .clickable(onClick = onDiscussClick)
                            .padding(horizontal = 10.dp)
                            .testTag("discuss_button_${dream.dreamId}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.ChatBubbleOutline,
                                contentDescription = context.localizedString(R.string.dream_discuss_cd, isHindi),
                                tint = colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${dream.commentCount}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                color = colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onShareClick,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("share_dream_button_${dream.dreamId}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = context.localizedString(R.string.dream_share_cd, isHindi),
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(
                        onClick = onSaveClick,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("save_dream_button_${dream.dreamId}")
                    ) {
                        Icon(
                            imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = context.localizedString(
                                if (isSaved) R.string.dream_remove_saved_cd else R.string.dream_save_cd,
                                isHindi
                            ),
                            tint = if (isSaved) colorScheme.primary else colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}
