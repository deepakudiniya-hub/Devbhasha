package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.ui.models.SadhakItem
import com.example.utils.FirestoreProvider
import com.example.utils.localizedString
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.SetOptions
import com.google.firebase.functions.FirebaseFunctions
import java.util.Locale

/**
 * Polished Post-Consultation Rating and Review Dialog.
 * Allows users to rate spiritual sessions from 1 to 5 stars, select qualitative feedback tags,
 * provide optional written thoughts, and submits data to the 'consultation_history' collection.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PostConsultationReviewDialog(
    sadhak: SadhakItem,
    consultationId: String = "",
    sessionType: String = "call", // "call" or "chat"
    durationSeconds: Int = 0,
    isHindi: Boolean = true,
    userId: String = "",
    userName: String = "",
    onDismiss: () -> Unit,
    onSubmitSuccess: () -> Unit = onDismiss
) {
    val context = LocalContext.current
    var selectedRating by remember { mutableIntStateOf(5) }
    var reviewFeedbackText by remember { mutableStateOf("") }
    var isAnonymous by remember { mutableStateOf(false) }
    val selectedTags = remember { mutableStateListOf<String>() }
    var isSubmitting by remember { mutableStateOf(false) }

    val positiveTags = remember(isHindi) {
        listOf(
            context.localizedString(R.string.review_dialog_tag_clear_guidance, isHindi),
            context.localizedString(R.string.review_dialog_tag_practical_remedies, isHindi),
            context.localizedString(R.string.review_dialog_tag_patient_polite, isHindi),
            context.localizedString(R.string.review_dialog_tag_peaceful, isHindi),
            context.localizedString(R.string.review_dialog_tag_deep_knowledge, isHindi),
            context.localizedString(R.string.review_dialog_tag_clear_answers, isHindi)
        )
    }

    val constructiveTags = remember(isHindi) {
        listOf(
            context.localizedString(R.string.review_dialog_tag_rushed, isHindi),
            context.localizedString(R.string.review_dialog_tag_audio_lag, isHindi),
            context.localizedString(R.string.review_dialog_tag_generic, isHindi),
            context.localizedString(R.string.review_dialog_tag_unclear_remedies, isHindi)
        )
    }

    val currentTags = if (selectedRating >= 4) positiveTags else constructiveTags

    val colorScheme = MaterialTheme.colorScheme
    val ratingLabel = when (selectedRating) {
        5 -> context.localizedString(R.string.review_dialog_rating_5, isHindi)
        4 -> context.localizedString(R.string.review_dialog_rating_4, isHindi)
        3 -> context.localizedString(R.string.review_dialog_rating_3, isHindi)
        2 -> context.localizedString(R.string.review_dialog_rating_2, isHindi)
        else -> context.localizedString(R.string.review_dialog_rating_1, isHindi)
    }

    val formattedDuration = if (durationSeconds > 0) {
        val m = durationSeconds / 60
        val s = durationSeconds % 60
        String.format(Locale.US, "%02d:%02d min", m, s)
    } else ""

    val defaultRole = context.localizedString(R.string.review_dialog_default_role, isHindi)

    Dialog(
        onDismissRequest = {
            if (!isSubmitting) onDismiss()
        },
        properties = DialogProperties(
            dismissOnBackPress = !isSubmitting,
            dismissOnClickOutside = !isSubmitting,
            usePlatformDefaultWidth = false
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .padding(vertical = 16.dp)
                .clip(RoundedCornerShape(24.dp))
                .testTag("post_consultation_review_dialog"),
            color = colorScheme.surface,
            shadowElevation = 10.dp,
            border = BorderStroke(1.dp, colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // Top header with close button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = colorScheme.secondaryContainer,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Star,
                                    contentDescription = null,
                                    tint = colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = context.localizedString(R.string.review_dialog_title, isHindi),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.onSurface
                            )
                            Text(
                                text = context.localizedString(R.string.review_dialog_subtitle, isHindi),
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        enabled = !isSubmitting,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("close_review_dialog_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = context.localizedString(R.string.review_dialog_close_cd, isHindi),
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Sadhak Info Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SadhakAvatar(
                            sadhak = sadhak,
                            isHindi = isHindi,
                            size = 46.dp,
                            borderColor = colorScheme.secondary,
                            borderWidth = 1.5.dp,
                            backgroundColor = colorScheme.primary,
                            initialTextColor = colorScheme.onPrimary,
                            initialFontSize = MaterialTheme.typography.titleMedium.fontSize,
                            showOnlineBadge = false
                        )

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isHindi) sadhak.nameHi else sadhak.nameEn,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.onSurface
                            )
                            Text(
                                text = if (isHindi) sadhak.titleHi.ifBlank { defaultRole } else sadhak.titleEn.ifBlank { defaultRole },
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = colorScheme.primaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (sessionType.lowercase(Locale.ROOT) == "chat") Icons.AutoMirrored.Outlined.Chat else Icons.Outlined.Phone,
                                    contentDescription = null,
                                    tint = colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (formattedDuration.isNotBlank()) formattedDuration else sessionType.uppercase(Locale.ROOT),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Interactive 5-Star Rating
                Text(
                    text = context.localizedString(R.string.review_dialog_prompt, isHindi),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colorScheme.onSurface,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("star_rating_selector"),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (i in 1..5) {
                        val isSelected = i <= selectedRating
                        IconButton(
                            onClick = {
                                selectedRating = i
                                selectedTags.clear()
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("star_rating_$i")
                        ) {
                            Icon(
                                imageVector = if (isSelected) Icons.Filled.Star else Icons.Outlined.Star,
                                contentDescription = context.localizedString(R.string.review_dialog_star_cd, isHindi, i),
                                tint = if (isSelected) colorScheme.primary else colorScheme.outline,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                }

                Text(
                    text = ratingLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                    color = colorScheme.secondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Tag Chips
                Text(
                    text = context.localizedString(R.string.review_dialog_highlights, isHindi),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(8.dp))

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    currentTags.forEach { tag ->
                        val isTagSelected = selectedTags.contains(tag)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isTagSelected) colorScheme.primary else colorScheme.surfaceContainerHigh,
                            border = BorderStroke(
                                1.dp,
                                if (isTagSelected) colorScheme.primary else colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    if (isTagSelected) selectedTags.remove(tag) else selectedTags.add(tag)
                                }
                                .testTag("feedback_tag_$tag")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = (if (isTagSelected) "• " else "+ ") + tag,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isTagSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isTagSelected) colorScheme.onPrimary else colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Review Text Input
                OutlinedTextField(
                    value = reviewFeedbackText,
                    onValueChange = { if (it.length <= 500) reviewFeedbackText = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("review_text_input"),
                    placeholder = {
                        Text(
                            text = context.localizedString(R.string.review_dialog_input_hint, isHindi),
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant
                        )
                    },
                    maxLines = 4,
                    minLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    supportingText = {
                        Text(
                            text = "${reviewFeedbackText.length}/500",
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.End
                        )
                    }
                )

                // Anonymous checkbox
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { isAnonymous = !isAnonymous }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = isAnonymous,
                        onCheckedChange = { isAnonymous = it },
                        colors = CheckboxDefaults.colors(checkedColor = colorScheme.primary),
                        modifier = Modifier.testTag("anonymous_checkbox")
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Column {
                        Text(
                            text = context.localizedString(R.string.review_dialog_anonymous_title, isHindi),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = colorScheme.onSurface
                        )
                        Text(
                            text = context.localizedString(R.string.review_dialog_anonymous_subtitle, isHindi),
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Action buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("skip_review_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colorScheme.outline),
                        enabled = !isSubmitting
                    ) {
                        Text(
                            text = context.localizedString(R.string.review_dialog_skip, isHindi),
                            style = MaterialTheme.typography.labelLarge,
                            color = colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Button(
                        onClick = {
                            val currentAuth = FirebaseAuth.getInstance().currentUser
                            if (currentAuth == null || userId == "guest_explorer") {
                                Toast.makeText(
                                    context,
                                    context.localizedString(R.string.review_sign_in_required, isHindi),
                                    Toast.LENGTH_SHORT
                                ).show()
                                return@Button
                            }
                            if (consultationId.isBlank()) {
                                Toast.makeText(
                                    context,
                                    context.localizedString(R.string.review_session_id_missing, isHindi),
                                    Toast.LENGTH_SHORT
                                ).show()
                                return@Button
                            }
                            isSubmitting = true
                            val effectiveUid = currentAuth.uid
                            val effectiveAuthor = if (isAnonymous) {
                                context.localizedString(R.string.review_dialog_anonymous_author, isHindi)
                            } else {
                                userName.ifBlank { "Devotee" }
                            }

                            fun writeSecondaryHistoryRecords() {
                                val verifiedUid = FirebaseAuth.getInstance().currentUser?.uid
                                if (verifiedUid != effectiveUid || consultationId.isBlank()) return
                                val db = FirestoreProvider.get(context)
                                val historyPayload = hashMapOf<String, Any>(
                                    "userId" to verifiedUid,
                                    "userName" to effectiveAuthor,
                                    "providerId" to sadhak.id,
                                    "sadhakName" to (if (isHindi) sadhak.nameHi else sadhak.nameEn),
                                    "sadhakTitle" to (if (isHindi) sadhak.titleHi else sadhak.titleEn),
                                    "rating" to selectedRating,
                                    "feedback" to reviewFeedbackText.trim(),
                                    "tags" to selectedTags.toList(),
                                    "type" to sessionType,
                                    "consultationId" to consultationId,
                                    "isAnonymous" to isAnonymous,
                                    "durationSeconds" to durationSeconds,
                                    "createdAt" to FieldValue.serverTimestamp(),
                                    "status" to "COMPLETED"
                                )
                                db.collection("consultation_history").add(historyPayload)
                                val updatePayload = mapOf(
                                    "userId" to verifiedUid,
                                    "providerId" to sadhak.id,
                                    "rating" to selectedRating,
                                    "feedback" to reviewFeedbackText.trim(),
                                    "tags" to selectedTags.toList(),
                                    "reviewedAt" to FieldValue.serverTimestamp(),
                                    "hasReviewed" to true
                                )
                                db.collection("consultation_requests")
                                    .document(consultationId)
                                    .set(updatePayload, SetOptions.merge())
                            }

                            val callablePayload = buildReviewCallablePayload(
                                sessionId = consultationId,
                                rating = selectedRating,
                                comment = reviewFeedbackText,
                                tags = selectedTags.toList(),
                                isAnonymous = isAnonymous
                            )

                            FirebaseFunctions.getInstance("us-central1")
                                .getHttpsCallable("secureSubmitSessionReview")
                                .call(callablePayload)
                                .addOnSuccessListener {
                                    writeSecondaryHistoryRecords()
                                    isSubmitting = false
                                    Toast.makeText(
                                        context,
                                        context.localizedString(R.string.review_submit_success, isHindi),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    onSubmitSuccess()
                                }
                                .addOnFailureListener { err ->
                                    android.util.Log.w("PostConsultationReview", "Failed to submit session review", err)
                                    isSubmitting = false
                                    Toast.makeText(
                                        context,
                                        context.localizedString(R.string.review_submit_failed, isHindi),
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                        },
                        modifier = Modifier
                            .weight(1.3f)
                            .heightIn(min = 48.dp)
                            .testTag("submit_review_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colorScheme.primary,
                            contentColor = colorScheme.onPrimary
                        ),
                        enabled = !isSubmitting
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text(
                            text = context.localizedString(R.string.review_dialog_submit, isHindi),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onPrimary
                        )
                    }
                }
            }
        }
    }
}

internal fun buildReviewCallablePayload(
    sessionId: String,
    rating: Int,
    comment: String,
    tags: List<String>,
    isAnonymous: Boolean
): HashMap<String, Any> = hashMapOf(
    "sessionId" to sessionId,
    "rating" to rating,
    "comment" to comment.trim(),
    "tags" to tags,
    "isAnonymous" to isAnonymous
)
