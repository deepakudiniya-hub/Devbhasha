package com.example.ui.components

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.models.SadhakItem
import com.example.utils.FirestoreProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.SetOptions
import com.google.firebase.functions.FirebaseFunctions
import com.example.ui.theme.SaffronPrimary
import com.example.ui.theme.SaffronContainer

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

    val positiveTags = listOf(
        if (isHindi) "सटीक भविष्यवाणी" else "Accurate Predictions",
        if (isHindi) "सरल उपाय" else "Practical Remedies",
        if (isHindi) "धैर्यवान व विनम्र" else "Patient & Polite",
        if (isHindi) "आत्मिक शांति" else "Peaceful & Calming",
        if (isHindi) "गहन वैदिक ज्ञान" else "Deep Knowledge",
        if (isHindi) "संतुष्ट मार्गदर्शन" else "Clear Answers"
    )

    val constructiveTags = listOf(
        if (isHindi) "कम समय मिला" else "Felt Rushed",
        if (isHindi) "आवाज़ में व्यवधान" else "Audio/Network Lag",
        if (isHindi) "सामान्य उत्तर" else "Generic Guidance",
        if (isHindi) "उपाय अस्पष्ट" else "Unclear Remedies"
    )

    val currentTags = if (selectedRating >= 4) positiveTags else constructiveTags

    val colorScheme = MaterialTheme.colorScheme
    val ratingLabel = when (selectedRating) {
        5 -> if (isHindi) "5/5 • अत्यंत लाभकारी व संतुष्ट" else "5/5 • Outstanding & Enlightening"
        4 -> if (isHindi) "4/5 • बहुत अच्छा व स्पष्ट" else "4/5 • Very Good & Clear"
        3 -> if (isHindi) "3/5 • अच्छा रहा" else "3/5 • Good & Helpful"
        2 -> if (isHindi) "2/5 • सामान्य (औसत)" else "2/5 • Fair / Average"
        else -> if (isHindi) "1/5 • सुधार की आवश्यकता" else "1/5 • Needs Improvement"
    }

    val formattedDuration = if (durationSeconds > 0) {
        val m = durationSeconds / 60
        val s = durationSeconds % 60
        String.format(java.util.Locale.US, "%02d:%02d min", m, s)
    } else ""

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
                    Row(verticalAlignment = Alignment.CenterVertically) {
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
                                text = if (isHindi) "परामर्श की समीक्षा दें" else "Rate Consultation",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.onSurface
                            )
                            Text(
                                text = if (isHindi) "आपका अनुभव हमारे लिए मूल्यवान है" else "Your feedback helps the spiritual community",
                                fontSize = 11.5.sp,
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
                            contentDescription = "Close",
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
                            initialFontSize = 18.sp,
                            showOnlineBadge = false
                        )

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isHindi) sadhak.nameHi else sadhak.nameEn,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.onSurface
                            )
                            Text(
                                text = if (isHindi) sadhak.titleHi.ifBlank { "वैदिक Sadhak" } else sadhak.titleEn.ifBlank { "Vedic Sadhak" },
                                fontSize = 12.sp,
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
                                    imageVector = if (sessionType.lowercase() == "chat") Icons.AutoMirrored.Outlined.Chat else Icons.Outlined.Phone,
                                    contentDescription = null,
                                    tint = colorScheme.primary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (formattedDuration.isNotBlank()) formattedDuration else sessionType.uppercase(),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.primary
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Interactive 5-Star Rating
                Text(
                    text = if (isHindi) "आपका समग्र अनुभव कैसा रहा?" else "How was your overall session?",
                    fontSize = 13.5.sp,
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
                                contentDescription = "$i Star",
                                tint = if (isSelected) colorScheme.primary else colorScheme.outline,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                }

                Text(
                    text = ratingLabel,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = colorScheme.secondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Tag Chips
                Text(
                    text = if (isHindi) "महत्वपूर्ण बिंदु चुनें (Tap to select):" else "Select highlights (optional):",
                    fontSize = 12.sp,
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
                                .clickable {
                                    if (isTagSelected) selectedTags.remove(tag) else selectedTags.add(tag)
                                }
                                .testTag("feedback_tag_$tag")
                        ) {
                            Text(
                                text = (if (isTagSelected) "• " else "+ ") + tag,
                                fontSize = 11.5.sp,
                                fontWeight = if (isTagSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isTagSelected) colorScheme.onPrimary else colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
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
                            text = if (isHindi) "अपने अनुभव या साधक द्वारा दिए गए मार्गदर्शन के बारे में लिखें (वैकल्पिक)..."
                            else "Write about your experience or how the session guided you (optional)...",
                            fontSize = 12.sp,
                            color = colorScheme.onSurfaceVariant
                        )
                    },
                    maxLines = 4,
                    minLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    supportingText = {
                        Text(
                            text = "${reviewFeedbackText.length}/500",
                            fontSize = 11.sp,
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
                            text = if (isHindi) "समीक्षा में नाम गुप्त रखें (Post anonymously)" else "Post review anonymously",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = colorScheme.onSurface
                        )
                        Text(
                            text = if (isHindi) "आपका नाम अन्य उपयोगकर्ताओं को नहीं दिखेगा" else "Your profile name won't be shown publicly",
                            fontSize = 11.sp,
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
                            .height(48.dp)
                            .testTag("skip_review_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colorScheme.outline),
                        enabled = !isSubmitting
                    ) {
                        Text(
                            text = if (isHindi) "बाद में दें (Skip)" else "Skip for now",
                            color = colorScheme.onSurfaceVariant,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Button(
                        onClick = {
                            val currentAuth = FirebaseAuth.getInstance().currentUser
                            if (currentAuth == null || userId == "guest_explorer") {
                                Toast.makeText(
                                    context,
                                    if (isHindi) "समीक्षा जमा करने के लिए कृपया लॉगिन करें।" else "Please sign in to submit a review.",
                                    Toast.LENGTH_SHORT
                                ).show()
                                return@Button
                            }
                            if (consultationId.isBlank()) {
                                Toast.makeText(
                                    context,
                                    if (isHindi) "सत्र आईडी उपलब्ध नहीं है।" else "Session ID is missing.",
                                    Toast.LENGTH_SHORT
                                ).show()
                                return@Button
                            }
                            isSubmitting = true
                            val effectiveUid = currentAuth.uid
                            val effectiveAuthor = if (isAnonymous) {
                                if (isHindi) "गुमनाम साधक" else "Anonymous Devotee"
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
                                        if (isHindi) "समीक्षा और रेटिंग दर्ज की गई • धन्यवाद!"
                                        else "Rating & review submitted successfully • Thank you!",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    onSubmitSuccess()
                                }
                                .addOnFailureListener { err ->
                                    android.util.Log.w("PostConsultationReview", "Failed to submit session review", err)
                                    isSubmitting = false
                                    Toast.makeText(
                                        context,
                                        if (isHindi) "समीक्षा जमा नहीं हो सकी। कृपया पुनः प्रयास करें।"
                                        else "Could not submit your review. Please try again.",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                        },
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                            .testTag("submit_review_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary),
                        enabled = !isSubmitting
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text(
                            text = if (isHindi) "समीक्षा जमा करें" else "Submit Review",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            color = Color.White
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
