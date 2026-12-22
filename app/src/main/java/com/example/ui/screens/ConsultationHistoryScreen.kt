package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.History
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.*
import com.example.ui.components.PostConsultationReviewDialog
import com.example.ui.models.SadhakItem
import com.example.utils.DateTimeUtils
import com.example.utils.FirestoreProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.Query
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
    val createdAt: com.google.firebase.Timestamp? = null
)

@Composable
fun ConsultationHistoryScreen(
    userId: String,
    onBackClick: () -> Unit,
    sadhaks: List<SadhakItem> = emptyList(),
    isHindi: Boolean = true,
    modifier: Modifier = Modifier
) {
    BackHandler { onBackClick() }
    com.example.security.SecureScreenEffect(enabled = true)

    val context = LocalContext.current
    val db = remember { FirestoreProvider.get(context) }
    var historyList by remember { mutableStateOf<List<ConsultationRecord>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var selectedTabFilter by remember { mutableStateOf("all") }

    // Dialog state for reviewing past unrated sessions
    var sessionToReview by remember { mutableStateOf<ConsultationRecord?>(null) }
    var disputeRecord by remember { mutableStateOf<ConsultationRecord?>(null) }
    var disputeReason by remember { mutableStateOf("Session did not start") }
    var disputeNote by remember { mutableStateOf("") }
    var disputeStatusMessage by remember { mutableStateOf<String?>(null) }
    var isSubmittingDispute by remember { mutableStateOf(false) }
    val disputeReasons = listOf("Session did not start", "Poor quality", "Wrong charge", "Other")
    val resolvedAuthUid = remember(userId) {
        runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull()
            ?.takeIf { it.isNotBlank() && it != "guest_explorer" }
            ?: userId.takeIf { it.isNotBlank() && it != "guest_explorer" }
    }

    fun refreshHistory() {
        val effectiveUid = runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull()
            ?.takeIf { it.isNotBlank() && it != "guest_explorer" }
            ?: userId.takeIf { it.isNotBlank() && it != "guest_explorer" }
        if (effectiveUid.isNullOrBlank()) {
            historyList = emptyList()
            isLoading = false
            return
        }

        isLoading = true
        // Fetch from consultation_history (which contains submitted ratings)
        db.collection("consultation_history")
            .whereEqualTo("userId", effectiveUid)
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
                    ConsultationRecord(id, providerId, sadhakName, sadhakTitle, type, status, rating, feedback, tags, duration, createdAt)
                }

                // Also fetch from consultation_requests to catch any sessions not yet reviewed
                db.collection("consultation_requests")
                    .whereEqualTo("userId", effectiveUid)
                    .get()
                    .addOnSuccessListener { reqSnap ->
                        val reqDocs = reqSnap.documents.mapNotNull { doc ->
                            val id = doc.getString("requestId") ?: doc.id
                            // If this id is already in historyDocs, skip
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
                            ConsultationRecord(id, providerId, sadhakName, sadhakTitle, type, status, rating, feedback, tags, duration, createdAt)
                        }

                        val merged = (historyDocs + reqDocs)
                            .distinctBy { it.id }
                            .sortedByDescending { it.createdAt?.seconds ?: 0L }
                        historyList = merged
                        isLoading = false
                    }
                    .addOnFailureListener {
                        historyList = historyDocs
                            .distinctBy { it.id }
                            .sortedByDescending { it.createdAt?.seconds ?: 0L }
                        isLoading = false
                    }
            }
            .addOnFailureListener {
                isLoading = false
            }
    }

    LaunchedEffect(userId) {
        refreshHistory()
    }

    val filteredList = remember(historyList, selectedTabFilter) {
        when (selectedTabFilter) {
            "calls" -> historyList.filter { it.type.lowercase(Locale.getDefault()) == "call" }
            "chats" -> historyList.filter { it.type.lowercase(Locale.getDefault()) == "chat" }
            "unrated" -> historyList.filter { it.rating == 0 }
            "rated" -> historyList.filter { it.rating > 0 }
            else -> historyList
        }
    }

    val totalCount = historyList.size
    val ratedCount = historyList.count { it.rating > 0 }
    val avgRating = if (ratedCount > 0) {
        String.format(Locale.US, "%.1f", historyList.filter { it.rating > 0 }.map { it.rating }.average())
    } else "—"
    val dateFormatter = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

    val colorScheme = MaterialTheme.colorScheme
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colorScheme.background,
        topBar = {
            Surface(
                color = colorScheme.surface,
                shadowElevation = 1.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colorScheme.surface,
                        border = BorderStroke(1.dp, colorScheme.outlineVariant),
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { onBackClick() }
                            .testTag("consultation_history_back_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Text(
                        text = if (isHindi) "परामर्श इतिहास व समीक्षाएं" else "Consultation History & Reviews",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.size(48.dp))
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Summary Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                border = BorderStroke(1.dp, colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$totalCount",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.primary
                        )
                        Text(
                            text = if (isHindi) "कुल परामर्श" else "Total Sessions",
                            fontSize = 11.5.sp,
                            color = colorScheme.onSurfaceVariant
                        )
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(30.dp)
                            .background(colorScheme.outlineVariant)
                    )

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$ratedCount",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.secondary
                        )
                        Text(
                            text = if (isHindi) "समीक्षा दर्ज" else "Reviews Given",
                            fontSize = 11.5.sp,
                            color = colorScheme.onSurfaceVariant
                        )
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(30.dp)
                            .background(colorScheme.outlineVariant)
                    )

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = avgRating,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.onSurface
                            )
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = if (isHindi) "औसत रेटिंग" else "Average Rating",
                            fontSize = 11.5.sp,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Filter Tabs
            val filters = listOf(
                "all" to stringResource(R.string.history_filter_all, totalCount),
                "calls" to stringResource(R.string.history_filter_calls),
                "chats" to stringResource(R.string.history_filter_chats),
                "unrated" to stringResource(R.string.history_filter_pending, totalCount - ratedCount),
                "rated" to stringResource(R.string.history_filter_reviewed, ratedCount)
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
                        shape = RoundedCornerShape(20.dp),
                        color = if (isSelected) colorScheme.primary else colorScheme.surface,
                        border = BorderStroke(1.dp, if (isSelected) colorScheme.primary else colorScheme.outlineVariant),
                        modifier = Modifier
                            .clickable { selectedTabFilter = key }
                            .testTag("history_filter_$key")
                    ) {
                        Text(
                            text = label,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Main List
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
            ) {
                if (isLoading) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        com.example.ui.components.DevSadhakCardSkeleton()
                        com.example.ui.components.DevDreamCardSkeleton()
                        com.example.ui.components.DevSadhakCardSkeleton()
                    }
                } else if (filteredList.isEmpty()) {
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
                            text = if (isHindi) "कोई परामर्श रिकॉर्ड नहीं मिला" else "No consultation records found",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isHindi)
                                "जब आप साधक से कॉल या चैट पर बात करेंगे, उसका विवरण व समीक्षा यहाँ दिखेगी।"
                            else
                                "Your calls and chat consultations with spiritual mentors will appear here.",
                            fontSize = 13.sp,
                            color = colorScheme.onSurfaceVariant,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        OutlinedButton(
                            onClick = { refreshHistory() },
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("history_retry_button")
                        ) {
                            Text(
                                text = if (isHindi) "दोबारा लोड करें" else "Refresh",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 32.dp)
                    ) {
                        items(filteredList, key = { it.id }) { record ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("history_record_${record.id}"),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                                border = BorderStroke(1.dp, colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = colorScheme.primaryContainer,
                                            modifier = Modifier.size(42.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = if (record.type.lowercase() == "chat") Icons.AutoMirrored.Outlined.Chat else Icons.Outlined.Phone,
                                                    contentDescription = null,
                                                    tint = colorScheme.primary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.width(12.dp))

                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = record.sadhakName.ifBlank { "Sadhak #${record.providerId.take(6)}" },
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = colorScheme.onSurface
                                            )
                                            Text(
                                                text = record.sadhakTitle.ifBlank { record.type.uppercase() },
                                                fontSize = 11.5.sp,
                                                color = colorScheme.onSurfaceVariant
                                            )
                                        }

                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = colorScheme.surfaceContainerHigh
                                        ) {
                                            Text(
                                                text = record.type.uppercase(),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))
                                    HorizontalDivider(color = colorScheme.outlineVariant)
                                    Spacer(modifier = Modifier.height(10.dp))

                                    // Rating & Review Section
                                    if (record.rating > 0) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                for (i in 1..5) {
                                                    Icon(
                                                        imageVector = if (i <= record.rating) Icons.Filled.Star else Icons.Outlined.Star,
                                                        contentDescription = null,
                                                        tint = if (i <= record.rating) colorScheme.primary else colorScheme.outline,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "${record.rating}.0 / 5",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = colorScheme.secondary
                                                )
                                            }

                                            if (record.createdAt != null) {
                                                val sdf = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
                                                Text(
                                                    text = sdf.format(record.createdAt.toDate()),
                                                    fontSize = 11.sp,
                                                    color = colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }

                                        if (record.tags.isNotEmpty()) {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                record.tags.take(3).forEach { tag ->
                                                    Surface(
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = colorScheme.secondaryContainer
                                                    ) {
                                                        Text(
                                                            text = "#$tag",
                                                            fontSize = 11.sp,
                                                            color = colorScheme.onSecondaryContainer,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        if (record.feedback.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = colorScheme.surfaceContainerLow,
                                                border = BorderStroke(1.dp, colorScheme.outlineVariant),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = "\"${record.feedback}\"",
                                                    fontSize = 12.sp,
                                                    color = colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.padding(10.dp)
                                                )
                                            }
                                        }
                                    } else {
                                        // Unrated session: Call to action button to rate and review!
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = if (isHindi) "सत्र की समीक्षा अभी बाकी है" else "Session unrated",
                                                fontSize = 12.sp,
                                                color = colorScheme.onSurfaceVariant
                                            )

                                            Button(
                                                onClick = { sessionToReview = record },
                                                colors = ButtonDefaults.buttonColors(containerColor = colorScheme.primary),
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                modifier = Modifier.testTag("rate_session_btn_${record.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Star,
                                                    contentDescription = null,
                                                    tint = colorScheme.secondaryContainer,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = if (isHindi) "रेटिंग दें" else "Rate & Review",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))
                                    HorizontalDivider(color = colorScheme.outlineVariant)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable {
                                                    disputeReason = "Session did not start"
                                                    disputeNote = ""
                                                    disputeRecord = record
                                                }
                                                .padding(horizontal = 6.dp)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.history_report_problem),
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = colorScheme.primary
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

    // Modal review dialog when user clicks "Rate & Review" on an unrated session
    sessionToReview?.let { rec ->
        val matchedSadhak = sadhaks.firstOrNull { it.id == rec.providerId } ?: SadhakItem(
            id = rec.providerId,
            nameHi = rec.sadhakName.ifBlank { "साधक" },
            nameEn = rec.sadhakName.ifBlank { "Vedic Sadhak" },
            titleHi = rec.sadhakTitle.ifBlank { "वैदिक Sadhak" },
            titleEn = rec.sadhakTitle.ifBlank { "Vedic Sadhak" }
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
        AlertDialog(
            onDismissRequest = { disputeRecord = null },
            title = { Text(stringResource(R.string.history_dispute_title), fontWeight = FontWeight.Bold, fontSize = 18.sp) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .imePadding(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(stringResource(R.string.history_dispute_select_reason), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    disputeReasons.forEach { r ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { disputeReason = r }
                                .padding(vertical = 2.dp)
                        ) {
                            RadioButton(selected = disputeReason == r, onClick = { disputeReason = r })
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(r, fontSize = 13.5.sp)
                        }
                    }
                    OutlinedTextField(
                        value = disputeNote,
                        onValueChange = { if (it.length <= 500) disputeNote = it },
                        placeholder = { Text(stringResource(R.string.history_dispute_placeholder), fontSize = 12.sp) },
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("${disputeNote.length}/500", fontSize = 11.sp, color = Color.Gray, modifier = Modifier.align(Alignment.End))
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val currentUid = FirebaseAuth.getInstance().currentUser?.uid
                        if (currentUid.isNullOrBlank()) {
                            android.widget.Toast.makeText(
                                context,
                                context.getString(R.string.history_dispute_sign_in_required),
                                android.widget.Toast.LENGTH_SHORT
                            ).show()
                            return@Button
                        }
                        val ticket = hashMapOf(
                            "type" to "dispute",
                            "sessionId" to target.id,
                            "providerId" to target.providerId,
                            "userId" to currentUid,
                            "reason" to disputeReason,
                            "note" to disputeNote.take(500),
                            "status" to "open",
                            "createdAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()
                        )
                        db.collection("support_tickets").add(ticket)
                            .addOnSuccessListener {
                                disputeStatusMessage = context.getString(R.string.history_dispute_success)
                                disputeRecord = null
                            }
                            .addOnFailureListener { e ->
                                android.util.Log.w("ConsultationHistory", "Failed to submit dispute", e)
                                android.widget.Toast.makeText(
                                    context,
                                    if (isHindi) "विवाद अभी दर्ज नहीं हो सका। कृपया पुनः प्रयास करें।"
                                    else "Could not submit dispute right now. Please try again.",
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                            }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary)
                ) {
                    Text(stringResource(R.string.history_dispute_submit))
                }
            },
            dismissButton = {
                TextButton(onClick = { disputeRecord = null }) {
                    Text(stringResource(R.string.history_dispute_cancel))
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
