package com.example.ui.screens

import android.util.Log
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.DevDreamCardSkeleton
import com.example.ui.components.DevSadhakCardSkeleton
import com.example.ui.components.PostConsultationReviewDialog
import com.example.ui.models.SadhakItem
import com.example.utils.FirestoreProvider
import com.example.utils.localizedString
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import java.text.SimpleDateFormat
import java.util.Locale

data class ConsultationRecord(
    val id: String = "",
    val providerId: String = "",
    val sadhakName: String = "",
    val sadhakTitle: String = "",
    val type: String = "call",
    val status: String = "COMPLETED",
    val rating: Int = 0,
    val feedback: String = "",
    val tags: List<String> = emptyList(),
    val durationSeconds: Int = 0,
    val createdAt: Timestamp? = null,
    val amountRupees: Double? = null
)

private fun extractChargedAmountRupees(doc: DocumentSnapshot): Double? {
    val paise = (doc.get("chargedAmountPaise") as? Number)?.toLong()
        ?: (doc.get("amountPaise") as? Number)?.toLong()
        ?: (doc.get("totalPaise") as? Number)?.toLong()
    if (paise != null && paise > 0L) {
        return paise / 100.0
    }
    val rupees = (doc.get("chargedAmount") as? Number)?.toDouble()
        ?: (doc.get("amountRupees") as? Number)?.toDouble()
        ?: (doc.get("totalAmount") as? Number)?.toDouble()
        ?: (doc.get("amount") as? Number)?.toDouble()
    return rupees?.takeIf { it > 0.0 }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConsultationHistoryScreen(
    userId: String,
    onBackClick: () -> Unit,
    sadhaks: List<SadhakItem> = emptyList(),
    isHindi: Boolean = true,
    onReconsultClick: ((SadhakItem, String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    BackHandler { onBackClick() }

    val context = LocalContext.current
    val db = remember { FirestoreProvider.get(context) }
    var historyList by remember { mutableStateOf<List<ConsultationRecord>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var isRefreshing by remember { mutableStateOf(false) }
    var selectedTabFilter by remember { mutableStateOf("all") }
    var searchQuery by remember { mutableStateOf("") }

    var sessionToReview by remember { mutableStateOf<ConsultationRecord?>(null) }
    var disputeRecord by remember { mutableStateOf<ConsultationRecord?>(null) }
    var disputeReason by remember { mutableStateOf("did_not_start") }
    var disputeNote by remember { mutableStateOf("") }
    var disputeStatusMessage by remember { mutableStateOf<String?>(null) }
    var disputeStatusBySessionId by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    val disputeReasons = listOf("did_not_start", "poor_quality", "wrong_charge", "other")

    @Composable
    fun localizeDisputeReason(key: String): String = when (key) {
        "did_not_start" -> stringResource(R.string.dispute_reason_did_not_start)
        "poor_quality" -> stringResource(R.string.dispute_reason_poor_quality)
        "wrong_charge" -> stringResource(R.string.dispute_reason_wrong_charge)
        else -> stringResource(R.string.dispute_reason_other)
    }

    fun localizeDisputeStatus(rawStatus: String): String = when (rawStatus.lowercase(Locale.US)) {
        "resolved", "closed", "refunded" -> context.localizedString(R.string.hist_dispute_resolved, isHindi)
        "rejected", "declined" -> context.localizedString(R.string.hist_dispute_rejected, isHindi)
        else -> context.localizedString(R.string.hist_dispute_under_review, isHindi)
    }

    fun refreshHistory() {
        val effectiveUid = runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull()
            ?.takeIf { it.isNotBlank() && it != "guest_explorer" }
            ?: userId.takeIf { it.isNotBlank() && it != "guest_explorer" }
        if (effectiveUid.isNullOrBlank()) {
            historyList = emptyList()
            isLoading = false
            isRefreshing = false
            return
        }

        if (!isRefreshing) {
            isLoading = true
        }
        db.collection("consultation_history")
            .whereEqualTo("userId", effectiveUid)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(50)
            .get()
            .addOnSuccessListener { historySnap ->
                val historyDocs = historySnap.documents.mapNotNull { doc ->
                    val id = doc.getString("consultationId") ?: doc.id
                    val providerId = doc.getString("providerId") ?: "sadhak"
                    val sadhakName = doc.getString("sadhakName") ?: "Vedic Sadhak"
                    val sadhakTitle = doc.getString("sadhakTitle") ?: "Vedic Sadhak"
                    val type = doc.getString("type") ?: "call"
                    val status = doc.getString("status") ?: "COMPLETED"
                    val rating = doc.getLong("rating")?.toInt() ?: 0
                    val feedback = doc.getString("feedback") ?: ""
                    val tags = (doc.get("tags") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                    val duration = doc.getLong("durationSeconds")?.toInt() ?: 0
                    val createdAt = doc.getTimestamp("createdAt")
                    val amountRupees = extractChargedAmountRupees(doc)
                    ConsultationRecord(id, providerId, sadhakName, sadhakTitle, type, status, rating, feedback, tags, duration, createdAt, amountRupees)
                }

                db.collection("consultation_requests")
                    .whereEqualTo("userId", effectiveUid)
                    .orderBy("createdAt", Query.Direction.DESCENDING)
                    .limit(50)
                    .get()
                    .addOnSuccessListener { reqSnap ->
                        val reqDocs = reqSnap.documents.mapNotNull { doc ->
                            val id = doc.getString("requestId") ?: doc.id
                            if (historyDocs.any { it.id == id }) return@mapNotNull null
                            val providerId = doc.getString("providerId") ?: "sadhak"
                            val matchedSadhak = sadhaks.firstOrNull { it.id == providerId }
                            val sadhakName = matchedSadhak?.let { if (isHindi) it.nameHi else it.nameEn } ?: "Vedic Sadhak"
                            val sadhakTitle = matchedSadhak?.let { if (isHindi) it.titleHi else it.titleEn } ?: "Vedic Sadhak"
                            val type = doc.getString("type") ?: "call"
                            val status = doc.getString("status") ?: "COMPLETED"
                            val rating = doc.getLong("rating")?.toInt() ?: 0
                            val feedback = doc.getString("feedback") ?: ""
                            val tags = (doc.get("tags") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                            val duration = doc.getLong("durationSeconds")?.toInt() ?: 0
                            val createdAt = doc.getTimestamp("createdAt")
                            val amountRupees = extractChargedAmountRupees(doc)
                            ConsultationRecord(id, providerId, sadhakName, sadhakTitle, type, status, rating, feedback, tags, duration, createdAt, amountRupees)
                        }

                        historyList = (historyDocs + reqDocs)
                            .distinctBy { it.id }
                            .sortedByDescending { it.createdAt?.seconds ?: 0L }
                        isLoading = false
                        isRefreshing = false
                    }
                    .addOnFailureListener {
                        historyList = historyDocs
                            .distinctBy { it.id }
                            .sortedByDescending { it.createdAt?.seconds ?: 0L }
                        isLoading = false
                        isRefreshing = false
                    }
            }
            .addOnFailureListener {
                isLoading = false
                isRefreshing = false
            }
    }

    LaunchedEffect(userId) {
        refreshHistory()
        val effectiveUid = runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull()
            ?.takeIf { it.isNotBlank() && it != "guest_explorer" }
            ?: userId.takeIf { it.isNotBlank() && it != "guest_explorer" }
        if (!effectiveUid.isNullOrBlank()) {
            db.collection("support_tickets")
                .whereEqualTo("userId", effectiveUid)
                .whereEqualTo("type", "dispute")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .get()
                .addOnSuccessListener { snap ->
                    val statusMap = mutableMapOf<String, String>()
                    snap.documents.forEach { d ->
                        val sid = d.getString("sessionId")?.trim().orEmpty()
                        val st = d.getString("status")?.trim().orEmpty().ifBlank { "open" }
                        if (sid.isNotBlank()) statusMap[sid] = st
                    }
                    disputeStatusBySessionId = statusMap
                }
        }
    }

    val filteredList = remember(historyList, selectedTabFilter, searchQuery) {
        filterConsultationHistory(historyList, selectedTabFilter, searchQuery)
    }

    val summary = remember(historyList) {
        computeConsultationHistorySummary(historyList)
    }
    val dateFormatter = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

    val colorScheme = MaterialTheme.colorScheme
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colorScheme.background,
        topBar = {
            Surface(color = colorScheme.background) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, colorScheme.outline),
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { onBackClick() }
                            .testTag("consultation_history_back_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = context.localizedString(R.string.hist_back_cd, isHindi),
                                tint = colorScheme.onSurface,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    Text(
                        text = context.localizedString(R.string.hist_title, isHindi),
                        style = MaterialTheme.typography.titleLarge,
                        color = colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            ConsultationHistorySummaryCard(
                summary = summary,
                isHindi = isHindi
            )

            ConsultationHistorySearchBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                isHindi = isHindi
            )

            Spacer(modifier = Modifier.height(10.dp))

            val filters = listOf(
                "all" to stringResource(R.string.history_filter_all, summary.totalCount),
                "calls" to stringResource(R.string.history_filter_calls),
                "chats" to stringResource(R.string.history_filter_chats),
                "unrated" to stringResource(R.string.history_filter_pending, summary.totalCount - summary.ratedCount),
                "rated" to stringResource(R.string.history_filter_reviewed, summary.ratedCount)
            )
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filters, key = { it.first }) { (key, label) ->
                    val isSelected = selectedTabFilter == key
                    Surface(
                        shape = CircleShape,
                        color = if (isSelected) colorScheme.primary else colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, if (isSelected) colorScheme.primary else colorScheme.outline),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable { selectedTabFilter = key }
                            .testTag("history_filter_$key")
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (isSelected) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = {
                    isRefreshing = true
                    refreshHistory()
                },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
                    .testTag("history_pull_to_refresh")
            ) {
                if (isLoading) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        DevSadhakCardSkeleton()
                        DevDreamCardSkeleton()
                        DevSadhakCardSkeleton()
                    }
                } else if (filteredList.isEmpty()) {
                    val hasActiveFilters = selectedTabFilter != "all" || searchQuery.isNotBlank()
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.History,
                            contentDescription = null,
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(54.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = context.localizedString(
                                if (hasActiveFilters) R.string.hist_empty_filtered_title else R.string.hist_empty_title,
                                isHindi
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = context.localizedString(
                                if (hasActiveFilters) R.string.hist_empty_filtered_subtitle else R.string.hist_empty_subtitle,
                                isHindi
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        if (hasActiveFilters) {
                            OutlinedButton(
                                onClick = {
                                    selectedTabFilter = "all"
                                    searchQuery = ""
                                },
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("history_clear_filters_button")
                            ) {
                                Text(
                                    text = context.localizedString(R.string.hist_clear_filters_cta, isHindi),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        } else {
                            OutlinedButton(
                                onClick = { refreshHistory() },
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("history_retry_button")
                            ) {
                                Text(
                                    text = context.localizedString(R.string.hist_refresh, isHindi),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 32.dp)
                    ) {
                        items(filteredList, key = { it.id }) { record ->
                            val matchedSadhak = sadhaks.firstOrNull { it.id == record.providerId }
                            ConsultationHistoryCard(
                                record = record,
                                dateFormatter = dateFormatter,
                                disputeStatusLabel = disputeStatusBySessionId[record.id]?.let(::localizeDisputeStatus),
                                isHindi = isHindi,
                                canReconsult = onReconsultClick != null && matchedSadhak != null,
                                onReconsultClick = {
                                    if (matchedSadhak != null && onReconsultClick != null) {
                                        val sessionType = if (record.type.lowercase(Locale.ROOT) == "chat") "chat" else "call"
                                        onReconsultClick(matchedSadhak, sessionType)
                                    } else {
                                        Toast.makeText(
                                            context,
                                            context.localizedString(R.string.hist_reconsult_unavailable, isHindi),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                onRateClick = { sessionToReview = record },
                                onReportProblemClick = {
                                    disputeReason = "did_not_start"
                                    disputeNote = ""
                                    disputeRecord = record
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    sessionToReview?.let { rec ->
        val defaultSadhakName = context.localizedString(R.string.hist_default_sadhak, isHindi)
        val matchedSadhak = sadhaks.firstOrNull { it.id == rec.providerId } ?: SadhakItem(
            id = rec.providerId,
            nameHi = rec.sadhakName.ifBlank { defaultSadhakName },
            nameEn = rec.sadhakName.ifBlank { defaultSadhakName },
            titleHi = rec.sadhakTitle.ifBlank { defaultSadhakName },
            titleEn = rec.sadhakTitle.ifBlank { defaultSadhakName }
        )

        PostConsultationReviewDialog(
            sadhak = matchedSadhak,
            consultationId = rec.id,
            sessionType = rec.type,
            durationSeconds = rec.durationSeconds,
            isHindi = isHindi,
            userId = userId,
            userName = "",
            onDismiss = { sessionToReview = null },
            onSubmitSuccess = {
                sessionToReview = null
                refreshHistory()
            }
        )
    }

    disputeRecord?.let { target ->
        ConsultationDisputeDialog(
            disputeReasons = disputeReasons,
            selectedReason = disputeReason,
            disputeNote = disputeNote,
            localizeReason = { localizeDisputeReason(it) },
            onSelectReason = { disputeReason = it },
            onNoteChange = { disputeNote = it },
            onDismiss = { disputeRecord = null },
            onSubmit = {
                val currentUid = FirebaseAuth.getInstance().currentUser?.uid
                if (currentUid.isNullOrBlank()) {
                    Toast.makeText(
                        context,
                        context.getString(R.string.history_dispute_sign_in_required),
                        Toast.LENGTH_SHORT
                    ).show()
                    return@ConsultationDisputeDialog
                }
                val ticket = hashMapOf(
                    "type" to "dispute",
                    "sessionId" to target.id,
                    "providerId" to target.providerId,
                    "userId" to currentUid,
                    "reason" to disputeReason,
                    "note" to disputeNote.take(500),
                    "status" to "open",
                    "createdAt" to FieldValue.serverTimestamp()
                )
                db.collection("support_tickets").add(ticket)
                    .addOnSuccessListener {
                        disputeStatusBySessionId = disputeStatusBySessionId + (target.id to "open")
                        disputeStatusMessage = context.getString(R.string.history_dispute_success)
                        disputeRecord = null
                    }
                    .addOnFailureListener { e ->
                        Log.w("ConsultationHistory", "Failed to submit dispute", e)
                        Toast.makeText(
                            context,
                            context.localizedString(R.string.history_dispute_submit_failed, isHindi),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
            }
        )
    }

    if (disputeStatusMessage != null) {
        AlertDialog(
            onDismissRequest = { disputeStatusMessage = null },
            title = { Text(stringResource(R.string.history_dispute_status_title), fontWeight = FontWeight.Bold) },
            text = { Text(disputeStatusMessage ?: "") },
            confirmButton = {
                Button(onClick = { disputeStatusMessage = null }) {
                    Text(stringResource(R.string.history_dispute_ok))
                }
            }
        )
    }
}
