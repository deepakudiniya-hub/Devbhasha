package com.example.ui.components

import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.RateReview
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.models.SadhakItem
import com.example.ui.theme.CardSurface
import com.example.ui.theme.DeepSaffron
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.LocalDarkTheme
import com.example.ui.theme.ManropeHindFontFamily
import com.example.ui.theme.MutedInk
import com.example.ui.theme.PrimaryInk
import com.example.ui.theme.SoftContainer
import com.example.ui.theme.StatusGreenPill
import com.example.ui.theme.StatusGreenText
import com.example.utils.FirestoreProvider
import com.google.firebase.Timestamp
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SadhakReviewItem(
    val reviewId: String,
    val rating: Int,
    val comment: String,
    val tags: List<String>,
    val isAnonymous: Boolean,
    val createdAtMillis: Long
)

private sealed interface ReviewsUiState {
    data object Loading : ReviewsUiState
    data class Success(val items: List<SadhakReviewItem>) : ReviewsUiState
    data object Error : ReviewsUiState
}

internal fun formatSadhakRating(rawRating: String, isHindi: Boolean): String {
    val trimmed = rawRating.trim()
    return if (trimmed.isNotEmpty()) trimmed else if (isHindi) "नया" else "New"
}

internal fun reviewAuthorLabel(isAnonymous: Boolean, isHindi: Boolean): String =
    if (isAnonymous) {
        if (isHindi) "गुमनाम साधक" else "Anonymous Seeker"
    } else {
        if (isHindi) "सत्यापित साधक" else "Verified Seeker"
    }

internal fun parseSadhakReview(docId: String, data: Map<String, Any?>): SadhakReviewItem? {
    if (data["hidden"] == true) return null
    val rawRating = when (val value = data["rating"]) {
        is Number -> value.toInt()
        is String -> value.trim().toIntOrNull() ?: 0
        else -> 0
    }
    if (rawRating <= 0) return null
    val rating = rawRating.coerceIn(1, 5)
    val comment = (data["comment"] as? String)?.trim().orEmpty()
    val rawTags = data["tags"] as? List<*>
    val tags = rawTags
        ?.mapNotNull { (it as? String)?.trim()?.takeIf(String::isNotEmpty) }
        ?.distinct()
        ?.take(10)
        ?: emptyList()
    val isAnonymous = data["isAnonymous"] == true
    val createdAtMillis = when (val ts = data["createdAt"]) {
        is Timestamp -> ts.toDate().time
        is Number -> ts.toLong()
        else -> 0L
    }
    return SadhakReviewItem(
        reviewId = docId,
        rating = rating,
        comment = comment,
        tags = tags,
        isAnonymous = isAnonymous,
        createdAtMillis = createdAtMillis
    )
}

