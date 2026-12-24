package com.example.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.SadhakAvatar
import com.example.ui.models.SadhakItem
import com.example.ui.theme.LocalDarkTheme
import com.example.ui.theme.online
import com.example.utils.localizedString

@Composable
internal fun ChatRoomTopBar(
    sadhak: SadhakItem,
    isHindi: Boolean,
    isSadhakTyping: Boolean,
    isSessionActive: Boolean,
    hasConnectionError: Boolean,
    onBackClick: () -> Unit,
    onCallClick: () -> Unit,
    onMenuClick: () -> Unit
) {
    val context = LocalContext.current
    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val headerBrush = if (isDark) {
        Brush.horizontalGradient(listOf(colorScheme.surfaceContainerHighest, colorScheme.surfaceContainerHigh))
    } else {
        Brush.horizontalGradient(listOf(colorScheme.primary, colorScheme.secondary))
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(headerBrush)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBackClick,
                modifier = Modifier.testTag("chat_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = context.localizedString(R.string.profile_back_cd, isHindi),
                    tint = Color.White
                )
            }

            SadhakAvatar(
                sadhak = sadhak,
                isHindi = isHindi,
                size = 42.dp,
                borderColor = colorScheme.onPrimary.copy(alpha = 0.75f),
                borderWidth = 1.5.dp,
                backgroundColor = colorScheme.primaryContainer,
                initialTextColor = colorScheme.onPrimaryContainer,
                initialFontSize = 17.sp,
                showOnlineBadge = false
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isHindi) sadhak.nameHi.ifBlank { sadhak.nameEn } else sadhak.nameEn.ifBlank { sadhak.nameHi },
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isSessionActive -> MaterialTheme.colorScheme.online
                                    hasConnectionError -> MaterialTheme.colorScheme.error
                                    else -> colorScheme.primaryContainer
                                }
                            )
                    )
                    Text(
                        text = when {
                            isSadhakTyping -> context.localizedString(R.string.chat_status_typing, isHindi)
                            isSessionActive -> context.localizedString(R.string.chat_status_connected, isHindi)
                            hasConnectionError -> context.localizedString(R.string.chat_status_not_connected, isHindi)
                            else -> context.localizedString(R.string.chat_status_connecting, isHindi)
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = Color.White.copy(alpha = 0.85f)
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(
                onClick = onCallClick,
                modifier = Modifier.testTag("chat_call_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Phone,
                    contentDescription = context.localizedString(R.string.chat_audio_call_cd, isHindi),
                    tint = Color.White,
                    modifier = Modifier.size(21.dp)
                )
            }

            IconButton(
                onClick = onMenuClick,
                modifier = Modifier.testTag("chat_menu_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.MoreVert,
                    contentDescription = context.localizedString(R.string.chat_menu_cd, isHindi),
                    tint = Color.White,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
    }
}

@Composable
internal fun ChatComposerBar(
    inputMessage: String,
    isSending: Boolean,
    isHindi: Boolean,
    quickQuestions: List<String>,
    onInputChange: (String) -> Unit,
    onQuickQuestionClick: (String) -> Unit,
    onShareBirthDetails: () -> Unit,
    onSendClick: () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val canSend = inputMessage.isNotBlank() && !isSending

    Surface(
        color = colorScheme.surface,
        shadowElevation = 6.dp,
        modifier = Modifier
            .navigationBarsPadding()
            .imePadding()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.65f))
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 10.dp)
                ) {
                    items(quickQuestions, key = { it }) { q ->
                        Surface(
                            shape = CircleShape,
                            color = colorScheme.primaryContainer.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.24f)),
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .clip(CircleShape)
                                .clickable(enabled = !isSending) { onQuickQuestionClick(q) }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = q,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = colorScheme.primary,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, colorScheme.outlineVariant),
                        modifier = Modifier.size(48.dp)
                    ) {
                        IconButton(
                            onClick = onShareBirthDetails,
                            enabled = !isSending,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("chat_share_birth_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = context.localizedString(R.string.chat_share_birth_cd, isHindi),
                                tint = colorScheme.primary,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = inputMessage,
                        onValueChange = onInputChange,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .testTag("chat_input_field"),
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = colorScheme.onSurface
                        ),
                        placeholder = {
                            Text(
                                text = context.localizedString(R.string.chat_input_placeholder, isHindi),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = colorScheme.onSurfaceVariant
                                )
                            )
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { if (canSend) onSendClick() }),
                        maxLines = 4,
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colorScheme.primary,
                            unfocusedBorderColor = colorScheme.outlineVariant,
                            focusedContainerColor = colorScheme.surfaceContainerLow,
                            unfocusedContainerColor = colorScheme.surfaceContainerLow
                        )
                    )

                    Surface(
                        shape = CircleShape,
                        color = if (canSend) colorScheme.primary else colorScheme.surfaceVariant,
                        modifier = Modifier.size(48.dp)
                    ) {
                        IconButton(
                            onClick = onSendClick,
                            enabled = canSend,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("chat_send_button")
                        ) {
                            if (isSending) {
                                CircularProgressIndicator(
                                    color = colorScheme.primary,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = context.localizedString(R.string.cd_send, isHindi),
                                    tint = if (canSend) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ChatMessageBubble(
    msg: ChatMessage,
    isHindi: Boolean
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val isDark = LocalDarkTheme.current

    if (msg.isSpecialCard) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = colorScheme.tertiaryContainer,
            border = BorderStroke(1.dp, colorScheme.tertiary.copy(alpha = 0.55f)),
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colorScheme.tertiary.copy(alpha = 0.22f),
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_spiritual_lotus),
                                contentDescription = null,
                                tint = colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Text(
                        text = msg.cardTitle?.takeIf { it.isNotBlank() }
                            ?: context.localizedString(R.string.chat_default_special_card_title, isHindi),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = colorScheme.onTertiaryContainer
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = msg.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onTertiaryContainer
                )
            }
        }
        return
    }

    val isUser = msg.isFromUser
    val bubbleShape = RoundedCornerShape(
        topStart = 20.dp,
        topEnd = 20.dp,
        bottomStart = if (isUser) 20.dp else 6.dp,
        bottomEnd = if (isUser) 6.dp else 20.dp
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 304.dp)
                .shadow(if (isUser) 2.dp else 1.dp, bubbleShape)
                .clip(bubbleShape)
                .then(
                    if (isUser) {
                        Modifier.background(
                            Brush.linearGradient(
                                if (isDark) listOf(colorScheme.primary, colorScheme.secondary)
                                else listOf(colorScheme.primary, colorScheme.secondary)
                            )
                        )
                    } else {
                        Modifier
                            .background(colorScheme.surfaceContainerLow)
                            .border(1.dp, colorScheme.outlineVariant, bubbleShape)
                    }
                )
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                if (!isUser) {
                    Text(
                        text = msg.senderName,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.primary
                        )
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                }

                Text(
                    text = msg.text,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = if (isUser) Color.White else colorScheme.onSurface
                    )
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.align(Alignment.End),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = msg.formattedTime,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (isUser) Color.White.copy(alpha = 0.8f) else colorScheme.onSurfaceVariant
                        )
                    )
                    if (isUser) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Filled.DoneAll,
                            contentDescription = context.localizedString(R.string.chat_read_cd, isHindi),
                            tint = Color.White.copy(alpha = 0.88f),
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun ChatTypingBubble(
    sadhakName: String,
    isHindi: Boolean
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val transition = rememberInfiniteTransition(label = "chat_typing_dots")
    val dot1 by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse),
        label = "dot1"
    )
    val dot2 by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse),
        label = "dot2"
    )

    Surface(
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomEnd = 20.dp, bottomStart = 6.dp),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outlineVariant),
        modifier = Modifier.padding(start = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(dot1, dot2, dot1).forEach { alpha ->
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .alpha(alpha)
                            .clip(CircleShape)
                            .background(colorScheme.primary)
                    )
                }
            }
            Text(
                text = context.localizedString(R.string.chat_sadhak_typing_bubble, isHindi, sadhakName),
                style = MaterialTheme.typography.bodySmall.copy(
                    color = colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium
                )
            )
        }
    }
}

@Composable
internal fun ChatEmptyNoticeCard(
    sadhakName: String,
    isActive: Boolean,
    isHindi: Boolean
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = colorScheme.primaryContainer.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_spiritual_lotus),
                contentDescription = null,
                tint = colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = context.localizedString(
                    if (isActive) R.string.chat_empty_connected else R.string.chat_empty_pending,
                    isHindi,
                    sadhakName
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
internal fun ChatMessagesErrorCard(
    isHindi: Boolean,
    onRetry: () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colorScheme.errorContainer,
        border = BorderStroke(1.dp, colorScheme.error.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("chat_messages_error_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = context.localizedString(R.string.chat_messages_load_error, isHindi),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colorScheme.onErrorContainer,
                textAlign = TextAlign.Center
            )
            Button(
                onClick = onRetry,
                shape = RoundedCornerShape(15.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colorScheme.error,
                    contentColor = colorScheme.onError
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("chat_messages_retry_button")
            ) {
                Text(
                    text = context.localizedString(R.string.settings_retry, isHindi),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}
