package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.SadhakAvatar
import com.example.ui.components.formatSadhakRating
import com.example.ui.models.SadhakItem
import com.example.ui.theme.online
import com.example.utils.Pricing
import com.example.utils.localizedString
import kotlinx.coroutines.launch

/**
 * Poochho Consultation Sheet (Tile 01):
 * User can explain any kind of problem (typed or spoken) and consult with a Sadhak via Chat or Voice Call.
 */
@Suppress("UNUSED_PARAMETER")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PoochhoProblemConsultSheet(
    sadhaks: List<SadhakItem>,
    onStartChat: (SadhakItem, String) -> Unit,
    onStartCall: (SadhakItem, String) -> Unit,
    onDismiss: () -> Unit,
    initialCategory: String? = null,
    isHindi: Boolean = false,
    language: String = if (isHindi) "hi" else "en"
) {
    val context = LocalContext.current
    val isHi = language == "hi" || isHindi

    val quickProblems = remember(isHi) {
        listOf(
            context.localizedString(R.string.poochho_cat_career, isHi),
            context.localizedString(R.string.poochho_cat_marriage, isHi),
            context.localizedString(R.string.poochho_cat_health, isHi),
            context.localizedString(R.string.poochho_cat_guidance, isHi),
            context.localizedString(R.string.poochho_cat_family, isHi),
            context.localizedString(R.string.poochho_cat_sadhana, isHi)
        )
    }

    var problemText by remember { mutableStateOf("") }
    var selectedCategory by remember(isHi, initialCategory) {
        mutableStateOf(initialCategory ?: quickProblems.first())
    }
    var selectedSadhak by remember(sadhaks) { mutableStateOf<SadhakItem?>(null) }
    val poochhoScope = rememberCoroutineScope()
    val poochhoSnackbarHostState = remember { SnackbarHostState() }
    fun showPoochhoSnack(msg: String) {
        poochhoScope.launch {
            poochhoSnackbarHostState.showSnackbar(msg)
        }
    }

    val colorScheme = MaterialTheme.colorScheme
    val sheetBg = colorScheme.surface
    val insetBg = colorScheme.surfaceContainerLow
    val mutedTintedBg = colorScheme.surfaceContainerHigh
    val borderColor = colorScheme.outlineVariant
    val primaryColor = colorScheme.primary
    val inkPrimary = colorScheme.onSurface
    val inkMuted = colorScheme.onSurfaceVariant

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = sheetBg,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Surface(
                shape = CircleShape,
                color = borderColor,
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 8.dp)
                    .size(width = 36.dp, height = 4.dp)
            ) {}
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .navigationBarsPadding()
                .imePadding()
                .testTag("poochho_consult_sheet")
        ) {
            SnackbarHost(hostState = poochhoSnackbarHostState)
            // Header: "Poochho · 01"
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = context.localizedString(R.string.poochho_title, isHi),
                            style = MaterialTheme.typography.headlineSmall,
                            color = inkPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = mutedTintedBg,
                            border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.3f))
                        ) {
                            Text(
                                text = context.localizedString(R.string.poochho_badge, isHi),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = primaryColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text(
                        text = context.localizedString(R.string.poochho_subtitle, isHi),
                        style = MaterialTheme.typography.bodySmall,
                        color = inkMuted
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = insetBg,
                    border = BorderStroke(1.dp, borderColor),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { onDismiss() }
                        .testTag("poochho_close_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = context.localizedString(R.string.poochho_close_cd, isHi),
                            tint = inkPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Quick Category Chips
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(quickProblems, key = { it }) { cat ->
                    val isSelected = selectedCategory == cat
                    Surface(
                        shape = CircleShape,
                        color = if (isSelected) primaryColor else sheetBg,
                        border = BorderStroke(1.dp, if (isSelected) primaryColor else borderColor),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp)
                            .clip(CircleShape)
                            .clickable {
                                selectedCategory = cat
                                if (problemText.isBlank()) {
                                    problemText = context.localizedString(R.string.poochho_prefill_template, isHi, cat)
                                }
                            }
                            .testTag("poochho_cat_chip_${quickProblems.indexOf(cat)}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = cat,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) colorScheme.onPrimary else inkMuted,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Problem Input Box
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = insetBg,
                border = BorderStroke(1.dp, borderColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    OutlinedTextField(
                        value = problemText,
                        onValueChange = { problemText = it.take(500) },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = inkPrimary),
                        placeholder = {
                            Text(
                                text = context.localizedString(R.string.poochho_input_hint, isHi),
                                style = MaterialTheme.typography.bodyMedium,
                                color = inkMuted
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedTextColor = inkPrimary,
                            unfocusedTextColor = inkPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 84.dp, max = 180.dp)
                            .testTag("poochho_problem_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${problemText.length}/500",
                            style = MaterialTheme.typography.labelSmall,
                            color = inkMuted,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        if (problemText.isNotBlank()) {
                            Text(
                                text = context.localizedString(R.string.poochho_clear, isHi),
                                style = MaterialTheme.typography.labelMedium,
                                color = inkMuted,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(MaterialTheme.shapes.medium)
                                    .clickable { problemText = "" }
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                                    .testTag("poochho_clear_button")
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Sadhak Selection Row
            Text(
                text = context.localizedString(R.string.poochho_select_sadhak, isHi),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = inkPrimary
            )

            Spacer(modifier = Modifier.height(8.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(sadhaks, key = { it.id }) { sadhak ->
                    val isSelected = selectedSadhak?.id == sadhak.id
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isSelected) colorScheme.primaryContainer.copy(alpha = 0.55f) else sheetBg,
                        border = BorderStroke(1.5.dp, if (isSelected) primaryColor else borderColor),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { selectedSadhak = sadhak }
                            .testTag("poochho_sadhak_chip_${sadhak.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SadhakAvatar(
                                sadhak = sadhak,
                                isHindi = isHi,
                                size = 36.dp,
                                borderColor = if (sadhak.isOnline) colorScheme.online else null,
                                borderWidth = if (sadhak.isOnline) 2.dp else 0.dp,
                                backgroundColor = colorScheme.surfaceVariant,
                                initialTextColor = inkPrimary,
                                initialFontSize = MaterialTheme.typography.labelLarge.fontSize,
                                showOnlineBadge = true,
                                onlineBadgeSize = 9.dp,
                                onlineBadgeColor = colorScheme.online,
                                onlineBadgeBorderWidth = 1.5.dp
                            )

                            Column {
                                Text(
                                    text = if (isHi) sadhak.nameHi.ifBlank { sadhak.nameEn } else sadhak.nameEn,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = inkPrimary
                                )
                                val sadhakRate = context.localizedString(
                                    R.string.poochho_rate_per_min,
                                    isHi,
                                    Pricing.displayChatRate(sadhak)
                                )
                                val hasRating = sadhak.rating.isNotBlank() && (sadhak.rating.toDoubleOrNull() ?: 0.0) > 0.0
                                val ratingLabel = formatSadhakRating(if (hasRating) sadhak.rating else "", isHi)
                                Text(
                                    text = "$sadhakRate · $ratingLabel",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = inkMuted
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Dual CTA Buttons: Chat & Voice Call (disabled until user selects a Sadhak)
            val chosenSadhak = selectedSadhak
            val canConsult = chosenSadhak != null && chosenSadhak.isOnline
            if (chosenSadhak == null) {
                Text(
                    text = context.localizedString(R.string.poochho_tap_sadhak_hint, isHi),
                    style = MaterialTheme.typography.bodySmall,
                    color = inkMuted,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            } else if (!chosenSadhak.isOnline) {
                Text(
                    text = context.localizedString(R.string.poochho_sadhak_offline_hint, isHi),
                    style = MaterialTheme.typography.bodySmall,
                    color = inkMuted,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Primary: Chat
                Surface(
                    shape = RoundedCornerShape(15.dp),
                    color = if (canConsult) primaryColor else colorScheme.surfaceVariant,
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .clickable(enabled = canConsult) {
                            val active = chosenSadhak ?: return@clickable
                            onStartChat(active, problemText)
                            onDismiss()
                        }
                        .testTag("poochho_chat_cta")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Chat,
                            contentDescription = context.localizedString(R.string.poochho_chat_label, isHi),
                            tint = if (canConsult) colorScheme.onPrimary else inkMuted,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        val chatLabel = if (chosenSadhak != null) {
                            context.localizedString(R.string.poochho_chat_rate, isHi, Pricing.displayChatRate(chosenSadhak))
                        } else {
                            context.localizedString(R.string.poochho_chat_label, isHi)
                        }
                        Text(
                            text = chatLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (canConsult) colorScheme.onPrimary else inkMuted,
                            maxLines = 1
                        )
                    }
                }

                // Secondary: Call
                Surface(
                    shape = RoundedCornerShape(15.dp),
                    color = if (canConsult) sheetBg else colorScheme.surfaceVariant,
                    border = BorderStroke(1.5.dp, if (canConsult) primaryColor else borderColor),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .clickable(enabled = canConsult) {
                            val active = chosenSadhak ?: return@clickable
                            onStartCall(active, problemText)
                            onDismiss()
                        }
                        .testTag("poochho_call_cta")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Phone,
                            contentDescription = context.localizedString(R.string.poochho_call_label, isHi),
                            tint = if (canConsult) inkPrimary else inkMuted,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        val callLabel = if (chosenSadhak != null) {
                            context.localizedString(R.string.poochho_call_rate, isHi, Pricing.displayCallRate(chosenSadhak))
                        } else {
                            context.localizedString(R.string.poochho_call_label, isHi)
                        }
                        Text(
                            text = callLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (canConsult) inkPrimary else inkMuted,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}
