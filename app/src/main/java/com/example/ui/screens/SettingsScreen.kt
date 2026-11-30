package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.models.ALL_AVATAR_OPTIONS
import com.example.ui.models.getAvatarById
import com.example.ui.theme.*
import com.example.ui.components.DevLogoIcon
import com.example.utils.FirestoreProvider
import com.example.utils.HapticFeedbackHelper
import com.example.utils.UserManager
import com.example.utils.UserSession
import com.example.utils.WalletRepository
import com.example.utils.DisclaimerContent
import com.example.utils.MyFirebaseMessagingService
import com.google.firebase.auth.FirebaseAuth

data class VedicMantraItem(
    val id: String,
    val titleHi: String,
    val deityHi: String,
    val shloka: String,
    val meaningHi: String,
    val benefitHi: String,
    val symbol: String = "",
    val defaultSaved: Boolean = false
)

val DEFAULT_VEDIC_MANTRAS = listOf(
    VedicMantraItem(
        id = "mantra_mahamrityunjaya",
        titleHi = "महामृत्युंजय मंत्र",
        deityHi = "भगवान शिव",
        shloka = "ॐ त्र्यम्बकं यजामहे सुगन्धिं पुष्टिवर्धनम्।\nउर्वारुकमिव बन्धनान्मृत्योर्मुक्षीय मामृतात्॥",
        meaningHi = "हम त्रिनेत्रधारी सुगंधित व पुष्टि करने वाले भगवान शिव की वंदना करते हैं। जिस प्रकार पका हुआ खरबूजा बेल से मुक्त होता है, वैसे ही हम मृत्यु व भय से मुक्त होकर अमरता प्राप्त करें।",
        benefitHi = "आरोग्य, अकाल मृत्यु से सुरक्षा, भय मुक्ति एवं मानसिक शांति।",
        symbol = "",
        defaultSaved = true
    ),
    VedicMantraItem(
        id = "mantra_gayatri",
        titleHi = "गायत्री महामंत्र",
        deityHi = "सविता देव (सूर्य)",
        shloka = "ॐ भूर्भुवः स्वः तत्सवितुर्वरेण्यं\nभर्गो देवस्य धीमहि धियो यो नः प्रचोदयात्॥",
        meaningHi = "उस प्राणस्वरूप, दुःखनिवारक, सुखदाता, श्रेष्ठ, तेजस्वी परमपिता परमात्मा के तेज को हम अपनी बुद्धि में धारण करें, जो हमारी बुद्धि को सत्कर्मों की ओर प्रेरित करे।",
        benefitHi = "बुद्धि, तेज, सकारात्मक ऊर्जा, एकाग्रता एवं पाप निवारण।",
        symbol = "",
        defaultSaved = true
    ),
    VedicMantraItem(
        id = "mantra_ganesh",
        titleHi = "श्री गणेश संकट नाशन मंत्र",
        deityHi = "प्रथम पूज्य श्री गणेश",
        shloka = "ॐ गं गणपतये नमः।\nवक्रतुण्ड महाकाय सूर्यकोटि समप्रभ।\nनिर्विघ्नं कुरु मे देव सर्वकार्येषु सर्वदा॥",
        meaningHi = "हे विशाल शरीर वाले, करोड़ सूर्यों के समान तेजस्वी महाप्रतापी भगवान गणेश! आप मेरे सभी कार्यों को बिना किसी विघ्न के सदैव पूर्ण करें।",
        benefitHi = "समस्त विघ्न-बाधाओं का शमन, व्यापार व अध्ययन में सफलता।",
        symbol = "",
        defaultSaved = false
    ),
    VedicMantraItem(
        id = "mantra_lakshmi",
        titleHi = "महालक्ष्मी समृद्धि मंत्र",
        deityHi = "माता महालक्ष्मी",
        shloka = "ॐ श्रीं ह्रीं क्लीं श्रीं सिद्ध लक्ष्म्यै नमः॥\nॐ हिरण्यवर्णां हरिणीं सुवर्णरजतस्रजाम्।",
        meaningHi = "हे ऐश्वर्य, सौभाग्य एवं समृद्धि की अधिष्ठात्री माँ महालक्ष्मी! हमारे जीवन में धन, सात्विक संपदा व शांति का संचार करें।",
        benefitHi = "दरिद्रता का नाश, धन-धान्य वृद्धि, गृह शांति व ऐश्वर्य प्राप्ति।",
        symbol = "🪷",
        defaultSaved = false
    )
)

