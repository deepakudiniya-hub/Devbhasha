package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.DevSheetDragHandle
import com.example.ui.components.SadhakAvatar
import com.example.ui.components.formatSadhakRating
import com.example.ui.models.SadhakItem
import com.example.ui.theme.DeepSaffron
import com.example.ui.theme.LocalDarkTheme
import com.example.ui.theme.OnPrimaryLight
import com.example.ui.theme.online
import com.example.utils.HapticFeedbackHelper
import com.example.utils.Pricing
import com.example.utils.localizedString

/**
 * Poocha 2-Step Consultation Sheet:
 * Step 1: Select a category and write the question.
 * Step 2: Review category/question, pick a Sadhak, and start Chat or Voice Call.
 */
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
    val haptic = LocalHapticFeedback.current
    val isDark = LocalDarkTheme.current
    val isHi = language.lowercase() in listOf("hi", "hindi") || isHindi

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

    var currentStep by rememberSaveable { mutableIntStateOf(1) }
    var problemText by rememberSaveable { mutableStateOf("") }
    var isInputFocused by remember { mutableStateOf(false) }
    var selectedCategory by rememberSaveable(isHi, initialCategory) {
        mutableStateOf(initialCategory ?: quickProblems.first())
    }
    var selectedSadhak by remember(sadhaks) { mutableStateOf<SadhakItem?>(null) }

    val colorScheme = MaterialTheme.colorScheme
    val sheetBg = colorScheme.background
    val cardBg = if (isDark) colorScheme.surfaceContainerLow else colorScheme.surfaceContainerLowest
    val elevatedFieldBg = if (isDark) colorScheme.surfaceContainer else Color.White
    val borderColor = colorScheme.outline
    val topEdgeBorder = if (isDark) colorScheme.outline else colorScheme.outline.copy(alpha = 0.9f)
    val primaryColor = if (isDark) DeepSaffron else colorScheme.primary
    val primaryFg = if (isDark) OnPrimaryLight else colorScheme.onPrimary
    val primaryAccentText = colorScheme.primary
    val inkPrimary = colorScheme.onSurface
    val inkMuted = colorScheme.onSurfaceVariant
    val hasOnlineSadhak = remember(sadhaks) { sadhaks.any { it.isOnline } }

    val inputBorderColor by animateColorAsState(
        targetValue = if (isInputFocused) primaryColor else borderColor,
        animationSpec = tween(durationMillis = 160),
        label = "poochho_input_border"
    )

    val sheetShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBg,
        scrimColor = Color.Black.copy(alpha = 0.45f),
        tonalElevation = 0.dp,
        shape = sheetShape,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(sheetShape)
                .background(sheetBg)
                .drawWithContent {
                    drawContent()
                    // Crisp 1dp hairline border along the top rounded corners and sides
                    val strokePx = 1.dp.toPx()
                    val half = strokePx / 2f
                    val radius = 24.dp.toPx()
                    val path = Path().apply {
                        moveTo(half, size.height)
                        lineTo(half, radius + half)
                        quadraticTo(half, half, radius + half, half)
                        lineTo(size.width - radius - half, half)
                        quadraticTo(size.width - half, half, size.width - half, radius + half)
                        lineTo(size.width - half, size.height)
                    }
                    drawPath(
                        path = path,
                        color = topEdgeBorder,
                        style = Stroke(width = strokePx)
                    )
                }
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(bottom = 18.dp)
                .testTag("poochho_consult_sheet")
        ) {
            // Visible top drag handle
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                DevSheetDragHandle()
            }

            // Header: bold "Poocha", compact "Step X of 2" label, and 48dp Close button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = context.localizedString(R.string.poochho_title, isHi),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = context.localizedString(R.string.poochho_step_of, isHi, currentStep),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = primaryAccentText,
                        maxLines = 1,
                        modifier = Modifier.testTag("poochho_step_indicator")
                    )
                }

                IconButton(
                    onClick = {
                        HapticFeedbackHelper.playLightTap(haptic)
                        onDismiss()
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("poochho_close_button")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = cardBg,
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier.size(36.dp)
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
            }

            // Subtle 2-step progress bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(primaryColor)
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(if (currentStep >= 2) primaryColor else borderColor)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            AnimatedContent(
                targetState = currentStep,
                transitionSpec = {
                    val forward = targetState > initialState
                    (fadeIn(tween(180)) + slideInHorizontally(tween(180)) { if (forward) it / 6 else -it / 6 }) togetherWith
                        (fadeOut(tween(140)) + slideOutHorizontally(tween(140)) { if (forward) -it / 6 else it / 6 })
                },
                label = "poochho_step_content"
            ) { step ->
                if (step == 1) {
                    PoochaStepOneContent(
                        quickProblems = quickProblems,
                        selectedCategory = selectedCategory,
                        problemText = problemText,
                        isInputFocused = isInputFocused,
                        hasOnlineSadhak = hasOnlineSadhak,
                        isHi = isHi,
                        isDark = isDark,
                        elevatedFieldBg = elevatedFieldBg,
                        borderColor = borderColor,
                        inputBorderColor = inputBorderColor,
                        primaryColor = primaryColor,
                        primaryFg = primaryFg,
                        primaryAccentText = primaryAccentText,
                        inkPrimary = inkPrimary,
                        inkMuted = inkMuted,
                        onSelectCategory = { cat ->
                            HapticFeedbackHelper.playLightTap(haptic)
                            selectedCategory = cat
                            if (problemText.isBlank()) {
                                problemText = context.localizedString(R.string.poochho_prefill_template, isHi, cat)
                            }
                        },
                        onProblemTextChange = { problemText = it.take(500) },
                        onFocusChanged = { isInputFocused = it },
                        onClearText = {
                            HapticFeedbackHelper.playLightTap(haptic)
                            problemText = ""
                        },
                        onContinue = {
                            HapticFeedbackHelper.playLightTap(haptic)
                            currentStep = 2
                        }
                    )
                } else {
                    PoochaStepTwoContent(
                        selectedCategory = selectedCategory,
                        problemText = problemText,
                        sadhaks = sadhaks,
                        selectedSadhak = selectedSadhak,
                        isHi = isHi,
                        isDark = isDark,
                        cardBg = cardBg,
                        borderColor = borderColor,
                        primaryColor = primaryColor,
                        primaryFg = primaryFg,
                        primaryAccentText = primaryAccentText,
                        inkPrimary = inkPrimary,
                        inkMuted = inkMuted,
                        onEditQuestion = {
                            HapticFeedbackHelper.playLightTap(haptic)
                            currentStep = 1
                        },
                        onSelectSadhak = { sadhak ->
                            HapticFeedbackHelper.playLightTap(haptic)
                            selectedSadhak = if (selectedSadhak?.id == sadhak.id) null else sadhak
                        },
                        onStartChat = { active ->
                            HapticFeedbackHelper.playLightTap(haptic)
                            onStartChat(active, problemText)
                            onDismiss()
                        },
                        onStartCall = { active ->
                            HapticFeedbackHelper.playLightTap(haptic)
                            onStartCall(active, problemText)
                            onDismiss()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun PoochaStepOneContent(
    quickProblems: List<String>,
    selectedCategory: String,
    problemText: String,
    isInputFocused: Boolean,
    hasOnlineSadhak: Boolean,
    isHi: Boolean,
    isDark: Boolean,
    elevatedFieldBg: Color,
    borderColor: Color,
    inputBorderColor: Color,
    primaryColor: Color,
    primaryFg: Color,
    primaryAccentText: Color,
    inkPrimary: Color,
    inkMuted: Color,
    onSelectCategory: (String) -> Unit,
    onProblemTextChange: (String) -> Unit,
    onFocusChanged: (Boolean) -> Unit,
    onClearText: () -> Unit,
    onContinue: () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val canContinue = problemText.trim().isNotEmpty()
    val disabledBg = if (isDark) colorScheme.surfaceContainerHigh else colorScheme.surfaceContainer

    Column(modifier = Modifier.fillMaxWidth()) {
        // Horizontal topic chips with crisp 1dp border on unselected state & 48dp touch targets
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(quickProblems, key = { it }) { cat ->
                val isSelected = selectedCategory == cat
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable { onSelectCategory(cat) }
                        .semantics {
                            selected = isSelected
                            role = Role.Tab
                        }
                        .testTag("poochho_cat_chip_${quickProblems.indexOf(cat)}")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (isSelected) primaryColor else elevatedFieldBg,
                        border = BorderStroke(1.dp, if (isSelected) primaryColor else borderColor),
                        shadowElevation = if (isDark || isSelected) 0.dp else 1.dp
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = cat,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) primaryFg else inkPrimary,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Crisp 1dp warm-bordered elevated white question input container
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = elevatedFieldBg,
            border = BorderStroke(if (isInputFocused) 1.5.dp else 1.dp, inputBorderColor),
            shadowElevation = if (isDark) 0.dp else 1.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)) {
                OutlinedTextField(
                    value = problemText,
                    onValueChange = onProblemTextChange,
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
                        unfocusedTextColor = inkPrimary,
                        cursorColor = primaryColor
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 96.dp, max = 160.dp)
                        .onFocusChanged { onFocusChanged(it.isFocused) }
                        .testTag("poochho_problem_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 12.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (problemText.isNotBlank()) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(role = Role.Button) { onClearText() }
                                .testTag("poochho_clear_button")
                        ) {
                            Text(
                                text = context.localizedString(R.string.poochho_clear, isHi),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = primaryAccentText,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }

                    Text(
                        text = "${problemText.length}/500",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Medium
                        ),
                        color = inkMuted,
                        modifier = Modifier.testTag("poochho_char_counter")
                    )
                }
            }
        }

        if (!hasOnlineSadhak) {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colorScheme.secondaryContainer.copy(alpha = if (isDark) 0.30f else 0.50f),
                border = BorderStroke(1.dp, borderColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .testTag("poochho_offline_notice")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Schedule,
                        contentDescription = null,
                        tint = primaryAccentText,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = context.localizedString(R.string.poochho_no_online_note, isHi),
                        style = MaterialTheme.typography.bodySmall,
                        color = inkMuted
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Full-width primary "Continue to Sadhak" button with distinct muted disabled state
        Button(
            onClick = onContinue,
            enabled = canContinue,
            shape = RoundedCornerShape(14.dp),
            border = if (canContinue) null else BorderStroke(1.dp, borderColor),
            colors = ButtonDefaults.buttonColors(
                containerColor = primaryColor,
                contentColor = primaryFg,
                disabledContainerColor = disabledBg,
                disabledContentColor = inkMuted
            ),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .heightIn(min = 52.dp)
                .testTag("poochho_continue_button")
        ) {
            Text(
                text = context.localizedString(R.string.poochho_continue_to_sadhak, isHi),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun PoochaStepTwoContent(
    selectedCategory: String,
    problemText: String,
    sadhaks: List<SadhakItem>,
    selectedSadhak: SadhakItem?,
    isHi: Boolean,
    isDark: Boolean,
    cardBg: Color,
    borderColor: Color,
    primaryColor: Color,
    primaryFg: Color,
    primaryAccentText: Color,
    inkPrimary: Color,
    inkMuted: Color,
    onEditQuestion: () -> Unit,
    onSelectSadhak: (SadhakItem) -> Unit,
    onStartChat: (SadhakItem) -> Unit,
    onStartCall: (SadhakItem) -> Unit
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val canConsult = selectedSadhak != null && selectedSadhak.isOnline

    Column(modifier = Modifier.fillMaxWidth()) {
        // Selected category chip + "Edit question" action
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = colorScheme.primaryContainer.copy(alpha = if (isDark) 0.4f else 0.7f),
                border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.35f)),
                modifier = Modifier.weight(1f, fill = false)
            ) {
                Text(
                    text = selectedCategory,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = primaryAccentText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }

            TextButton(
                onClick = onEditQuestion,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("poochho_edit_question_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = null,
                    tint = primaryAccentText,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = context.localizedString(R.string.poochho_edit_question, isHi),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = primaryAccentText,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        // Compact draft preview card
        if (problemText.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = cardBg,
                border = BorderStroke(1.dp, borderColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onEditQuestion() }
            ) {
                Text(
                    text = problemText.trim(),
                    style = MaterialTheme.typography.bodySmall,
                    color = inkMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
        } else {
            Spacer(modifier = Modifier.height(6.dp))
        }

        Text(
            text = context.localizedString(R.string.poochho_select_sadhak, isHi),
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = inkPrimary,
            modifier = Modifier.padding(horizontal = 20.dp)
        )

        Spacer(modifier = Modifier.height(8.dp))

        if (sadhaks.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = cardBg,
                border = BorderStroke(1.dp, borderColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                Text(
                    text = context.localizedString(R.string.topic_faq_no_verified_sadhaks, isHi),
                    style = MaterialTheme.typography.bodySmall,
                    color = inkMuted,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                )
            }
        } else {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(horizontal = 20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(sadhaks, key = { it.id }) { sadhak ->
                    val isSelected = selectedSadhak?.id == sadhak.id
                    val cardTint = if (isSelected) {
                        colorScheme.primaryContainer.copy(alpha = if (isDark) 0.35f else 0.6f)
                    } else {
                        cardBg
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = cardTint,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) primaryColor else borderColor
                        ),
                        modifier = Modifier
                            .widthIn(min = 168.dp, max = 236.dp)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectSadhak(sadhak) }
                            .semantics {
                                selected = isSelected
                                role = Role.Button
                            }
                            .testTag("poochho_sadhak_chip_${sadhak.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SadhakAvatar(
                                sadhak = sadhak,
                                isHindi = isHi,
                                size = 38.dp,
                                borderColor = if (sadhak.isOnline) colorScheme.online else null,
                                borderWidth = if (sadhak.isOnline) 1.5.dp else 0.dp,
                                backgroundColor = colorScheme.surfaceVariant,
                                initialTextColor = inkPrimary,
                                initialFontSize = MaterialTheme.typography.labelLarge.fontSize,
                                showOnlineBadge = true,
                                showOfflineBadge = true,
                                onlineBadgeSize = 10.dp,
                                onlineBadgeColor = colorScheme.online,
                                offlineBadgeColor = borderColor,
                                onlineBadgeBorderWidth = 1.5.dp
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = if (isHi) sadhak.nameHi.ifBlank { sadhak.nameEn } else sadhak.nameEn,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = inkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val sadhakRate = context.localizedString(
                                    R.string.poochho_rate_per_min,
                                    isHi,
                                    Pricing.displayChatRate(sadhak)
                                )
                                val hasRating = sadhak.rating.isNotBlank() &&
                                    (sadhak.rating.toDoubleOrNull() ?: 0.0) > 0.0
                                val ratingLabel = formatSadhakRating(if (hasRating) sadhak.rating else "", isHi)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    if (hasRating) {
                                        Icon(
                                            imageVector = Icons.Rounded.Star,
                                            contentDescription = null,
                                            tint = colorScheme.secondary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                    Text(
                                        text = "$ratingLabel · $sadhakRate",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = inkMuted,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Swap cleanly between helper hint and Chat/Call actions
        if (selectedSadhak == null || !canConsult) {
            Text(
                text = context.localizedString(
                    if (selectedSadhak == null) {
                        R.string.poochho_tap_sadhak_hint
                    } else {
                        R.string.poochho_sadhak_offline_hint
                    },
                    isHi
                ),
                style = MaterialTheme.typography.bodySmall,
                color = inkMuted,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
                    .testTag("poochho_selection_hint")
            )
        } else {
            val active = selectedSadhak
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = primaryColor,
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onStartChat(active) }
                        .testTag("poochho_chat_cta")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Chat,
                            contentDescription = null,
                            tint = primaryFg,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = context.localizedString(
                                R.string.poochho_chat_rate,
                                isHi,
                                Pricing.displayChatRate(active)
                            ),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = primaryFg,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = cardBg,
                    border = BorderStroke(1.5.dp, primaryColor),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onStartCall(active) }
                        .testTag("poochho_call_cta")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Phone,
                            contentDescription = null,
                            tint = primaryAccentText,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = context.localizedString(
                                R.string.poochho_call_rate,
                                isHi,
                                Pricing.displayCallRate(active)
                            ),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = primaryAccentText,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