private fun formatReviewDate(millis: Long, isHindi: Boolean): String {
    if (millis <= 0L) return ""
    val locale = if (isHindi) Locale.forLanguageTag("hi-IN") else Locale.ENGLISH
    return runCatching {
        SimpleDateFormat("dd MMM yyyy", locale).format(Date(millis))
    }.getOrDefault("")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SadhakReviewsBottomSheet(
    sadhak: SadhakItem,
    isHindi: Boolean,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val cardBg = if (isDark) colorScheme.surfaceContainerLow else CardSurface
    val softBg = if (isDark) colorScheme.surfaceVariant else SoftContainer
    val borderColor = if (isDark) colorScheme.outlineVariant else HairlineBorder
    val primaryColor = if (isDark) colorScheme.primary else DeepSaffron
    val inkPrimary = if (isDark) colorScheme.onSurface else PrimaryInk
    val inkMuted = if (isDark) colorScheme.onSurfaceVariant else MutedInk

    var retryTrigger by remember { mutableIntStateOf(0) }
    var uiState by remember(sadhak.id) { mutableStateOf<ReviewsUiState>(ReviewsUiState.Loading) }

    LaunchedEffect(sadhak.id, retryTrigger) {
        uiState = ReviewsUiState.Loading
        runCatching {
            val snap = FirestoreProvider.get(context)
                .collection("reviews")
                .whereEqualTo("providerId", sadhak.id)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(20)
                .get()
                .await()
            snap.documents.mapNotNull { doc ->
                doc.data?.let { parseSadhakReview(doc.id, it) }
            }
        }.onSuccess { items ->
            uiState = ReviewsUiState.Success(items)
        }.onFailure { err ->
            if (err is kotlinx.coroutines.CancellationException) throw err
            Log.w("SadhakReviewsSheet", "Failed to load reviews for provider", err)
            uiState = ReviewsUiState.Error
        }
    }

    val sadhakName = if (isHindi) sadhak.nameHi.ifBlank { sadhak.nameEn } else sadhak.nameEn.ifBlank { sadhak.nameHi }
    val ratingLabel = formatSadhakRating(sadhak.rating, isHindi)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = cardBg,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Surface(
                shape = RoundedCornerShape(2.dp),
                color = borderColor,
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 8.dp)
                    .size(width = 36.dp, height = 4.dp)
            ) {}
        },
        modifier = Modifier.testTag("sadhak_reviews_bottom_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = if (isHindi) "सत्यापित समीक्षाएं" else "Verified Reviews",
                        fontFamily = ManropeHindFontFamily,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = inkPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = sadhakName,
                            fontFamily = ManropeHindFontFamily,
                            fontSize = 13.sp,
                            color = inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (isDark) colorScheme.secondaryContainer else StatusGreenPill
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Star,
                                    contentDescription = null,
                                    tint = if (isDark) colorScheme.onSecondaryContainer else StatusGreenText,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = ratingLabel,
                                    fontFamily = ManropeHindFontFamily,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDark) colorScheme.onSecondaryContainer else StatusGreenText
                                )
                            }
                        }
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("sadhak_reviews_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = if (isHindi) "बंद करें" else "Close",
                        tint = inkMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = borderColor)
            Spacer(modifier = Modifier.height(12.dp))

            when (val state = uiState) {
                is ReviewsUiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 160.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(
                                color = primaryColor,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = if (isHindi) "समीक्षाएं लोड हो रही हैं..." else "Loading reviews...",
                                fontFamily = ManropeHindFontFamily,
                                fontSize = 13.sp,
                                color = inkMuted
                            )
                        }
                    }
                }

                is ReviewsUiState.Error -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (isHindi) "अभी समीक्षाएं लोड नहीं हो सकीं।" else "Could not load reviews right now.",
                            fontFamily = ManropeHindFontFamily,
                            fontSize = 14.sp,
                            color = inkPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { retryTrigger++ },
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = primaryColor),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("sadhak_reviews_retry_button")
                        ) {
                            Text(
                                text = if (isHindi) "पुनः प्रयास करें" else "Retry",
                                fontFamily = ManropeHindFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                is ReviewsUiState.Success -> {
                    if (state.items.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.RateReview,
                                contentDescription = null,
                                tint = inkMuted,
                                modifier = Modifier.size(34.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (isHindi) "अभी कोई समीक्षा उपलब्ध नहीं है" else "No reviews yet",
                                fontFamily = ManropeHindFontFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = inkPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (isHindi) "पहले सत्र के बाद साधकों के अनुभव यहां दिखेंगे।" else "Verified seeker feedback will appear here after completed sessions.",
                                fontFamily = ManropeHindFontFamily,
                                fontSize = 12.5.sp,
                                color = inkMuted,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 420.dp)
                                .testTag("sadhak_reviews_list"),
                            contentPadding = PaddingValues(vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(state.items, key = { it.reviewId }) { review ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = softBg.copy(alpha = if (isDark) 0.55f else 0.7f),
                                    border = BorderStroke(1.dp, borderColor),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                for (star in 1..5) {
                                                    Icon(
                                                        imageVector = if (star <= review.rating) Icons.Filled.Star else Icons.Outlined.Star,
                                                        contentDescription = null,
                                                        tint = if (star <= review.rating) primaryColor else inkMuted.copy(alpha = 0.4f),
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = reviewAuthorLabel(review.isAnonymous, isHindi),
                                                    fontFamily = ManropeHindFontFamily,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = inkPrimary
                                                )
                                            }
                                            val dateStr = formatReviewDate(review.createdAtMillis, isHindi)
                                            if (dateStr.isNotBlank()) {
                                                Text(
                                                    text = dateStr,
                                                    fontFamily = ManropeHindFontFamily,
                                                    fontSize = 11.sp,
                                                    color = inkMuted
                                                )
                                            }
                                        }

                                        if (review.tags.isNotEmpty()) {
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                review.tags.forEach { tag ->
                                                    Surface(
                                                        shape = RoundedCornerShape(999.dp),
                                                        color = cardBg,
                                                        border = BorderStroke(1.dp, borderColor)
                                                    ) {
                                                        Text(
                                                            text = tag,
                                                            fontFamily = ManropeHindFontFamily,
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Medium,
                                                            color = inkPrimary,
                                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        if (review.comment.isNotBlank()) {
                                            Text(
                                                text = review.comment,
                                                fontFamily = ManropeHindFontFamily,
                                                fontSize = 13.sp,
                                                lineHeight = 19.sp,
                                                color = inkPrimary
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
    }
}
