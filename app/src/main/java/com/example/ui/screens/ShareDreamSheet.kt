package com.example.ui.screens

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.utils.localizedString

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
    var voiceNotice by remember { mutableStateOf<String?>(null) }
    val focusManager = LocalFocusManager.current
    val colorScheme = MaterialTheme.colorScheme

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
                dreamInput = if (dreamInput.isBlank()) spoken else "${dreamInput.trimEnd()} $spoken"
                voiceNotice = null
            }
        }
    }

    val resolvedName = seekerName.trim()
        .takeIf { it.isNotBlank() && !it.equals("Anonymous", ignoreCase = true) }
        ?: context.localizedString(R.string.dream_seeker_default, isHindi)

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

        Spacer(modifier = Modifier.height(14.dp))

        OutlinedTextField(
            value = dreamInput,
            onValueChange = {
                dreamInput = it
                if (voiceNotice != null) voiceNotice = null
            },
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
            trailingIcon = {
                IconButton(
                    onClick = {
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
                        tint = if (isPosting) colorScheme.onSurfaceVariant.copy(alpha = 0.4f) else colorScheme.primary
                    )
                }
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

        voiceNotice?.let { notice ->
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = notice,
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("dream_voice_notice")
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = {
                focusManager.clearFocus()
                val textToPost = dreamInput
                onShareDream(textToPost, false) {
                    dreamInput = ""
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
