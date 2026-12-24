package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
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
import com.example.R
import com.example.ui.models.SadhakItem
import com.example.ui.theme.online
import com.example.utils.FaqQuestionRepository
import com.example.utils.FaqSubmitResult
import com.example.utils.PublicFaqQuestion
import com.example.utils.TopicFaqContent
import com.example.utils.localizedString
import kotlinx.coroutines.launch

/**
 * Home topic card screen (परिवार / धन / नकारात्मकता / पितृदोष / स्वास्थ्य).
 * Shows ONLY that topic: 10 local FAQ (accordion) + approved anonymous user
 * questions (faq_public) + "आपका सवाल यहाँ नहीं है?" ask box.
 * No remedies, no spiritual guidance, no sadhak list on the main screen.
 *
 * After submit: bottom sheet -> optional "साधक चुनें" list -> existing chat flow
 * (via [onChatWithSadhak]) with the question pre-filled, not auto-sent.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopicFaqScreen(
    topicId: String,
    userId: String,
    onBackClick: () -> Unit,
    onRequestLogin: () -> Unit,
    onChatWithSadhak: (sadhak: SadhakItem, prefill: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isHindi = remember(context) {
        runCatching { com.example.utils.UserSession(context).isHindi() }.getOrDefault(false)
    }
    val coroutineScope = rememberCoroutineScope()
    val faq = remember(topicId) { TopicFaqContent.get(topicId) }
    val topicTitle = if (isHindi) {
        faq?.titleHi ?: TopicFaqContent.titleHi(topicId)
    } else {
        when (topicId) {
            "family" -> "Family & Relationships"
            "wealth" -> "Wealth & Career"
            "negativity" -> "Negativity & Peace"
            "pitrdosh" -> "Ancestors & Pitr"
            "health" -> "Health & Wellbeing"
            else -> faq?.titleHi ?: TopicFaqContent.titleHi(topicId)
        }
    }

    var expandedKey by remember(topicId) { mutableStateOf<String?>("faq_0") }
    var publicQuestions by remember(topicId) { mutableStateOf<List<PublicFaqQuestion>>(emptyList()) }

    var questionText by remember(topicId) { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }
    var showLoginDialog by remember { mutableStateOf(false) }
    var showSubmittedSheet by remember { mutableStateOf(false) }
    var submittedText by remember { mutableStateOf("") }
    var showSadhakPicker by remember { mutableStateOf(false) }

    // Approved anonymous questions for this topic (public collection only).
    DisposableEffect(topicId) {
        val reg = FaqQuestionRepository.observePublic(context, topicId) { publicQuestions = it }
        onDispose { reg.remove() }
    }

    if (showSadhakPicker) {
        TopicFaqSadhakPicker(
            questionText = submittedText,
            onBack = { showSadhakPicker = false },
            onChat = { sadhak -> onChatWithSadhak(sadhak, submittedText) }
        )
        return
    }

    fun submit() {
        val text = questionText.trim()
        if (text.isEmpty() || isSubmitting) return
        if (!FaqQuestionRepository.isSignedIn(userId)) {
            showLoginDialog = true
            return
        }
        coroutineScope.launch {
            isSubmitting = true
            when (FaqQuestionRepository.submitQuestion(context, topicId, text)) {
                is FaqSubmitResult.Success -> {
                    submittedText = text
                    questionText = ""
                    showSubmittedSheet = true
                }
                is FaqSubmitResult.NotSignedIn -> showLoginDialog = true
                is FaqSubmitResult.Error -> {
                    val isHindi = runCatching { com.example.utils.UserSession(context).isHindi() }.getOrDefault(false)
                    Toast.makeText(
                        context,
                        context.localizedString(R.string.topic_faq_submit_failed, isHindi),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            isSubmitting = false
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("topic_faq_screen"),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = topicTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("topic_faq_back_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = context.localizedString(R.string.faq_back_cd, isHindi),
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Health disclaimer at top
            if (topicId == "health") {
                item(key = "health_medical_disclaimer") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = context.localizedString(R.string.faq_health_disclaimer, isHindi),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        )
                    }
                }
            }

            // Section header
            item {
                Column {
                    if (faq != null && faq.subtitleHi.isNotBlank()) {
                        Text(
                            text = faq.subtitleHi,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                    Text(
                        text = context.localizedString(R.string.faq_section_title, isHindi),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = context.localizedString(R.string.faq_section_count, isHindi, faq?.items?.size ?: 0),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 10 local FAQ (verbatim content)
            itemsIndexed(
                items = faq?.items ?: emptyList(),
                key = { index, item -> "faq_${index}_${item.question.hashCode()}" }
            ) { index, item ->
                val key = "faq_$index"
                TopicFaqAccordionItem(
                    question = item.question,
                    answer = item.answer,
                    expanded = expandedKey == key,
                    onToggle = { expandedKey = if (expandedKey == key) null else key },
                    modifier = Modifier.testTag("topic_faq_item_$index")
                )
            }

            // Approved user questions (anonymous: no name / avatar / identifier)
            if (publicQuestions.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = context.localizedString(R.string.faq_community_title, isHindi),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = context.localizedString(R.string.faq_community_subtitle, isHindi),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                items(publicQuestions, key = { it.id }) { pq ->
                    val key = "pub_${pq.id}"
                    TopicFaqAccordionItem(
                        question = pq.question,
                        answer = pq.answer,
                        expanded = expandedKey == key,
                        onToggle = { expandedKey = if (expandedKey == key) null else key },
                        modifier = Modifier.testTag("topic_faq_public_item_${pq.id}")
                    )
                }
            }

            // Ask box
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = context.localizedString(R.string.faq_ask_title, isHindi),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = context.localizedString(R.string.faq_ask_subtitle, isHindi, topicTitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = questionText,
                            onValueChange = { questionText = it.take(FaqQuestionRepository.MAX_LENGTH) },
                            placeholder = {
                                Text(
                                    text = context.localizedString(R.string.faq_ask_hint, isHindi),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                )
                            },
                            supportingText = {
                                Text(
                                    text = "${questionText.length}/${FaqQuestionRepository.MAX_LENGTH}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            },
                            minLines = 3,
                            maxLines = 6,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surface
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("topic_faq_question_input")
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = { submit() },
                            enabled = questionText.isNotBlank() && !isSubmitting,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            shape = RoundedCornerShape(15.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("topic_faq_submit_button")
                        ) {
                            if (isSubmitting) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            } else {
                                Text(
                                    text = context.localizedString(R.string.faq_submit_cta, isHindi),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = context.localizedString(R.string.faq_privacy_note, isHindi),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Short disclaimer
            item {
                Text(
                    text = context.localizedString(R.string.faq_footer_disclaimer, isHindi),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp)
                )
            }
        }
    }

    // Guest -> login prompt instead of submitting
    if (showLoginDialog) {
        AlertDialog(
            onDismissRequest = { showLoginDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(22.dp),
            title = {
                Text(
                    text = context.localizedString(R.string.faq_login_title, isHindi),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Text(
                    text = context.localizedString(R.string.faq_login_body, isHindi),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLoginDialog = false
                        onRequestLogin()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("topic_faq_login_cta")
                ) {
                    Text(context.localizedString(R.string.faq_login_cta, isHindi), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showLoginDialog = false },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("topic_faq_login_dismiss")
                ) {
                    Text(context.localizedString(R.string.faq_not_now, isHindi), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }

    // After submit
    if (showSubmittedSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showSubmittedSheet = false },
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            dragHandle = {
                BottomSheetDefaults.DragHandle(
                    color = MaterialTheme.colorScheme.outlineVariant
                )
            },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.online.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.online, modifier = Modifier.size(30.dp))
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = context.localizedString(R.string.faq_submitted_title, isHindi),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = context.localizedString(R.string.faq_submitted_body, isHindi, topicTitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(18.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = context.localizedString(R.string.faq_ask_sadhak_prompt, isHindi),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = {
                        showSubmittedSheet = false
                        showSadhakPicker = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(15.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("topic_faq_ask_sadhak_button")
                ) {
                    Text(
                        context.localizedString(R.string.faq_choose_sadhak_yes, isHindi),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { showSubmittedSheet = false },
                    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(15.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("topic_faq_submitted_dismiss_button")
                ) {
                    Text(
                        context.localizedString(R.string.faq_choose_sadhak_no, isHindi),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}
