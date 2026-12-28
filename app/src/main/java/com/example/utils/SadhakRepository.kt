package com.example.utils

import android.content.Context
import android.util.Log
import com.example.ui.models.SadhakItem
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

object SadhakRepository {
    private const val TAG = "SadhakRepository"
    private const val HEARTBEAT_STALE_MS = 2_100_000L
    private val parseScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /**
     * Real-time listener for Sadhaks across `sadhaks` and `providers` collections
     * (merging both the named database and default database if present).
     */
    fun observeOnlineSadhaks(
        context: Context?,
        onUpdate: (List<SadhakItem>) -> Unit,
        onError: (Exception) -> Unit = {}
    ): ListenerRegistration {
        return observeSadhaksInternal(
            context = context,
            onlyOnline = true,
            emptyRatingWhenZero = false,
            onUpdate = onUpdate,
            onError = onError
        )
    }

    /**
     * Approved + verified online sadhaks (for the topic-FAQ
     * "साधक चुनें" list).
     */
    fun observeApprovedSadhaks(
        context: Context?,
        onUpdate: (List<SadhakItem>) -> Unit,
        onError: (Exception) -> Unit = {}
    ): ListenerRegistration {
        return observeSadhaksInternal(
            context = context,
            onlyOnline = true,
            emptyRatingWhenZero = true,
            onUpdate = onUpdate,
            onError = onError
        )
    }

    /**
     * All approved sadhaks (online first, then offline) for Home and Directory listings.
     */
    fun observeAllApprovedSadhaks(
        context: Context?,
        onUpdate: (List<SadhakItem>) -> Unit,
        onError: (Exception) -> Unit = {}
    ): ListenerRegistration {
        return observeSadhaksInternal(
            context = context,
            onlyOnline = false,
            emptyRatingWhenZero = true,
            onUpdate = { list ->
                onUpdate(list.sortedByDescending { it.isOnline })
            },
            onError = onError
        )
    }

