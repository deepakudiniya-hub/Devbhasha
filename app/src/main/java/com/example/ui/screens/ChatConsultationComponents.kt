package com.example.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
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
import com.example.utils.HapticFeedbackHelper
import com.example.utils.localizedString

@Composable
internal fun ChatRoomTopBar(
    sadhak: SadhakItem,
    isHindi: Boolean,
    isSadhakTyping: Boolean,
    isSessionActive: Boolean,
    hasConnectionError: Boolean,
    ratePerMin: Int = 0,
    onBackClick: () -> Unit,
    onCallClick: () -> Unit,
    onMenuClick: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val colorScheme = MaterialTheme.colorScheme
    val displayName = if (isHindi) sadhak.nameHi.ifBlank { sadhak.nameEn } else sadhak.nameEn.ifBlank { sadhak.nameHi }

    val pulseTransition = rememberInfiniteTransition(label = "chat_status_dot")
    val dotPulse by pulseTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(850),
            repeatMode = RepeatMode.Reverse
        ),
        label = "chat_status_dot_alpha"
    )

    val statusDotColor = when {
        isSessionActive -> colorScheme.online
        hasConnectionError -> colorScheme.error
        else -> colorScheme.primary
    }

    val statusText = when {
        isSadhakTyping -> context.localizedString(R.string.chat_status_typing, isHindi)
        isSessionActive -> context.localizedString(R.string.chat_status_connected, isHindi)
        hasConnectionError -> context.localizedString(R.string.chat_status_not_connected, isHindi)
        else -> context.localizedString(R.string.chat_status_connecting, isHindi)
    }

    Surface(
        color = colorScheme.background,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        HapticFeedbackHelper.playLightTap(haptic)
                        onBackClick()
                    },
                    modifier = Modifier.testTag("chat_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = context.localizedString(R.string.profile_back_cd, isHindi),
                        tint = colorScheme.onBackground
                    )
                }

                SadhakAvatar(
                    sadhak = sadhak,
                    isHindi = isHindi,
                    size = 38.dp,
                    borderColor = if (isSessionActive) colorScheme.online else colorScheme.outline,
                    borderWidth = 1.5.dp,
                    backgroundColor = colorScheme.primaryContainer,
                    initialTextColor = colorScheme.onPrimaryContainer,
                    initialFontSize = 15.sp,
                    showOnlineBadge = false
                )

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = colorScheme.onBackground
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() }
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .alpha(if (isSessionActive) 1f else dotPulse)
                                .clip(CircleShape)
                                .background(statusDotColor)
                        )
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = when {
                                    hasConnectionError -> colorScheme.error
                                    isSessionActive -> colorScheme.online
                                    else -> colorScheme.onSurfaceVariant
                                },
                                fontWeight = FontWeight.Medium
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (ratePerMin > 0) {
                            Text(
                                text = "·",
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = context.localizedString(R.string.chat_rate_per_min, isHindi, ratePerMin),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Medium
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }

                IconButton(
                    onClick = {
                        HapticFeedbackHelper.playLightTap(haptic)
                        onCallClick()
                    },
                    modifier = Modifier.testTag("chat_call_button")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.28f)),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Phone,
                                contentDescription = context.localizedString(R.string.chat_audio_call_cd, isHindi),
                                tint = colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = {
                        HapticFeedbackHelper.playLightTap(haptic)
                        onMenuClick()
                    },
                    modifier = Modifier.testTag("chat_menu_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = context.localizedString(R.string.chat_menu_cd, isHindi),
                        tint = colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
            HorizontalDivider(thickness = 1.dp, color = colorScheme.outline)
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
    val haptic = LocalHapticFeedback.current
    val colorScheme = MaterialTheme.colorScheme
    val isDark = LocalDarkTheme.current
    val fieldContainer = if (isDark) colorScheme.surfaceContainerLow else colorScheme.surfaceContainerLowest
    val canSend = inputMessage.isNotBlank() && !isSending

    Surface(
        color = colorScheme.background,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = Modifier
            .navigationBarsPadding()
            .imePadding()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(thickness = 1.dp, color = colorScheme.outline)
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 6.dp)
                ) {
                    items(quickQuestions, key = { it }) { q ->
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable(enabled = !isSending) {
                                    HapticFeedbackHelper.playLightTap(haptic)
                                    onQuickQuestionClick(q)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = fieldContainer,
                                border = BorderStroke(1.dp, colorScheme.outline),
                                modifier = Modifier.heightIn(min = 34.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                ) {
                                    Text(
                                        text = q,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = colorScheme.onSurface,
                                            fontWeight = FontWeight.Medium
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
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
                        color = fieldContainer,
                        border = BorderStroke(1.dp, colorScheme.outline),
                        modifier = Modifier.size(48.dp)
                    ) {
                        IconButton(
                            onClick = {
                                HapticFeedbackHelper.playLightTap(haptic)
                                onShareBirthDetails()
                            },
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
                            .heightIn(min = 48.dp)
                            .testTag("chat_input_field"),
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = colorScheme.onSurface
                        ),
                        placeholder = {
                            Text(
                                text = context.localizedString(R.string.chat_input_placeholder, isHindi),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = colorScheme.onSurfaceVariant
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                if (canSend) {
                                    HapticFeedbackHelper.playLightTap(haptic)
                                    onSendClick()
                                }
                            }
                        ),
                        maxLines = 4,
                        shape = RoundedCornerShape(18.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colorScheme.primary,
                            unfocusedBorderColor = colorScheme.outline,
                            focusedContainerColor = fieldContainer,
                            unfocusedContainerColor = fieldContainer,
                            cursorColor = colorScheme.primary
                        )
                    )

                    Surface(
                        shape = CircleShape,
                        color = if (canSend) colorScheme.primary else colorScheme.surfaceContainerHigh,
                        border = if (canSend) null else BorderStroke(1.dp, colorScheme.outline),
                        modifier = Modifier.size(48.dp)
                    ) {
                        IconButton(
                            onClick = {
                                HapticFeedbackHelper.playLightTap(haptic)
                                onSendClick()
                            },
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
    val cardColor = if (isDark) colorScheme.surfaceContainerLow else colorScheme.surfaceContainerLowest

    if (msg.isSpecialCard) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = cardColor,
            border = BorderStroke(1.dp, colorScheme.outline),
            shadowElevation = 0.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .fillMaxHeight()
                        .background(colorScheme.primary)
                )
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.25f)),
                            modifier = Modifier.size(28.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_spiritual_lotus),
                                    contentDescription = null,
                                    tint = colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                        Text(
                            text = msg.cardTitle?.takeIf { it.isNotBlank() }
                                ?: context.localizedString(R.string.chat_default_special_card_title, isHindi),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = msg.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurface
                    )
                }
            }
        }
        return
    }

    val isUser = msg.isFromUser
    val bubbleShape = RoundedCornerShape(
        topStart = 16.dp,
        topEnd = 16.dp,
        bottomStart = if (isUser) 16.dp else 4.dp,
        bottomEnd = if (isUser) 4.dp else 16.dp
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = bubbleShape,
            color = if (isUser) colorScheme.primary else cardColor,
            border = if (isUser) null else BorderStroke(1.dp, colorScheme.outline),
            shadowElevation = 0.dp,
            modifier = Modifier.widthIn(max = 296.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                if (!isUser) {
                    Text(
                        text = msg.senderName,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = colorScheme.primary
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                }

                Text(
                    text = msg.text,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = if (isUser) colorScheme.onPrimary else colorScheme.onSurface
                    )
                )

                Spacer(modifier = Modifier.height(3.dp))

                Row(
                    modifier = Modifier.align(Alignment.End),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = msg.formattedTime,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (isUser) colorScheme.onPrimary.copy(alpha = 0.82f)
                            else colorScheme.onSurfaceVariant
                        )
                    )
                    if (isUser) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Filled.DoneAll,
                            contentDescription = context.localizedString(R.string.chat_read_cd, isHindi),
                            tint = colorScheme.onPrimary.copy(alpha = 0.88f),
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
    val isDark = LocalDarkTheme.current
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
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomEnd = 16.dp, bottomStart = 4.dp),
        color = if (isDark) colorScheme.surfaceContainerLow else colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, colorScheme.outline),
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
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
    isHindi: Boolean,
    quickQuestions: List<String> = emptyList(),
    onQuickQuestionClick: ((String) -> Unit)? = null,
    onShareBirthDetails: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val colorScheme = MaterialTheme.colorScheme
    val isDark = LocalDarkTheme.current
    val cardColor = if (isDark) colorScheme.surfaceContainerLow else colorScheme.surfaceContainerLowest

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cardColor,
        border = BorderStroke(1.dp, colorScheme.outline),
        shadowElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("chat_empty_notice_card")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = colorScheme.primaryContainer,
                border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.25f)),
                modifier = Modifier.size(46.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_spiritual_lotus),
                        contentDescription = null,
                        tint = colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Text(
                text = context.localizedString(
                    if (isActive) R.string.chat_empty_connected else R.string.chat_empty_pending,
                    isHindi,
                    sadhakName
                ),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = context.localizedString(R.string.chat_empty_privacy_note, isHindi),
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.onSurfaceVariant
                )
            }

            if (quickQuestions.isNotEmpty() && onQuickQuestionClick != null) {
                HorizontalDivider(thickness = 1.dp, color = colorScheme.outline)

                Text(
                    text = context.localizedString(R.string.chat_empty_starter_label, isHindi),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colorScheme.onSurfaceVariant
                )

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickQuestions.take(3).forEach { question ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colorScheme.background,
                            border = BorderStroke(1.dp, colorScheme.outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    HapticFeedbackHelper.playLightTap(haptic)
                                    onQuickQuestionClick(question)
                                }
                        ) {
                            Box(
                                contentAlignment = Alignment.CenterStart,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = question,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = colorScheme.onSurface,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            if (onShareBirthDetails != null) {
                OutlinedButton(
                    onClick = {
                        HapticFeedbackHelper.playLightTap(haptic)
                        onShareBirthDetails()
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.45f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = colorScheme.primary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("chat_empty_share_birth_cta")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = context.localizedString(R.string.chat_empty_share_birth_cta, isHindi),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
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
        shape = RoundedCornerShape(16.dp),
        color = colorScheme.errorContainer,
        border = BorderStroke(1.dp, colorScheme.error.copy(alpha = 0.4f)),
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
                shape = RoundedCornerShape(14.dp),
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
