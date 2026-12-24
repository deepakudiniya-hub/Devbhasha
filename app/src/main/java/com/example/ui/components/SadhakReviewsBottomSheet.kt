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
import androidx.compose.foundation.shape.CircleShape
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
import com.example.R
import com.example.ui.models.SadhakItem
import com.example.ui.theme.LocalDarkTheme
import com.example.utils.FirestoreProvider
import com.example.utils.localizedString
import com.google.firebase.Timestamp
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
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

    var retryTrigger by remember { mutableIntStateOf(0) }
    var uiState by remember(sadhak.id) { mutableStateOf<ReviewsUiState>(ReviewsUiState.Loading) }

    LaunchedEffect(sadhak.id, retryTrigger) {
        uiState = ReviewsUiState.Loading
        runCatching {
            val snap = FirestoreProvider.get(context)
                .collection("public_reviews")
                .whereEqualTo("providerId", sadhak.id)
                .whereEqualTo("hidden", false)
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
            if (err is CancellationException) throw err
            Log.w("SadhakReviewsSheet", "Failed to load reviews for provider", err)
            uiState = ReviewsUiState.Error
        }
    }

    val sadhakName = if (isHindi) sadhak.nameHi.ifBlank { sadhak.nameEn } else sadhak.nameEn.ifBlank { sadhak.nameHi }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.extraLarge,
        dragHandle = {
            Surface(
                shape = CircleShape,
                color = colorScheme.outlineVariant,
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 8.dp)
                    .size(width = 40.dp, height = 4.dp)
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
                        text = context.localizedString(R.string.reviews_title, isHindi),
                        style = MaterialTheme.typography.titleLarge,
                        color = colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = sadhakName,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            shape = CircleShape,
                            color = colorScheme.secondaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                val hasRating = sadhak.rating.isNotBlank() && (sadhak.rating.toDoubleOrNull() ?: 0.0) > 0.0
                                if (hasRating) {
                                    Icon(
                                        imageVector = Icons.Filled.Star,
                                        contentDescription = null,
                                        tint = colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                                Text(
                                    text = formatSadhakRating(if (hasRating) sadhak.rating else "", isHindi),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = colorScheme.onSecondaryContainer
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
                        contentDescription = context.localizedString(R.string.reviews_close_cd, isHindi),
                        tint = colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = colorScheme.outlineVariant)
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
                                color = colorScheme.primary,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = context.localizedString(R.string.reviews_loading, isHindi),
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant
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
                            text = context.localizedString(R.string.reviews_error, isHindi),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { retryTrigger++ },
                            shape = RoundedCornerShape(15.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colorScheme.primary,
                                contentColor = colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("sadhak_reviews_retry_button")
                        ) {
                            Text(
                                text = context.localizedString(R.string.reviews_retry, isHindi),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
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
                                tint = colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(34.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = context.localizedString(R.string.reviews_empty_title, isHindi),
                                style = MaterialTheme.typography.titleSmall,
                                color = colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = context.localizedString(R.string.reviews_empty_subtitle, isHindi),
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant,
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
                                    shape = MaterialTheme.shapes.large,
                                    color = colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.55f else 0.7f),
                                    border = BorderStroke(1.dp, colorScheme.outlineVariant),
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
                                                        tint = if (star <= review.rating) colorScheme.primary else colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = reviewAuthorLabel(review.isAnonymous, isHindi),
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                    color = colorScheme.onSurface
                                                )
                                            }
                                            val dateStr = formatReviewDate(review.createdAtMillis, isHindi)
                                            if (dateStr.isNotBlank()) {
                                                Text(
                                                    text = dateStr,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = colorScheme.onSurfaceVariant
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
                                                        shape = CircleShape,
                                                        color = colorScheme.surfaceContainerLow,
                                                        border = BorderStroke(1.dp, colorScheme.outlineVariant)
                                                    ) {
                                                        Text(
                                                            text = tag,
                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                                            color = colorScheme.onSurface,
                                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        if (review.comment.isNotBlank()) {
                                            Text(
                                                text = review.comment,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = colorScheme.onSurface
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