    private fun observeSadhaksInternal(
        context: Context?,
        onlyOnline: Boolean,
        emptyRatingWhenZero: Boolean,
        onUpdate: (List<SadhakItem>) -> Unit,
        onError: (Exception) -> Unit
    ): ListenerRegistration {
        val namedDb = FirestoreProvider.get(context)

        var namedSadhakDocs: Map<String, DocumentSnapshot> = emptyMap()
        var namedProviderDocs: Map<String, DocumentSnapshot> = emptyMap()
        val emitGeneration = AtomicLong(0L)

        fun emitMerged() {
            val sDocs = namedSadhakDocs
            val pDocs = namedProviderDocs
            val gen = emitGeneration.incrementAndGet()
            parseScope.launch {
                val allIds = (sDocs.keys + pDocs.keys).distinct()
                val parsed = allIds.mapNotNull { id ->
                    parseMergedSadhak(
                        docId = id,
                        sadhakDoc = sDocs[id],
                        providerDoc = pDocs[id],
                        onlyOnline = onlyOnline,
                        emptyRatingWhenZero = emptyRatingWhenZero
                    )
                }
                val finalItems = (if (onlyOnline) parsed.filter { it.isOnline } else parsed)
                    .sortedWith(
                        compareByDescending<SadhakItem> { it.isOnline }
                            .thenByDescending { it.rating.toDoubleOrNull() ?: 0.0 }
                    )
                if (gen == emitGeneration.get()) {
                    withContext(Dispatchers.Main) {
                        if (gen == emitGeneration.get()) {
                            onUpdate(finalItems)
                        }
                    }
                }
            }
        }

        val namedSadhaksReg = namedDb.collection("sadhaks")
            .whereEqualTo("status", "APPROVED")
            .limit(100)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "Error listening to named sadhaks", error)
                    if (namedProviderDocs.isEmpty()) {
                        onError(error)
                    }
                    return@addSnapshotListener
                }
                namedSadhakDocs = snapshot?.documents?.associateBy { it.id } ?: emptyMap()
                emitMerged()
            }

        var namedProvidersReg: ListenerRegistration? = null

        fun attachProviderListeners() {
            val uid = FirebaseAuth.getInstance().currentUser?.uid
            namedProvidersReg?.remove()
            namedProvidersReg = null
            if (uid.isNullOrBlank()) {
                namedProviderDocs = emptyMap()
                emitMerged()
                return
            }
            namedProvidersReg = namedDb.collection("providers").document(uid)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.w(TAG, "Error listening to self provider profile", error)
                        return@addSnapshotListener
                    }
                    namedProviderDocs = if (snapshot != null && snapshot.exists()) {
                        mapOf(snapshot.id to snapshot)
                    } else {
                        emptyMap()
                    }
                    emitMerged()
                }
        }

        val auth = FirebaseAuth.getInstance()
        val authListener = FirebaseAuth.AuthStateListener {
            attachProviderListeners()
        }
        auth.addAuthStateListener(authListener)
        attachProviderListeners()

        return ListenerRegistration {
            emitGeneration.incrementAndGet()
            auth.removeAuthStateListener(authListener)
            namedSadhaksReg.remove()
            namedProvidersReg?.remove()
        }
    }

    private fun parseMergedSadhak(
        docId: String,
        sadhakDoc: DocumentSnapshot?,
        providerDoc: DocumentSnapshot?,
        onlyOnline: Boolean,
        emptyRatingWhenZero: Boolean
    ): SadhakItem? {
        val primary = providerDoc ?: sadhakDoc ?: return null
        val secondary = if (primary === providerDoc) sadhakDoc else providerDoc

        fun str(key: String): String? {
            val v1 = primary.get(key)?.toString()?.trim()?.takeIf { it.isNotBlank() && it != "null" }
            if (v1 != null) return v1
            return secondary?.get(key)?.toString()?.trim()?.takeIf { it.isNotBlank() && it != "null" }
        }

        fun bool(key: String): Boolean? {
            fun readBool(doc: DocumentSnapshot?): Boolean? {
                if (doc == null) return null
                val raw = doc.get(key) ?: return null
                return when (raw) {
                    is Boolean -> raw
                    is String -> when {
                        raw.equals("true", ignoreCase = true) || raw.equals("yes", ignoreCase = true) || raw == "1" -> true
                        raw.equals("false", ignoreCase = true) || raw.equals("no", ignoreCase = true) || raw == "0" -> false
                        else -> null
                    }
                    is Number -> raw.toInt() != 0
                    else -> null
                }
            }
            return readBool(primary) ?: readBool(secondary)
        }

        fun numLong(key: String): Long? {
            fun readNum(doc: DocumentSnapshot?): Long? {
                if (doc == null) return null
                val raw = doc.get(key) ?: return null
                return when (raw) {
                    is Number -> raw.toLong()
                    is String -> raw.trim().replace(Regex("[^0-9.]"), "").toDoubleOrNull()?.toLong()
                    else -> null
                }
            }
            return readNum(primary) ?: readNum(secondary)
        }

        // Exclude blocked, disabled, suspended, rejected, or pending-deletion providers
        if (bool("blocked") == true || bool("disabled") == true || bool("deletionPending") == true) {
            return null
        }
        if (bool("suspended") == true || bool("isSuspended") == true ||
            str("accountStatus")?.equals("suspended", ignoreCase = true) == true
        ) {
            return null
        }
        val statusStr = str("status")
        if (statusStr?.equals("REJECTED", ignoreCase = true) == true) {
            return null
        }

        // Profile approved/valid check:
        // Include any document in `sadhaks` or any non-rejected provider profile in `providers`.
        val inPublicSadhaks = sadhakDoc != null && sadhakDoc.exists()
        val inProviders = providerDoc != null && providerDoc.exists()
        val isApproved = inPublicSadhaks ||
            bool("approved") == true ||
            bool("isApproved") == true ||
            statusStr?.equals("APPROVED", ignoreCase = true) == true ||
            str("verificationStatus")?.equals("verified", ignoreCase = true) == true ||
            bool("isVerified") == true ||
            bool("verified") == true
        if (!isApproved && !inProviders) return null

        val isVerified = isApproved && (bool("isVerified") == true || bool("verified") == true)

        fun parseOnlineBool(doc: DocumentSnapshot?, key: String): Boolean? {
            if (doc == null) return null
            return when (val r = doc.get(key)) {
                is Boolean -> r
                is String -> when {
                    r.equals("true", ignoreCase = true) ||
                        r.equals("online", ignoreCase = true) ||
                        r.equals("available", ignoreCase = true) ||
                        r == "1" -> true
                    r.equals("false", ignoreCase = true) ||
                        r.equals("offline", ignoreCase = true) ||
                        r.equals("unavailable", ignoreCase = true) ||
                        r == "0" -> false
                    else -> null
                }
                is Number -> r.toInt() != 0
                else -> null
            }
        }

        fun parseTimestampMillis(doc: DocumentSnapshot?, key: String): Long? {
            if (doc == null) return null
            return when (val raw = doc.get(key)) {
                is com.google.firebase.Timestamp -> raw.toDate().time
                is java.util.Date -> raw.time
                is Number -> {
                    val value = raw.toLong()
                    when {
                        value <= 0L -> null
                        value < 1_000_000_000_000L -> value * 1_000L
                        else -> value
                    }
                }
                is String -> raw.trim().toLongOrNull()?.let { value ->
                    when {
                        value <= 0L -> null
                        value < 1_000_000_000_000L -> value * 1_000L
                        else -> value
                    }
                }
                else -> null
            }
        }

        // Prioritize the public `sadhaks/{uid}` document so live availability toggles from DevSadhak
        // take immediate effect (`isOnline == true && isAvailable != false`).
        val sOnline = parseOnlineBool(sadhakDoc, "isOnline")
        val pOnline = parseOnlineBool(providerDoc, "isOnline")
        val explicitOnline = sOnline ?: pOnline ?: false

        val sAvail = parseOnlineBool(sadhakDoc, "isAvailable")
        val pAvail = parseOnlineBool(providerDoc, "isAvailable")
        val explicitAvailable = sAvail ?: pAvail

        // Treat stale sessions as offline if a heartbeat / lastSeen / lastActive timestamp is present and older than 35 minutes (HEARTBEAT_STALE_MS).
        val latestHeartbeatMs = listOfNotNull(
            parseTimestampMillis(sadhakDoc, "lastHeartbeatAt"),
            parseTimestampMillis(providerDoc, "lastHeartbeatAt"),
            parseTimestampMillis(sadhakDoc, "lastSeenAt"),
            parseTimestampMillis(providerDoc, "lastSeenAt"),
            parseTimestampMillis(sadhakDoc, "lastActiveAt"),
            parseTimestampMillis(providerDoc, "lastActiveAt")
        ).maxOrNull()
        val isHeartbeatFresh = latestHeartbeatMs == null ||
            (System.currentTimeMillis() - latestHeartbeatMs) <= HEARTBEAT_STALE_MS

        val isOnline = (explicitOnline == true && explicitAvailable != false && isHeartbeatFresh)

        if (onlyOnline && !isOnline) {
            return null
        }

        val name = str("name")
            ?: str("displayName")
            ?: str("fullName")
            ?: str("sadhakName")
            ?: str("nameHi")
            ?: str("nameEn")
            ?: "वैदिक Sadhak"
        val nameHi = str("nameHi") ?: name
        val nameEn = str("nameEn") ?: str("displayName") ?: name

        val specsList = (primary.get("specialities") as? List<*>)
            ?: (secondary?.get("specialities") as? List<*>)
            ?: (primary.get("specializations") as? List<*>)
            ?: (secondary?.get("specializations") as? List<*>)
            ?: (primary.get("categories") as? List<*>)
            ?: (secondary?.get("categories") as? List<*>)
            ?: (primary.get("skills") as? List<*>)
            ?: (secondary?.get("skills") as? List<*>)
        val specsSummary = specsList?.mapNotNull { it?.toString()?.trim()?.takeIf(String::isNotEmpty) }
            ?.joinToString(", ")
            ?.takeIf { it.isNotBlank() }

        val title = str("title")
            ?: str("specialization")
            ?: str("expertise")
            ?: str("category")
            ?: specsSummary
            ?: str("titleHi")
            ?: ""
        val titleHi = str("titleHi") ?: title
        val titleEn = str("titleEn") ?: title

        val ratingVal = primary.get("rating") ?: secondary?.get("rating")
        val ratingStr = when (ratingVal) {
            is Number -> {
                val d = ratingVal.toDouble()
                if (d > 0.0) String.format(Locale.US, "%.1f", d) else ""
            }
            is String -> {
                val d = ratingVal.trim().toDoubleOrNull()
                if (d != null && d > 0.0) String.format(Locale.US, "%.1f", d) else ""
            }
            else -> ""
        }

        val expYears = numLong("experienceYears") ?: numLong("experience")
        val exp = str("experience")
            ?.let { if (it.all { c -> c.isDigit() }) "${it}+ वर्ष अनुभव" else it }
            ?: str("experienceHi")
            ?: expYears?.let { "${it}+ वर्ष अनुभव" }
            ?: ""
        val expEn = str("experienceEn")
            ?: expYears?.let { "${it}+ yrs" }
            ?: exp

        val bio = str("bio")
            ?: str("description")
            ?: str("about")
            ?: ""

        val initialHi = nameHi.firstOrNull()?.toString() ?: "सा"
        val initialEn = nameEn.firstOrNull()?.uppercase() ?: "S"

        val rawChatPrice = (numLong("chatPricePerMin")
            ?: numLong("chatRate")
            ?: numLong("chatPrice")
            ?: numLong("rate")
            ?: numLong("price")
            ?: numLong("perMinRate")
            ?: numLong("consultationFee")
            ?: 0L).toInt()
        val rawCallPrice = (numLong("callPricePerMin")
            ?: numLong("callRate")
            ?: numLong("callPrice")
            ?: numLong("rate")
            ?: numLong("price")
            ?: numLong("perMinRate")
            ?: numLong("consultationFee")
            ?: 0L).toInt()
        val rawSessionPrice = (numLong("sessionPrice30Min") ?: numLong("sessionPrice") ?: 0L).toInt()
        val sessionPrice = if (rawSessionPrice <= 0) 0 else Pricing.clampSession30Price(rawSessionPrice)

        val chatPrice = Pricing.clampPerMinRate(
            if (rawChatPrice <= 0 && rawCallPrice <= 0) 15 else if (rawChatPrice <= 0) rawCallPrice else rawChatPrice
        )
        val callPrice = Pricing.clampPerMinRate(
            if (rawCallPrice <= 0 && rawChatPrice <= 0) 20 else if (rawCallPrice <= 0) rawChatPrice else rawCallPrice
        )

        val feeSummary = when {
            chatPrice > 0 -> "₹$chatPrice / min"
            callPrice > 0 -> "₹$callPrice / min"
            sessionPrice > 0 -> "₹$sessionPrice"
            else -> ""
        }

        val resolvedId = str("sadhakId") ?: str("providerId") ?: docId

        fun extractPhotoString(doc: DocumentSnapshot?, key: String): String? {
            if (doc == null) return null
            val raw = doc.get(key) ?: return null
            val rawStr = when (raw) {
                is String -> raw
                is Map<*, *> -> (raw["url"] ?: raw["downloadUrl"] ?: raw["uri"] ?: raw["path"])?.toString()
                else -> raw.toString()
            }?.trim() ?: return null
            if (rawStr.isBlank() ||
                rawStr.equals("null", ignoreCase = true) ||
                rawStr.equals("undefined", ignoreCase = true) ||
                rawStr.startsWith("avatar_", ignoreCase = true)
            ) {
                return null
            }
            return rawStr
        }

        val photoCandidateKeys = listOf(
            "photoUrl",
            "photo",
            "avatarUrl",
            "profilePicUrl",
            "profileImageUrl",
            "profilePhotoUrl",
            "profilePhoto",
            "imageUrl",
            "picUrl",
            "avatar",
            "photoPath"
        )
        val candidatePhotoValues = buildList {
            for (key in photoCandidateKeys) {
                extractPhotoString(primary, key)?.let { add(it) }
                extractPhotoString(secondary, key)?.let { add(it) }
            }
        }
        val resolvedPhotoUrl = candidatePhotoValues.firstOrNull {
            it.startsWith("https://", ignoreCase = true) ||
                it.startsWith("data:image", ignoreCase = true)
        } ?: candidatePhotoValues.firstOrNull {
            it.startsWith("gs://", ignoreCase = true) || it.contains("/")
        } ?: ""

        fun extractLanguages(doc: DocumentSnapshot?): List<String> {
            if (doc == null) return emptyList()
            val raw = doc.get("languages")
                ?: doc.get("spokenLanguages")
                ?: doc.get("language")
                ?: return emptyList()
            val items = when (raw) {
                is List<*> -> raw.mapNotNull { it?.toString()?.trim()?.takeIf { s -> s.isNotEmpty() } }
                is String -> raw.split(",", "|", "/", "•").map { it.trim() }.filter { it.isNotEmpty() }
                else -> emptyList()
            }
            return items.distinctBy { it.lowercase() }
        }
        val resolvedLanguages = extractLanguages(primary).ifEmpty { extractLanguages(secondary) }

        return SadhakItem(
            id = resolvedId,
            nameHi = nameHi,
            nameEn = nameEn,
            titleHi = titleHi,
            titleEn = titleEn,
            experienceHi = exp,
            experienceEn = expEn,
            rating = ratingStr,
            initialHi = initialHi,
            initialEn = initialEn,
            isVerified = isVerified,
            isOnline = isOnline,
            consultationFee = feeSummary,
            bio = bio,
            phone = "",
            chatPricePerMin = chatPrice,
            callPricePerMin = callPrice,
            sessionPrice30Min = sessionPrice,
            photoUrl = resolvedPhotoUrl,
            languages = resolvedLanguages
        )
    }
}
