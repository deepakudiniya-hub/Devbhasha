package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Email
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.DevLogoIcon
import com.example.ui.models.AppConfig
import com.example.utils.CrashlyticsUtils
import com.example.utils.FirestoreProvider
import com.example.utils.UserSession
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import kotlinx.coroutines.launch

private const val DEFAULT_SUPPORT_EMAIL = "support@devbhasha.com"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelpSupportScreen(
    onBack: () -> Unit,
    appConfig: AppConfig? = null,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val userSession = remember { UserSession(context) }
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(HelpFaqCategory.ALL) }
    var expandedFaqId by remember { mutableStateOf<String?>(null) }
    var emailCopiedNotice by remember { mutableStateOf(false) }

    var supportSubject by remember { mutableStateOf("") }
    var supportMessage by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }
    var submitSuccessMessage by remember { mutableStateOf<String?>(null) }
    var submitErrorMessage by remember { mutableStateOf<String?>(null) }

    val faqs = listOf(
        HelpFaqItem("faq_1", stringResource(R.string.help_faq_q1), stringResource(R.string.help_faq_a1), HelpFaqCategory.SECURITY),
        HelpFaqItem("faq_2", stringResource(R.string.help_faq_q2), stringResource(R.string.help_faq_a2), HelpFaqCategory.CONSENT),
        HelpFaqItem("faq_3", stringResource(R.string.help_faq_q3), stringResource(R.string.help_faq_a3), HelpFaqCategory.CONSENT),
        HelpFaqItem("faq_4", stringResource(R.string.help_faq_q4), stringResource(R.string.help_faq_a4), HelpFaqCategory.GRIEVANCE),
        HelpFaqItem("faq_5", stringResource(R.string.help_faq_q5), stringResource(R.string.help_faq_a5), HelpFaqCategory.SECURITY)
    )

    val filteredFaqs = remember(searchQuery, selectedCategory, faqs) {
        filterHelpFaqs(faqs, selectedCategory, searchQuery)
    }
    val hasActiveFaqFilters = searchQuery.isNotBlank() || selectedCategory != HelpFaqCategory.ALL

    val supportEmail = appConfig?.supportEmail?.trim()?.takeIf { it.isNotBlank() } ?: DEFAULT_SUPPORT_EMAIL
    val supportCall = appConfig?.supportCall?.trim()?.takeIf { it.isNotBlank() }
    val supportWhatsapp = appConfig?.supportWhatsapp?.trim()?.takeIf { it.isNotBlank() }
    val emailSubject = stringResource(R.string.help_email_subject)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        DevLogoIcon(size = 32.dp, showGlow = false)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.help_topbar_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("help_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.profile_back_cd),
                            tint = colorScheme.onSurface
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colorScheme.surface)
            )
        }
    ) { paddingVals ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingVals)
                .imePadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "help_contact_card") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Help,
                                contentDescription = stringResource(R.string.cd_help),
                                tint = colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.help_center_title),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.help_center_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.7f))

                        if (supportCall != null) {
                            SupportContactRow(
                                icon = Icons.Default.Call,
                                iconCd = stringResource(R.string.cd_call),
                                label = stringResource(R.string.help_call_support_label),
                                value = supportCall,
                                actionText = stringResource(R.string.help_call_action),
                                testTag = "help_call_support_row",
                                onClick = {
                                    try {
                                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$supportCall")))
                                    } catch (e: Exception) {
                                        CrashlyticsUtils.logNonFatal(e)
                                        submitErrorMessage = context.getString(R.string.help_call_error)
                                    }
                                }
                            )
                        }

                        if (supportWhatsapp != null) {
                            SupportContactRow(
                                icon = Icons.AutoMirrored.Filled.Chat,
                                iconCd = stringResource(R.string.cd_chat),
                                label = stringResource(R.string.help_whatsapp_label),
                                value = supportWhatsapp,
                                actionText = stringResource(R.string.help_whatsapp_action),
                                testTag = "help_whatsapp_support_row",
                                onClick = {
                                    try {
                                        val url = "https://api.whatsapp.com/send?phone=${supportWhatsapp.replace("+", "").replace(" ", "")}"
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                    } catch (e: Exception) {
                                        CrashlyticsUtils.logNonFatal(e)
                                        submitErrorMessage = context.getString(R.string.help_whatsapp_error)
                                    }
                                }
                            )
                        }

                        SupportContactRow(
                            icon = Icons.Default.Email,
                            iconCd = stringResource(R.string.cd_email),
                            label = stringResource(R.string.help_email_label),
                            value = supportEmail,
                            actionText = stringResource(R.string.help_email_action),
                            testTag = "help_email_support_row",
                            onClick = {
                                try {
                                    val intent = Intent(Intent.ACTION_SENDTO).apply {
                                        data = Uri.parse("mailto:$supportEmail")
                                        putExtra(Intent.EXTRA_SUBJECT, emailSubject)
                                    }
                                    context.startActivity(intent)
                                } catch (_: Exception) {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(ClipData.newPlainText("Support Email", supportEmail))
                                    emailCopiedNotice = true
                                }
                            }
                        )

                        if (emailCopiedNotice) {
                            Text(
                                text = stringResource(R.string.help_email_copied, supportEmail),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = colorScheme.primary
                            )
                        }
                    }
                }
            }

            item(key = "help_message_form") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = stringResource(R.string.cd_send),
                                tint = colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.help_form_title),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.help_form_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        OutlinedTextField(
                            value = supportSubject,
                            onValueChange = { supportSubject = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("support_subject_input"),
                            label = { Text(stringResource(R.string.help_form_subject_label)) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = colorScheme.primary,
                                unfocusedBorderColor = colorScheme.outlineVariant,
                                focusedContainerColor = colorScheme.surface,
                                unfocusedContainerColor = colorScheme.surface
                            )
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = supportMessage,
                            onValueChange = { supportMessage = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 120.dp)
                                .testTag("support_message_input"),
                            label = { Text(stringResource(R.string.help_form_message_label)) },
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = colorScheme.primary,
                                unfocusedBorderColor = colorScheme.outlineVariant,
                                focusedContainerColor = colorScheme.surface,
                                unfocusedContainerColor = colorScheme.surface
                            )
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        submitSuccessMessage?.let { successMsg ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                color = colorScheme.primaryContainer,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = successMsg,
                                    modifier = Modifier.padding(12.dp),
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = colorScheme.onPrimaryContainer
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        submitErrorMessage?.let { errMsg ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                color = colorScheme.errorContainer,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = errMsg,
                                    modifier = Modifier.padding(12.dp),
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = colorScheme.onErrorContainer
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        Button(
                            onClick = {
                                if (supportSubject.isBlank() || supportMessage.isBlank()) {
                                    submitErrorMessage = context.getString(R.string.help_form_missing_fields)
                                    return@Button
                                }
                                val authUid = FirebaseAuth.getInstance().currentUser?.uid
                                if (authUid.isNullOrBlank()) {
                                    submitErrorMessage = context.getString(R.string.help_form_sign_in_required)
                                    return@Button
                                }
                                isSubmitting = true
                                submitErrorMessage = null
                                submitSuccessMessage = null

                                coroutineScope.launch {
                                    try {
                                        val db = FirestoreProvider.get(context)
                                        val userName = userSession.getUserName()
                                        val ticketData = hashMapOf(
                                            "userId" to authUid,
                                            "userName" to userName,
                                            "recipient" to DEFAULT_SUPPORT_EMAIL,
                                            "subject" to supportSubject.trim(),
                                            "message" to supportMessage.trim(),
                                            "status" to "pending",
                                            "createdAt" to FieldValue.serverTimestamp()
                                        )
                                        db.collection("support_tickets")
                                            .add(ticketData)
                                            .addOnSuccessListener {
                                                isSubmitting = false
                                                val successMsg = context.getString(R.string.help_form_success)
                                                submitSuccessMessage = successMsg
                                                supportSubject = ""
                                                supportMessage = ""
                                                coroutineScope.launch {
                                                    snackbarHostState.showSnackbar(successMsg)
                                                }
                                            }
                                            .addOnFailureListener { e ->
                                                android.util.Log.w("HelpSupport", "Support ticket submission failed", e)
                                                isSubmitting = false
                                                submitErrorMessage = context.getString(
                                                    R.string.help_form_error_prefix,
                                                    context.getString(R.string.settings_retry)
                                                )
                                            }
                                    } catch (e: Exception) {
                                        android.util.Log.w("HelpSupport", "Support ticket submission error", e)
                                        isSubmitting = false
                                        submitErrorMessage = context.getString(
                                            R.string.help_form_error_prefix,
                                            context.getString(R.string.settings_retry)
                                        )
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("support_submit_button"),
                            enabled = !isSubmitting,
                            shape = RoundedCornerShape(15.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colorScheme.primary,
                                contentColor = colorScheme.onPrimary
                            )
                        ) {
                            if (isSubmitting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.help_form_sending),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.help_form_send_cta),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                                )
                            }
                        }
                    }
                }
            }

            item(key = "help_faq_header") {
                HelpFaqHeaderControls(
                    searchQuery = searchQuery,
                    selectedCategory = selectedCategory,
                    onSearchQueryChange = {
                        searchQuery = it
                        expandedFaqId = null
                    },
                    onCategorySelected = {
                        selectedCategory = it
                        expandedFaqId = null
                    }
                )
            }

            if (filteredFaqs.isEmpty()) {
                item(key = "help_faq_empty") {
                    HelpFaqEmptyState(
                        hasActiveFilters = hasActiveFaqFilters,
                        onClearFilters = {
                            searchQuery = ""
                            selectedCategory = HelpFaqCategory.ALL
                            expandedFaqId = null
                        }
                    )
                }
            } else {
                items(
                    count = filteredFaqs.size,
                    key = { index -> filteredFaqs[index].id }
                ) { index ->
                    val item = filteredFaqs[index]
                    val isExpanded = expandedFaqId == item.id
                    HelpFaqAccordionCard(
                        item = item,
                        index = index,
                        isExpanded = isExpanded,
                        onToggle = { expandedFaqId = if (isExpanded) null else item.id }
                    )
                }
            }

            item(key = "help_bottom_spacer") {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
