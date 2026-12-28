package com.example.ui.screens

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.LocalDarkTheme
import com.example.utils.HapticFeedbackHelper
import com.example.utils.localizedString

private const val MAX_DREAM_INPUT_CHARS = 1000
private const val MIN_DREAM_INPUT_CHARS = 10
private const val MIN_DREAM_INPUT_WORDS = 2

private data class DreamStarterPrompt(
    val id: String,
    val labelRes: Int,
    val templateRes: Int
)

private val DREAM_STARTER_PROMPTS = listOf(
    DreamStarterPrompt("temple", R.string.dream_starter_temple, R.string.dream_starter_temple_text),
    DreamStarterPrompt("ancestors", R.string.dream_starter_ancestors, R.string.dream_starter_ancestors_text),
    DreamStarterPrompt("water", R.string.dream_starter_water, R.string.dream_starter_water_text),
    DreamStarterPrompt("nature", R.string.dream_starter_nature, R.string.dream_starter_nature_text)
)

@Composable
fun ShareDreamSheetContent(
    seekerName: String,
    isPosting: Boolean,
    isHindi: Boolean,
    onShareDream: (text: String, isAnonymous: Boolean, onSuccess: () -> Unit) -> Unit,
    onAskSadhakPrivate: (text: String) -> Unit,
    onClose: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme

    var dreamInput by rememberSaveable { mutableStateOf("") }
    var voiceNotice by remember { mutableStateOf<String?>(null) }
    var isAnonymous by rememberSaveable { mutableStateOf(false) }
    var isInputFocused by remember { mutableStateOf(false) }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (spoken.isNotEmpty()) {
                val combined = if (dreamInput.isBlank()) spoken else "${dreamInput.trimEnd()} $spoken"
                dreamInput = combined.take(MAX_DREAM_INPUT_CHARS)
                voiceNotice = null
            }
        }
    }

    val resolvedName = seekerName.trim()
        .takeIf { it.isNotBlank() && !it.equals("Anonymous", ignoreCase = true) }
        ?: context.localizedString(R.string.dream_seeker_default, isHindi)

    val trimmed = dreamInput.trim()
    val wordCount = remember(trimmed) {
        if (trimmed.isEmpty()) 0 else trimmed.split(Regex("\\s+")).count { it.isNotBlank() }
    }
    val isValidToPost = trimmed.length >= MIN_DREAM_INPUT_CHARS && wordCount >= MIN_DREAM_INPUT_WORDS
    val showMinHint = dreamInput.isNotEmpty() && !isValidToPost

    val cardBg = if (isDark) colorScheme.surfaceContainerLow else colorScheme.surfaceContainerLowest
    val inputBorderColor by animateColorAsState(
        targetValue = if (isInputFocused) colorScheme.primary else colorScheme.outline,
        animationSpec = tween(durationMillis = 160),
        label = "dream_input_border"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 16.dp)
            .testTag("post_dream_input_sheet")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = context.localizedString(R.string.dream_share_title, isHindi),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = colorScheme.onSurface,
                    modifier = Modifier.semantics { heading() }
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (isAnonymous) {
                        context.localizedString(R.string.dream_share_subtitle_anonymous, isHindi)
                    } else {
                        context.localizedString(R.string.dream_share_subtitle, isHindi, resolvedName)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant
                )
            }
            if (onClose != null) {
                IconButton(
                    onClick = {
                        if (!isPosting) {
                            HapticFeedbackHelper.playLightTap(haptic)
                            onClose()
                        }
                    },
                    enabled = !isPosting,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("share_dream_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = context.localizedString(R.string.dream_share_close_cd, isHindi),
                        tint = colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = context.localizedString(R.string.dream_share_starters_label, isHindi),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(end = 8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("dream_starter_prompts_row")
        ) {
            items(DREAM_STARTER_PROMPTS, key = { it.id }) { starter ->
                val label = context.localizedString(starter.labelRes, isHindi)
                val template = context.localizedString(starter.templateRes, isHindi)
                Surface(
                    shape = CircleShape,
                    color = cardBg,
                    border = BorderStroke(1.dp, colorScheme.outline),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable(enabled = !isPosting) {
                            HapticFeedbackHelper.playLightTap(haptic)
                            dreamInput = if (dreamInput.isBlank()) {
                                template
                            } else {
                                val separator = if (dreamInput.endsWith(" ") || dreamInput.endsWith("\n")) "" else " "
                                (dreamInput + separator + template).take(MAX_DREAM_INPUT_CHARS)
                            }
                        }
                        .testTag("dream_starter_chip_${starter.id}")
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = cardBg,
            border = BorderStroke(if (isInputFocused) 1.5.dp else 1.dp, inputBorderColor),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 96.dp, max = 160.dp)
                ) {
                    if (dreamInput.isEmpty()) {
                        Text(
                            text = context.localizedString(R.string.dream_composer_hint, isHindi),
                            style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                    BasicTextField(
                        value = dreamInput,
                        onValueChange = {
                            dreamInput = it.take(MAX_DREAM_INPUT_CHARS)
                            if (voiceNotice != null) voiceNotice = null
                        },
                        enabled = !isPosting,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = colorScheme.onSurface),
                        cursorBrush = SolidColor(colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 96.dp)
                            .onFocusChanged { isInputFocused = it.isFocused }
                            .testTag("dream_text_input")
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (showMinHint) {
                        Text(
                            text = context.localizedString(R.string.dream_share_min_hint, isHindi),
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                    } else if (dreamInput.isNotEmpty() && !isPosting) {
                        Text(
                            text = context.localizedString(R.string.dream_share_clear_cd, isHindi),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    HapticFeedbackHelper.playLightTap(haptic)
                                    dreamInput = ""
                                }
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                .testTag("dream_clear_draft_button")
                        )
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = context.localizedString(
                                R.string.dream_share_char_count,
                                isHindi,
                                dreamInput.length,
                                MAX_DREAM_INPUT_CHARS
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (dreamInput.length >= MAX_DREAM_INPUT_CHARS - 50) {
                                colorScheme.error
                            } else {
                                colorScheme.onSurfaceVariant
                            }
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        IconButton(
                            onClick = {
                                HapticFeedbackHelper.playLightTap(haptic)
                                focusManager.clearFocus()
                                val localeTag = if (isHindi) "hi-IN" else "en-IN"
                                val speechIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, localeTag)
                                    putExtra(RecognizerIntent.EXTRA_PROMPT, context.localizedString(R.string.dream_voice_prompt, isHindi))
                                }
                                val canResolve = speechIntent.resolveActivity(context.packageManager) != null
                                if (!canResolve) {
                                    val msg = context.localizedString(R.string.dream_voice_unavailable, isHindi)
                                    voiceNotice = msg
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                } else {
                                    try {
                                        speechLauncher.launch(speechIntent)
                                    } catch (_: ActivityNotFoundException) {
                                        val msg = context.localizedString(R.string.dream_voice_unavailable, isHindi)
                                        voiceNotice = msg
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            enabled = !isPosting,
                            modifier = Modifier.testTag("dream_voice_mic_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Mic,
                                contentDescription = context.localizedString(R.string.dream_voice_mic_cd, isHindi),
                                tint = if (isPosting) colorScheme.onSurfaceVariant.copy(alpha = 0.4f) else colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        voiceNotice?.let { notice ->
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = notice,
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("dream_voice_notice")
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        val anonLabel = context.localizedString(R.string.dream_share_anonymous_label, isHindi)
        val anonHint = context.localizedString(R.string.dream_share_anonymous_hint, isHindi)
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (isAnonymous) {
                colorScheme.primaryContainer.copy(alpha = if (isDark) 0.45f else 0.7f)
            } else {
                cardBg
            },
            border = BorderStroke(1.dp, if (isAnonymous) colorScheme.primary else colorScheme.outline),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(enabled = !isPosting) {
                    HapticFeedbackHelper.playLightTap(haptic)
                    isAnonymous = !isAnonymous
                }
                .semantics(mergeDescendants = true) {
                    role = Role.Switch
                    toggleableState = if (isAnonymous) ToggleableState.On else ToggleableState.Off
                    contentDescription = "$anonLabel. $anonHint"
                }
                .testTag("share_dream_anonymous_row")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(
                            if (isAnonymous) colorScheme.primary.copy(alpha = 0.14f) else colorScheme.surfaceVariant
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.VisibilityOff,
                        contentDescription = null,
                        tint = if (isAnonymous) colorScheme.primary else colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = anonLabel,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = colorScheme.onSurface
                    )
                    Text(
                        text = anonHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = isAnonymous,
                    onCheckedChange = null,
                    enabled = !isPosting,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = colorScheme.onPrimary,
                        checkedTrackColor = colorScheme.primary,
                        uncheckedBorderColor = colorScheme.outline
                    ),
                    modifier = Modifier.testTag("share_dream_anonymous_switch")
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Button(
            onClick = {
                HapticFeedbackHelper.playLightTap(haptic)
                focusManager.clearFocus()
                val textToPost = dreamInput
                val postAnonymously = isAnonymous
                onShareDream(textToPost, postAnonymously) {
                    dreamInput = ""
                    isAnonymous = false
                }
            },
            enabled = !isPosting && isValidToPost,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = colorScheme.primary,
                contentColor = colorScheme.onPrimary,
                disabledContainerColor = colorScheme.primary.copy(alpha = 0.38f),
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
                    text = if (isAnonymous) {
                        context.localizedString(R.string.dream_share_post_anonymous_cta, isHindi)
                    } else {
                        context.localizedString(R.string.dream_post_as_cta, isHindi, resolvedName)
                    },
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            TextButton(
                onClick = {
                    HapticFeedbackHelper.playLightTap(haptic)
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