@Composable
fun SettingsScreen(
    userId: String,
    userNameInitial: String = "Sadhak",
    onBackClick: (() -> Unit)? = null,
    onLogoutClick: (() -> Unit)? = null,
    onOpenHelpSupport: (() -> Unit)? = null,
    onNavigateToLegal: (() -> Unit)? = null,
    isDarkTheme: Boolean = false,
    onThemeToggle: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val userSession = remember { UserSession(context) }
    val currentAuthUser = remember { FirebaseAuth.getInstance().currentUser }
    val effectiveUserId = userId.ifBlank { currentAuthUser?.uid ?: userSession.getUserId() }

    val initialSanitizedName = remember(userNameInitial) {
        val candidate = if (userNameInitial.isNotBlank() &&
            !userNameInitial.equals("Sadhak", ignoreCase = true) &&
            !userNameInitial.equals("Devotee", ignoreCase = true)
        ) {
            userNameInitial
        } else {
            userSession.getUserName()
        }
        if (candidate.equals("Devotee", ignoreCase = true) || candidate.equals("Sadhak", ignoreCase = true)) {
            ""
        } else {
            candidate
        }
    }
    val initialSanitizedPhone = remember {
        userSession.getPhoneNumber().ifBlank { currentAuthUser?.phoneNumber.orEmpty() }
    }

    val haptic = LocalHapticFeedback.current

    // User State (hydrated from real Firestore users/{uid})
    var userName by remember { mutableStateOf(initialSanitizedName) }
    var phone by remember { mutableStateOf(initialSanitizedPhone) }
    var email by remember { mutableStateOf(currentAuthUser?.email.orEmpty()) }
    var dob by remember { mutableStateOf(userSession.getBirthDate()) }
    var birthTime by remember { mutableStateOf(userSession.getBirthTime()) }
    var birthPlace by remember { mutableStateOf(userSession.getBirthPlace()) }
    var gender by remember { mutableStateOf("") }
    var gotra by remember { mutableStateOf(userSession.getGotra()) }
    var avatarId by remember { mutableStateOf(userSession.getAvatarId()) }
    var savedMantraIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    var isVerifiedSadhak by remember { mutableStateOf(false) }

    // Consultations state (hydrated from real Firestore consultation_requests)
    var userQuestions by remember { mutableStateOf<List<Map<String, Any>>>(emptyList()) }
    var isLoadingQuestions by remember { mutableStateOf(false) }

    DisposableEffect(effectiveUserId) {
        val currentAuth = FirebaseAuth.getInstance().currentUser
        if (effectiveUserId.isBlank() || effectiveUserId == "guest_explorer" || currentAuth == null || currentAuth.uid != effectiveUserId) {
            isLoadingQuestions = false
            userQuestions = emptyList()
            return@DisposableEffect onDispose { }
        }
        val db = FirestoreProvider.get(context)
        val userReg = db.collection("users").document(effectiveUserId)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    android.util.Log.w("SettingsScreen", "User listener error: ${err.message}")
                    return@addSnapshotListener
                }
                if (snap != null && snap.exists()) {
                    val data = snap.data ?: emptyMap()
                    (data["userName"]?.toString() ?: data["name"]?.toString())
                        ?.takeIf { it.isNotBlank() }?.let { userName = it }
                    (data["phoneNumber"]?.toString() ?: data["phone"]?.toString())
                        ?.takeIf { it.isNotBlank() }?.let { phone = it }
                    data["email"]?.toString()?.takeIf { it.isNotBlank() }?.let { email = it }
                    (data["birthDate"]?.toString() ?: data["dob"]?.toString())
                        ?.takeIf { it.isNotBlank() }?.let { dob = it }
                    data["birthTime"]?.toString()?.takeIf { it.isNotBlank() }?.let { birthTime = it }
                    data["birthPlace"]?.toString()?.takeIf { it.isNotBlank() }?.let { birthPlace = it }
                    data["gotra"]?.toString()?.takeIf { it.isNotBlank() }?.let { gotra = it }
                    data["gender"]?.toString()?.takeIf { it.isNotBlank() }?.let { gender = it }
                    data["avatarId"]?.toString()?.takeIf { it.isNotBlank() }?.let { avatarId = it }
                    (data["savedMantraIds"] as? List<*>)?.mapNotNull { it?.toString() }?.toSet()
                        ?.let { savedMantraIds = it }
                }
            }

        val sadhakReg = db.collection("sadhaks").document(effectiveUserId)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    android.util.Log.w("SettingsScreen", "Sadhak listener error: ${err.message}")
                    return@addSnapshotListener
                }
                if (snap != null && snap.exists()) {
                    val verified = snap.getBoolean("isVerified") ?: false
                    val status = snap.getString("status") ?: ""
                    isVerifiedSadhak = verified && status == "APPROVED"
                } else {
                    isVerifiedSadhak = false
                }
            }

        isLoadingQuestions = true
        val questionsReg = db.collection("consultation_requests")
            .whereEqualTo("userId", effectiveUserId)
            .limit(20)
            .addSnapshotListener { snap, err ->
                isLoadingQuestions = false
                if (err != null) {
                    android.util.Log.w("SettingsScreen", "Consultation requests listener error: ${err.message}")
                    return@addSnapshotListener
                }
                if (snap != null) {
                    val itemsList = snap.documents
                        .sortedByDescending { it.getTimestamp("createdAt")?.seconds ?: 0L }
                        .map { doc ->
                            val data = doc.data ?: emptyMap()
                            mapOf(
                                "id" to doc.id,
                                "questionText" to (data["questionText"]?.toString()
                                    ?: data["dreamText"]?.toString()
                                    ?: data["topic"]?.toString()
                                    ?: ""),
                                "sadhakName" to (data["sadhakName"]?.toString()
                                    ?: data["providerName"]?.toString()
                                    ?: ""),
                                "status" to (data["status"]?.toString() ?: "Pending"),
                                "providerAnswer" to (data["providerAnswer"]?.toString()
                                    ?: data["answer"]?.toString()
                                    ?: ""),
                                "type" to (data["type"]?.toString() ?: "consultation")
                            )
                        }
                    userQuestions = itemsList
                }
            }

        onDispose {
            userReg.remove()
            sadhakReg.remove()
            questionsReg.remove()
        }
    }

    // UI Dialog States
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showSupportDialog by remember { mutableStateOf(false) }
    var showTermsDialog by remember { mutableStateOf(false) }
    var showLogoutConfirmDialog by remember { mutableStateOf(false) }
    var privacyUrl by remember { mutableStateOf("") }
    var termsUrl by remember { mutableStateOf("") }
    var refundUrl by remember { mutableStateOf("") }
    var grievanceUrl by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        val db = FirestoreProvider.get(context)
        db.collection("app_config").document("settings").get()
            .addOnSuccessListener { snap ->
                if (snap != null && snap.exists()) {
                    privacyUrl = snap.getString("privacyUrl") ?: ""
                    termsUrl = snap.getString("termsUrl") ?: ""
                    refundUrl = snap.getString("refundUrl") ?: ""
                    grievanceUrl = snap.getString("grievanceUrl") ?: ""
                }
            }
    }

    // DPDP Act Dialog States
    var showPrivacyPolicyDialog by remember { mutableStateOf(false) }
    var showDisclaimerDialog by remember { mutableStateOf(false) }
    var showMeraDataDialog by remember { mutableStateOf(false) }
    var showWithdrawConsentDialog by remember { mutableStateOf(false) }
    var showDeleteAccountConfirm1Dialog by remember { mutableStateOf(false) }
    var showDeleteAccountConfirm2Dialog by remember { mutableStateOf(false) }
    var showReauthRequiredDialog by remember { mutableStateOf(false) }

    var isDeletingAccount by remember { mutableStateOf(false) }
    var deleteErrorMessage by remember { mutableStateOf<String?>(null) }
    var isWithdrawingConsent by remember { mutableStateOf(false) }
    var isSavingProfile by remember { mutableStateOf(false) }

    var dailyNotificationsEnabled by remember { mutableStateOf(true) }

    val isProfileIncomplete = userName.isBlank() || phone.isBlank()

    androidx.activity.compose.BackHandler(enabled = onBackClick != null) {
        onBackClick?.invoke()
    }

    Scaffold(
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onBackClick != null) {
                        IconButton(
                            onClick = onBackClick,
                            modifier = Modifier
                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("settings_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = if (isDarkTheme) MaterialTheme.colorScheme.primary else SaffronDeep
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = "सेटिंग्स एवं नियंत्रण (Settings)",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 48.dp)
        ) {
            // 1. Profile Incomplete Banner if needed
            if (isProfileIncomplete) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_details_banner"),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.EditNote,
                                    contentDescription = null,
                                    tint = SaffronPrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "प्रोफ़ाइल विवरण पूर्ण करें",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SaffronPrimary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "सटीक कुंडली विचार, वैदिक परामर्श कॉल व अनुष्ठान हेतु अपना नाम व फ़ोन नंबर दर्ज करें।",
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    lineHeight = 16.sp
                                )
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Button(
                                onClick = { showEditProfileDialog = true },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            ) {
                                Text(
                                    text = "जोड़ें (+)",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }

            // 2. Consultation History Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("consultation_history_card"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ReceiptLong,
                                        contentDescription = null,
                                        tint = SaffronPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "परामर्श इतिहास (Consultation History)",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "पूछे गए प्रश्न, समाधान व मार्गदर्शन",
                                        fontSize = 11.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            if (userQuestions.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = SaffronSoftBg
                                ) {
                                    Text(
                                        text = "${userQuestions.size} प्रश्न",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SaffronDeep,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(modifier = Modifier.height(12.dp))

                        if (isLoadingQuestions) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 18.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    color = SaffronPrimary,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        } else if (userQuestions.isEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                    .padding(vertical = 20.dp, horizontal = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SelfImprovement,
                                    contentDescription = null,
                                    tint = SaffronPrimary,
                                    modifier = Modifier.size(32.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "अभी कोई परामर्श इतिहास उपलब्ध नहीं है",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "कुंडली, गृह दोष, विवाह या करियर संबंधी प्रश्नों के लिए हमारे वैदिक साधकों से संपर्क करें।",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    lineHeight = 16.sp
                                )
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                userQuestions.take(5).forEachIndexed { idx, q ->
                                    val questionText = q["questionText"] as? String ?: ""
                                    val status = q["status"] as? String ?: "Pending"
                                    val answer = q["providerAnswer"] as? String ?: ""
                                    val isAnswered = status.equals("Answered", ignoreCase = true) || answer.isNotBlank()
                                    var isExpanded by remember { mutableStateOf(false) }

                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isDarkTheme) {
                                            MaterialTheme.colorScheme.surfaceContainerLow
                                        } else if (isAnswered) {
                                            Color(0xFFF0FDF4)
                                        } else {
                                            Color(0xFFFAF6EA)
                                        },
                                        border = BorderStroke(
                                            1.dp,
                                            if (isDarkTheme) {
                                                MaterialTheme.colorScheme.outlineVariant
                                            } else if (isAnswered) {
                                                Color(0xFFBBF7D0)
                                            } else {
                                                Color(0xFFE9DB97)
                                            }
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { isExpanded = !isExpanded }
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    modifier = Modifier.weight(1f),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "#${idx + 1}",
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isAnswered) GreenPrimary else SaffronPrimary
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = questionText.ifBlank { "वैदिक परामर्श प्रश्न" },
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        maxLines = if (isExpanded) 10 else 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }

                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = if (isAnswered) GreenPrimary.copy(alpha = 0.15f) else SaffronContainer
                                                ) {
                                                    Text(
                                                        text = if (isAnswered) "समाधान प्राप्त" else "प्रतीक्षारत",
                                                        fontSize = 10.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isAnswered) GreenPrimary else SaffronDeep,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }

                                            if (isExpanded && answer.isNotBlank()) {
                                                Spacer(modifier = Modifier.height(8.dp))
                                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                                Spacer(modifier = Modifier.height(8.dp))
                                                Text(
                                                    text = "साधक का समाधान:",
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = GreenPrimary
                                                )
                                                Spacer(modifier = Modifier.height(3.dp))
                                                Text(
                                                    text = answer,
                                                    fontSize = 12.5.sp,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    lineHeight = 17.sp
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

            // 3. Saved Mantras Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("saved_mantras_card"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MenuBook,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp),
                                        tint = MaterialTheme.colorScheme.tertiary
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "संग्रहीत मंत्र एवं नित्य पाठ (Saved Mantras)",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "नित्य जाप व साधना हेतु पावन वैदिक मंत्र",
                                        fontSize = 11.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(modifier = Modifier.height(12.dp))

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            DEFAULT_VEDIC_MANTRAS.forEach { mantra ->
                                val isSaved = savedMantraIds.contains(mantra.id)
                                var isExpanded by remember { mutableStateOf(false) }

                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isSaved) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { isExpanded = !isExpanded }
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                modifier = Modifier.weight(1f),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.AutoAwesome,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(20.dp),
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Column {
                                                    Text(
                                                        text = mantra.titleHi,
                                                        fontSize = 13.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                                    )
                                                    Text(
                                                        text = mantra.deityHi,
                                                        fontSize = 11.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }

                                            IconButton(
                                                onClick = {
                                                    val newSet = if (isSaved) {
                                                        savedMantraIds - mantra.id
                                                    } else {
                                                        savedMantraIds + mantra.id
                                                    }
                                                    savedMantraIds = newSet
                                                    Toast.makeText(
                                                        context,
                                                        if (newSet.contains(mantra.id)) "${mantra.titleHi} संग्रह में जोड़ा गया" else "${mantra.titleHi} हटाया गया",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                },
                                                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                                    contentDescription = "Save Mantra",
                                                    tint = if (isSaved) SaffronPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }

                                        AnimatedVisibility(
                                            visible = isExpanded,
                                            enter = fadeIn() + expandVertically(),
                                            exit = fadeOut() + shrinkVertically()
                                        ) {
                                            Column(modifier = Modifier.padding(top = 10.dp)) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                                        .padding(10.dp)
                                                ) {
                                                    Text(
                                                        text = mantra.shloka,
                                                        fontSize = 12.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        lineHeight = 18.sp,
                                                        textAlign = TextAlign.Center,
                                                        modifier = Modifier.fillMaxWidth()
                                                    )
                                                }

                                                Spacer(modifier = Modifier.height(8.dp))
                                                Text(
                                                    text = "सरल अर्थ: ${mantra.meaningHi}",
                                                    fontSize = 11.5.sp,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    lineHeight = 16.sp
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "साधना लाभ: ${mantra.benefitHi}",
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = if (isDarkTheme) MaterialTheme.colorScheme.tertiary else GreenPrimary,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    DevLogoIcon(
                                                        size = 22.dp,
                                                        elevation = 0.dp,
                                                        showGlow = false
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

            // 4. Settings & Support Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_support_card"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            DevLogoIcon(
                                size = 36.dp,
                                elevation = 2.dp,
                                showGlow = false
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "सेटिंग्स एवं सहायता (Settings & Support)",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "ऐप प्राथमिकताएं, गोपनीयता एवं संपर्क",
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(modifier = Modifier.height(6.dp))

                        // Theme Mode
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (isDarkTheme) Icons.Filled.DarkMode else Icons.Outlined.LightMode,
                                    contentDescription = null,
                                    tint = SaffronPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "डार्क मोड / लाइट मोड (Theme Mode)",
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (isDarkTheme) "वर्तमान में डार्क मोड सक्रिय है" else "वर्तमान में लाइट मोड सक्रिय है",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = isDarkTheme,
                                onCheckedChange = {
                                    onThemeToggle(it)
                                    Toast.makeText(
                                        context,
                                        if (it) "डार्क मोड सक्रिय किया गया" else "लाइट मोड सक्रिय किया गया",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = SaffronPrimary
                                )
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        // Daily Notifications
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Notifications,
                                    contentDescription = null,
                                    tint = SaffronPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "दैनिक पंचांग व शुभ मुहूर्त सूचनाएं",
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "प्रातःकाल शुभ चौघड़िया व राहुकाल अलर्ट",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = dailyNotificationsEnabled,
                                onCheckedChange = {
                                    dailyNotificationsEnabled = it
                                    Toast.makeText(
                                        context,
                                        if (it) "दैनिक सूचनाएं सक्रिय की गईं" else "दैनिक सूचनाएं बंद की गईं",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = SaffronPrimary
                                )
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        // Help Support
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable { showSupportDialog = true }
                                .padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                                    contentDescription = null,
                                    tint = SaffronPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "साधक सहायता एवं समाधान केंद्र",
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "कॉल / चैट सहायता एवं प्रश्न निवारण",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Filled.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        // Terms & Privacy
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable { showTermsDialog = true }
                                .padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(
                                    imageVector = Icons.Outlined.Security,
                                    contentDescription = null,
                                    tint = SaffronPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "नियम, शर्तें एवं गोपनीयता नीति",
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "साधक गोपनीयता एवं सात्विक सेवा नियम",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Filled.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        // Help FAQ
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable { onOpenHelpSupport?.invoke() }
                                .padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(
                                    imageVector = Icons.Default.Help,
                                    contentDescription = null,
                                    tint = SaffronPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "सहायता, समर्थन और डेटा FAQ",
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "support@devbhasha.com और सुरक्षा FAQ",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Filled.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // 5. DPDP Data & Privacy Rights Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dpdp_privacy_card"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.PrivacyTip,
                                contentDescription = null,
                                tint = SaffronPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "डेटा अधिकार एवं गोपनीयता (DPDP Act)",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "आपकी सहमति, संग्रहीत डेटा व गोपनीयता अधिकार",
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(modifier = Modifier.height(4.dp))

                        // Privacy Policy
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable { showPrivacyPolicyDialog = true }
                                .padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Security, contentDescription = null, tint = SaffronPrimary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "गोपनीयता नीति (Privacy Policy)",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        // Disclaimer / अस्वीकरण
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable { showDisclaimerDialog = true }
                                .padding(vertical = 10.dp)
                                .testTag("settings_disclaimer_row"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Warning, contentDescription = null, tint = SaffronPrimary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Disclaimer / अस्वीकरण",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        // Mera Data
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable { showMeraDataDialog = true }
                                .padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.FolderShared, contentDescription = null, tint = SaffronPrimary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "मेरा डेटा (My Personal Data)",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        // Withdraw Consent
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable { showWithdrawConsentDialog = true }
                                .padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Undo, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "सहमति वापस लें (Withdraw Consent)",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        // Account Delete
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable { showDeleteAccountConfirm1Dialog = true }
                                .padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "खाता हटाएं (Delete Account)",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }

            // Legal Section (always visible with fallback URLs + in-app legal fallback)
            item {
                val resolvedPrivacyUrl = privacyUrl.ifBlank { "https://devbhasha.com/privacy/" }
                val resolvedTermsUrl = termsUrl.ifBlank { "https://devbhasha.com/terms/" }
                val resolvedRefundUrl = refundUrl.ifBlank { "https://devbhasha.com/refund-policy/" }
                val resolvedGrievanceUrl = grievanceUrl.ifBlank { "https://devbhasha.com/grievance/" }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("legal_section_card"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Legal (कानूनी नीतियां)",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        val legalItems = listOf(
                            "Privacy Policy" to resolvedPrivacyUrl,
                            "Terms of Use" to resolvedTermsUrl,
                            "Refund Policy" to resolvedRefundUrl,
                            "Grievance Officer" to resolvedGrievanceUrl
                        )

                        legalItems.forEachIndexed { index, (label, url) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable {
                                        try {
                                            val intent = android.content.Intent(
                                                android.content.Intent.ACTION_VIEW,
                                                android.net.Uri.parse(url)
                                            )
                                            context.startActivity(intent)
                                        } catch (_: Exception) {
                                            if (onNavigateToLegal != null) {
                                                onNavigateToLegal()
                                            } else {
                                                showPrivacyPolicyDialog = true
                                            }
                                        }
                                    }
                                    .padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Icon(
                                    imageVector = Icons.Filled.ChevronRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            if (index < legalItems.size - 1) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
                }
            }

            // 6. Logout Button
            if (onLogoutClick != null) {
                item {
                    OutlinedButton(
                        onClick = { showLogoutConfirmDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("logout_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.2.dp, Color(0xFFEF4444)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFEF4444))
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Logout,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "लॉगआउट करें (Logout)",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Unified DPDP & Disclaimer Screen Overlay
        if (showDisclaimerDialog || showPrivacyPolicyDialog) {
            Dialog(
                onDismissRequest = {
                    showDisclaimerDialog = false
                    showPrivacyPolicyDialog = false
                },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                DpdpDisclaimerScreen(
                    userId = userId,
                    userSession = userSession,
                    onBackClick = {
                        showDisclaimerDialog = false
                        showPrivacyPolicyDialog = false
                    }
                )
            }
        }

        // 1. Delete Account Confirmation Step 1
        if (showDeleteAccountConfirm1Dialog) {
            AlertDialog(
                onDismissRequest = { showDeleteAccountConfirm1Dialog = false },
                title = {
                    Text(
                        text = "खाता हटाने की पुष्टि करें (Delete Account)",
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Text(
                        text = "क्या आप वाकई अपना Devbhasha खाता हटाना चाहते हैं? आपकी प्रोफ़ाइल, जन्म विवरण और सक्रिय प्राथमिकताएं हटा दी जाएंगी। कृपया जारी रखने से पहले सुनिश्चित करें कि आपका कोई सक्रिय सत्र शेष नहीं है।"
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showDeleteAccountConfirm1Dialog = false
                            deleteErrorMessage = null
                            showDeleteAccountConfirm2Dialog = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                        modifier = Modifier.testTag("delete_confirm1_continue_button")
                    ) {
                        Text("आगे बढ़ें (Continue)", color = Color.White)
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { showDeleteAccountConfirm1Dialog = false },
                        modifier = Modifier.testTag("delete_confirm1_cancel_button")
                    ) {
                        Text("रद्द करें (Cancel)")
                    }
                }
            )
        }

        // 2. Delete Account Confirmation Step 2 (Final Irreversible Action)
        if (showDeleteAccountConfirm2Dialog) {
            AlertDialog(
                onDismissRequest = {
                    if (!isDeletingAccount) showDeleteAccountConfirm2Dialog = false
                },
                title = {
                    Text(
                        text = "अंतिम चेतावनी — खाता स्थायी रूप से हटाएं",
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFDC2626)
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "यह कार्रवाई पूर्ववत नहीं की जा सकती (Permanent & Irreversible)। आपका खाता, व्यक्तिगत डेटा और सहेजी गई जानकारी स्थायी रूप से हटा दी जाएगी।"
                        )
                        if (isDeletingAccount) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(top = 6.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = Color(0xFFDC2626),
                                    strokeWidth = 2.dp
                                )
                                Text("खाता हटाने का अनुरोध भेजा जा रहा है...", fontSize = 13.sp)
                            }
                        }
                        deleteErrorMessage?.let { errMsg ->
                            Text(
                                text = errMsg,
                                color = Color(0xFFDC2626),
                                fontSize = 12.5.sp
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        enabled = !isDeletingAccount,
                        onClick = {
                            isDeletingAccount = true
                            deleteErrorMessage = null
                            UserManager.deleteAccountAndData(effectiveUserId) { success, errorMsg, requiresReauth ->
                                isDeletingAccount = false
                                if (success) {
                                    showDeleteAccountConfirm2Dialog = false
                                    userSession.clearSession()
                                    Toast.makeText(
                                        context,
                                        "आपका खाता स्थायी रूप से हटाने हेतु दर्ज हो गया है।",
                                        Toast.LENGTH_LONG
                                    ).show()
                                    onLogoutClick?.invoke()
                                } else if (requiresReauth) {
                                    showDeleteAccountConfirm2Dialog = false
                                    showReauthRequiredDialog = true
                                } else {
                                    deleteErrorMessage = errorMsg ?: "खाता हटाने में समस्या आई। कृपया पुनः प्रयास करें।"
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                        modifier = Modifier.testTag("delete_confirm2_button")
                    ) {
                        Text("स्थायी रूप से हटाएं (Delete)", color = Color.White)
                    }
                },
                dismissButton = {
                    TextButton(
                        enabled = !isDeletingAccount,
                        onClick = { showDeleteAccountConfirm2Dialog = false },
                        modifier = Modifier.testTag("delete_confirm2_cancel_button")
                    ) {
                        Text("रद्द करें (Cancel)")
                    }
                }
            )
        }

        // 3. Re-authentication Required Dialog (when auth_time > 5 minutes)
        if (showReauthRequiredDialog) {
            AlertDialog(
                onDismissRequest = { showReauthRequiredDialog = false },
                title = {
                    Text(
                        text = "पुनः सत्यापन आवश्यक (Re-authentication Required)",
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Text(
                        text = "सुरक्षा कारणों से खाता हटाने के लिए पिछले 5 मिनट के भीतर लॉगिन सत्यापन आवश्यक है। कृपया साइन आउट करके पुनः लॉगिन करें और फिर खाता हटाने का प्रयास करें।"
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showReauthRequiredDialog = false
                            FirebaseAuth.getInstance().signOut()
                            userSession.clearSession()
                            Toast.makeText(
                                context,
                                "कृपया पुनः लॉगिन करके खाता हटाने की पुष्टि करें।",
                                Toast.LENGTH_LONG
                            ).show()
                            onLogoutClick?.invoke()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary),
                        modifier = Modifier.testTag("reauth_signout_button")
                    ) {
                        Text("पुनः लॉगिन करें (Re-verify)", color = Color.White)
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            showReauthRequiredDialog = false
                            showDeleteAccountConfirm2Dialog = true
                        },
                        modifier = Modifier.testTag("reauth_retry_button")
                    ) {
                        Text("पुनः प्रयास करें (Retry)")
                    }
                }
            )
        }

        // 4. Withdraw DPDP Consent Dialog
        if (showWithdrawConsentDialog) {
            AlertDialog(
                onDismissRequest = {
                    if (!isWithdrawingConsent) showWithdrawConsentDialog = false
                },
                title = {
                    Text(
                        text = "सहमति वापस लें (Withdraw Consent)",
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "DPDP अधिनियम के अंतर्गत आप अपनी डेटा प्रसंस्करण सहमति वापस ले सकते हैं। सहमति वापस लेने पर परामर्श और वैयक्तिकृत सेवाएं सीमित हो सकती हैं।"
                        )
                        if (isWithdrawingConsent) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = SaffronPrimary,
                                strokeWidth = 2.dp
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        enabled = !isWithdrawingConsent,
                        onClick = {
                            isWithdrawingConsent = true
                            UserManager.withdrawConsent(effectiveUserId) { ok ->
                                isWithdrawingConsent = false
                                showWithdrawConsentDialog = false
                                if (ok) {
                                    userSession.setGivenConsent(effectiveUserId, false)
                                    Toast.makeText(
                                        context,
                                        "आपकी डेटा सहमति सफलतापूर्वक वापस ले ली गई है।",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                } else {
                                    Toast.makeText(
                                        context,
                                        "सहमति अपडेट करने में त्रुटि हुई।",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB3261E)),
                        modifier = Modifier.testTag("withdraw_consent_confirm_button")
                    ) {
                        Text("सहमति वापस लें", color = Color.White)
                    }
                },
                dismissButton = {
                    TextButton(
                        enabled = !isWithdrawingConsent,
                        onClick = { showWithdrawConsentDialog = false },
                        modifier = Modifier.testTag("withdraw_consent_cancel_button")
                    ) {
                        Text("रद्द करें")
                    }
                }
            )
        }

        // 5. My Personal Data (Mera Data) Dialog
        if (showMeraDataDialog) {
            AlertDialog(
                onDismissRequest = { showMeraDataDialog = false },
                title = {
                    Text(
                        text = "मेरा व्यक्तिगत डेटा (My Personal Data)",
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.verticalScroll(rememberScrollState())
                    ) {
                        val notSet = "उपलब्ध नहीं (Not set)"
                        Text("नाम: ${userName.ifBlank { notSet }}", fontSize = 13.sp)
                        Text("फ़ोन: ${phone.ifBlank { notSet }}", fontSize = 13.sp)
                        Text("ईमेल: ${email.ifBlank { notSet }}", fontSize = 13.sp)
                        Text("जन्म तिथि: ${dob.ifBlank { notSet }}", fontSize = 13.sp)
                        Text("जन्म समय: ${birthTime.ifBlank { notSet }}", fontSize = 13.sp)
                        Text("जन्म स्थान: ${birthPlace.ifBlank { notSet }}", fontSize = 13.sp)
                        Text("गोत्र: ${gotra.ifBlank { notSet }}", fontSize = 13.sp)
                        Text("लिंग: ${gender.ifBlank { notSet }}", fontSize = 13.sp)
                        Text("उपयोगकर्ता ID: ${effectiveUserId.ifBlank { notSet }}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { showMeraDataDialog = false },
                        colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary),
                        modifier = Modifier.testTag("mera_data_close_button")
                    ) {
                        Text("ठीक है (OK)", color = Color.White)
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            showMeraDataDialog = false
                            showEditProfileDialog = true
                        },
                        modifier = Modifier.testTag("mera_data_edit_button")
                    ) {
                        Text("संपादित करें (Edit)")
                    }
                }
            )
        }

        // 6. Support Dialog
        if (showSupportDialog) {
            AlertDialog(
                onDismissRequest = { showSupportDialog = false },
                title = {
                    Text(
                        text = "साधक सहायता केंद्र",
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Text(
                        text = "किसी भी तकनीकी सहायता, भुगतान पूछताछ या परामर्श शिकायत के लिए support@devbhasha.com पर संपर्क करें या सहायता एवं FAQ अनुभाग खोलें।"
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showSupportDialog = false
                            if (onOpenHelpSupport != null) {
                                onOpenHelpSupport()
                            } else {
                                try {
                                    val emailIntent = android.content.Intent(
                                        android.content.Intent.ACTION_SENDTO,
                                        android.net.Uri.parse("mailto:support@devbhasha.com")
                                    )
                                    context.startActivity(emailIntent)
                                } catch (_: Exception) {
                                    Toast.makeText(context, "support@devbhasha.com", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary),
                        modifier = Modifier.testTag("support_dialog_open_button")
                    ) {
                        Text("सहायता खोलें (Open Support)", color = Color.White)
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { showSupportDialog = false },
                        modifier = Modifier.testTag("support_dialog_close_button")
                    ) {
                        Text("बंद करें (Close)")
                    }
                }
            )
        }

        // 7. Terms & Privacy Dialog
        if (showTermsDialog) {
            AlertDialog(
                onDismissRequest = { showTermsDialog = false },
                title = {
                    Text(
                        text = "नियम, शर्तें एवं गोपनीयता नीति",
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Text(
                        text = "Devbhasha पर सभी वैदिक एवं स्वप्न परामर्श आध्यात्मिक मार्गदर्शन के लिए हैं। हमारी संपूर्ण सेवा शर्तें, गोपनीयता नीति और DPDP अनुपालन विवरण देखें।"
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showTermsDialog = false
                            if (onNavigateToLegal != null) {
                                onNavigateToLegal()
                            } else {
                                showPrivacyPolicyDialog = true
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary),
                        modifier = Modifier.testTag("terms_dialog_view_button")
                    ) {
                        Text("नीतियां देखें (View Legal)", color = Color.White)
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { showTermsDialog = false },
                        modifier = Modifier.testTag("terms_dialog_close_button")
                    ) {
                        Text("बंद करें (Close)")
                    }
                }
            )
        }

        // 8. Logout Confirmation Dialog
        if (showLogoutConfirmDialog) {
            AlertDialog(
                onDismissRequest = { showLogoutConfirmDialog = false },
                title = {
                    Text(
                        text = "लॉगआउट करें (Logout)",
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Text(text = "क्या आप वाकई अपने खाते से लॉगआउट करना चाहते हैं?")
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showLogoutConfirmDialog = false
                            onLogoutClick?.invoke()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                        modifier = Modifier.testTag("logout_confirm_button")
                    ) {
                        Text("लॉगआउट (Logout)", color = Color.White)
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { showLogoutConfirmDialog = false },
                        modifier = Modifier.testTag("logout_cancel_button")
                    ) {
                        Text("रद्द करें (Cancel)")
                    }
                }
            )
        }

        // Edit Profile Quick Dialog (triggered from profile incomplete banner or Mera Data)
        if (showEditProfileDialog) {
            var draftName by remember(showEditProfileDialog) { mutableStateOf(userName) }
            var draftPhone by remember(showEditProfileDialog) { mutableStateOf(phone) }
            var draftDob by remember(showEditProfileDialog) { mutableStateOf(dob) }
            var draftBirthTime by remember(showEditProfileDialog) { mutableStateOf(birthTime) }
            var draftBirthPlace by remember(showEditProfileDialog) { mutableStateOf(birthPlace) }
            var draftGotra by remember(showEditProfileDialog) { mutableStateOf(gotra) }

            AlertDialog(
                onDismissRequest = { if (!isSavingProfile) showEditProfileDialog = false },
                title = { Text("प्रोफ़ाइल विवरण अपडेट करें", fontWeight = FontWeight.Bold) },
                text = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.verticalScroll(rememberScrollState())
                    ) {
                        OutlinedTextField(
                            value = draftName,
                            onValueChange = { draftName = it },
                            label = { Text("नाम (Name)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = draftPhone,
                            onValueChange = { draftPhone = it },
                            label = { Text("फ़ोन नंबर (Phone)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = draftDob,
                            onValueChange = { draftDob = it },
                            label = { Text("जन्म तिथि (Birth Date)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = draftBirthTime,
                            onValueChange = { draftBirthTime = it },
                            label = { Text("जन्म समय (Birth Time)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = draftBirthPlace,
                            onValueChange = { draftBirthPlace = it },
                            label = { Text("जन्म स्थान (Birth Place)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = draftGotra,
                            onValueChange = { draftGotra = it },
                            label = { Text("गोत्र (Gotra)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(
                        enabled = !isSavingProfile && draftName.isNotBlank(),
                        onClick = {
                            isSavingProfile = true
                            val cleanName = draftName.trim()
                            val cleanPhone = draftPhone.trim()
                            val cleanDob = draftDob.trim()
                            val cleanTime = draftBirthTime.trim()
                            val cleanPlace = draftBirthPlace.trim()
                            val cleanGotra = draftGotra.trim()
                            val updates = buildMap<String, Any> {
                                put("userName", cleanName)
                                if (cleanPhone.isNotBlank()) put("phoneNumber", cleanPhone)
                                if (cleanDob.isNotBlank()) put("birthDate", cleanDob)
                                if (cleanTime.isNotBlank()) put("birthTime", cleanTime)
                                if (cleanPlace.isNotBlank()) put("birthPlace", cleanPlace)
                                if (cleanGotra.isNotBlank()) put("gotra", cleanGotra)
                            }
                            UserManager.updateFullProfile(effectiveUserId, updates) { ok ->
                                isSavingProfile = false
                                if (ok) {
                                    userName = cleanName
                                    phone = cleanPhone
                                    dob = cleanDob
                                    birthTime = cleanTime
                                    birthPlace = cleanPlace
                                    gotra = cleanGotra
                                    userSession.setBirthDate(cleanDob)
                                    userSession.setBirthTime(cleanTime)
                                    userSession.setBirthPlace(cleanPlace)
                                    userSession.setGotra(cleanGotra)
                                    showEditProfileDialog = false
                                    Toast.makeText(context, "प्रोफ़ाइल सहेजी गई", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "प्रोफ़ाइल सहेजने में त्रुटि", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary)
                    ) {
                        Text("सहेजें (Save)", color = Color.White)
                    }
                },
                dismissButton = {
                    TextButton(
                        enabled = !isSavingProfile,
                        onClick = { showEditProfileDialog = false }
                    ) {
                        Text("रद्द करें")
                    }
                }
            )
        }
    }
}
