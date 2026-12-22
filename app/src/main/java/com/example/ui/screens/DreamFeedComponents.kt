package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.models.PublicDreamItem
import com.example.ui.models.SadhakCommentSnippet
import com.example.ui.theme.CardSurface
import com.example.ui.theme.DeepSaffron
import com.example.ui.theme.DeepSaffronAccent
import com.example.ui.theme.DrishtiInsetBg
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.IvoryBg
import com.example.ui.theme.LocalDarkTheme
import com.example.ui.theme.ManropeHindFontFamily
import com.example.ui.theme.MutedInk
import com.example.ui.theme.PrimaryInk
import com.example.ui.theme.SaffronTint
import com.example.ui.theme.SoftContainer
import com.example.ui.theme.StatusGreenPill
import com.example.ui.theme.StatusGreenText
import com.example.ui.theme.StatusOnlineDot
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal val DreamComposerCategories = listOf(
    "Temple",
    "River",
    "Ancestors",
    "Sun & Sky",
    "Sacred Cow"
)

internal sealed interface DreamSymbolVisual {
    data class DrawableSymbol(val resId: Int, val label: String) : DreamSymbolVisual
    data class VectorSymbol(val icon: ImageVector, val label: String) : DreamSymbolVisual
}

internal fun resolveDreamSymbolLabel(tags: List<String>, dreamText: String): DreamSymbolVisual {
    val combined = (tags.joinToString(" ") + " " + dreamText).lowercase(Locale.ENGLISH)
    return when {
        combined.contains("temple") || combined.contains("mandir") || combined.contains("shiva") ||
            combined.contains("lingam") || combined.contains("शिव") || combined.contains("मंदिर") ->
            DreamSymbolVisual.DrawableSymbol(R.drawable.ic_spiritual_om, "Temple")

        combined.contains("river") || combined.contains("water") || combined.contains("ganga") ||
            combined.contains("जल") || combined.contains("गंगा") || combined.contains("नदी") ->
            DreamSymbolVisual.VectorSymbol(Icons.Outlined.WaterDrop, "River")

        combined.contains("ancestor") || combined.contains("pitru") || combined.contains("पितृ") ||
            combined.contains("पूर्वज") ->
            DreamSymbolVisual.VectorSymbol(Icons.Outlined.SelfImprovement, "Ancestors")

        combined.contains("cow") || combined.contains("gau") || combined.contains("lotus") ||
            combined.contains("गाय") || combined.contains("कमल") ->
            DreamSymbolVisual.DrawableSymbol(R.drawable.ic_spiritual_lotus, "Sacred Cow")

        combined.contains("sun") || combined.contains("surya") || combined.contains("sky") ||
            combined.contains("सूर्य") ->
            DreamSymbolVisual.VectorSymbol(Icons.Outlined.WbSunny, "Sun & Sky")

        combined.contains("moon") || combined.contains("night") || combined.contains("chandra") ->
            DreamSymbolVisual.VectorSymbol(Icons.Outlined.NightsStay, "Night Sky")

        else -> DreamSymbolVisual.VectorSymbol(Icons.Outlined.Bedtime, tags.firstOrNull().orEmpty().ifBlank { "Dream" })
    }
}

internal fun matchesDreamSymbolFilter(dream: PublicDreamItem, filter: String): Boolean {
    if (filter == "All") return true
    val combined = (dream.tags.joinToString(" ") + " " + dream.dreamText).lowercase(Locale.ENGLISH)
    return when (filter) {
        "Temple" -> combined.contains("temple") || combined.contains("mandir") || combined.contains("shiva") || combined.contains("मंदिर") || combined.contains("शिव")
        "River" -> combined.contains("river") || combined.contains("water") || combined.contains("ganga") || combined.contains("नदी") || combined.contains("जल")
        "Ancestors" -> combined.contains("ancestor") || combined.contains("pitru") || combined.contains("पितृ") || combined.contains("पूर्वज")
        "Sun & Sky" -> combined.contains("sun") || combined.contains("surya") || combined.contains("sky") || combined.contains("moon") || combined.contains("सूर्य")
        "Sacred Cow" -> combined.contains("cow") || combined.contains("gau") || combined.contains("lotus") || combined.contains("गाय")
        else -> true
    }
}

/**
 * Share Your Dream Composer Content (used inside the ModalBottomSheet).
 * Real named seekers only — NO Anonymous toggle.
 * Clears dreamInput and selectedCategory ONLY inside the onSuccess callback.
 */
@Composable
fun ShareDreamSheetContent(
    seekerName: String,
    isPosting: Boolean,
    isHindi: Boolean,
    onShareDream: (text: String, category: String, onSuccess: () -> Unit) -> Unit,
    onAskSadhakPrivate: (text: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var dreamInput by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("") }
    val focusManager = LocalFocusManager.current
    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val inkPrimary = if (isDark) colorScheme.onSurface else PrimaryInk
    val inkMuted = if (isDark) colorScheme.onSurfaceVariant else MutedInk
    val primaryColor = if (isDark) colorScheme.primary else DeepSaffron
    val softBg = if (isDark) colorScheme.surfaceVariant else SoftContainer
    val borderColor = if (isDark) colorScheme.outlineVariant else HairlineBorder

    val resolvedName = seekerName.trim()
        .takeIf { it.isNotBlank() && !it.equals("Anonymous", ignoreCase = true) }
        ?: if (isHindi) "साधक" else "Seeker"

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 24.dp)
            .padding(bottom = 24.dp)
            .testTag("post_dream_input_sheet")
    ) {
        Text(
            text = if (isHindi) "अपना सपना साझा करें" else "Share Your Dream",
            style = MaterialTheme.typography.headlineSmall.copy(
                fontSize = 22.sp,
                letterSpacing = 0.sp,
                color = inkPrimary
            )
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = if (isHindi) {
                "सार्वजनिक पोस्ट · $resolvedName के रूप में · सत्यापित साधक उत्तर सामान्यतः 24 घंटे में।"
            } else {
                "Public post · Verified Sadhak reply usually within 24 hours."
            },
            fontFamily = ManropeHindFontFamily,
            fontSize = 12.5.sp,
            color = inkMuted
        )

        Spacer(modifier = Modifier.height(14.dp))

        OutlinedTextField(
            value = dreamInput,
            onValueChange = { dreamInput = it },
            enabled = !isPosting,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("dream_text_input"),
            placeholder = {
                Text(
                    text = if (isHindi) {
                        "सपने में दिखे प्रतीक, मंदिर, नदी, पूर्वज या भावनाओं का वर्णन करें..."
                    } else {
                        "Describe symbols, temples, river, ancestors, or feelings from your dream..."
                    },
                    fontFamily = ManropeHindFontFamily,
                    fontSize = 14.sp,
                    color = inkMuted,
                    fontStyle = FontStyle.Italic
                )
            },
            minLines = 4,
            maxLines = 6,
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = primaryColor,
                unfocusedBorderColor = borderColor,
                focusedContainerColor = if (isDark) colorScheme.surface else IvoryBg,
                unfocusedContainerColor = if (isDark) colorScheme.surface else IvoryBg,
                focusedTextColor = inkPrimary,
                unfocusedTextColor = inkPrimary
            )
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DreamComposerCategories.forEach { category ->
                val isSelected = selectedCategory == category
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (isSelected) primaryColor else softBg,
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) primaryColor else borderColor
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 40.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(enabled = !isPosting) {
                            selectedCategory = if (isSelected) "" else category
                        }
                        .testTag("composer_category_${category.lowercase().replace(" ", "_")}")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = category,
                            fontFamily = ManropeHindFontFamily,
                            fontSize = 12.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) Color.White else inkPrimary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = {
                focusManager.clearFocus()
                val textToPost = dreamInput
                val categoryToPost = selectedCategory
                onShareDream(textToPost, categoryToPost) {
                    dreamInput = ""
                    selectedCategory = ""
                }
            },
            enabled = !isPosting && dreamInput.isNotBlank(),
            shape = RoundedCornerShape(999.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = primaryColor,
                contentColor = if (isDark) colorScheme.onPrimary else Color.White,
                disabledContainerColor = primaryColor.copy(alpha = 0.4f),
                disabledContentColor = Color.White.copy(alpha = 0.85f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .testTag("post_dream_button")
        ) {
            if (isPosting) {
                CircularProgressIndicator(
                    color = Color.White,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isHindi) "भेजा जा रहा है..." else "Sharing...",
                    fontFamily = ManropeHindFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            } else {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isHindi) "$resolvedName के नाम से पोस्ट करें" else "Post as $resolvedName",
                    fontFamily = ManropeHindFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            TextButton(
                onClick = {
                    focusManager.clearFocus()
                    onAskSadhakPrivate(dreamInput)
                },
                enabled = !isPosting,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("ask_sadhak_private_link")
            ) {
                Text(
                    text = if (isHindi) "गोपनीयता चाहिए? 1:1 पूछा में पूछें" else "Prefer privacy? Ask in 1:1 Poocha",
                    fontFamily = ManropeHindFontFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isDark) colorScheme.primary else DeepSaffronAccent
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = if (isDark) colorScheme.primary else DeepSaffronAccent,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

/**
 * Backward-compatible wrapper preserving DreamComposerCard signature if referenced elsewhere.
 */
@Composable
fun DreamComposerCard(
    seekerName: String,
    isPosting: Boolean,
    onShareDream: (text: String, category: String, onSuccess: () -> Unit) -> Unit,
    onAskSadhakPrivate: (text: String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = CardSurface,
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        ShareDreamSheetContent(
            seekerName = seekerName,
            isPosting = isPosting,
            isHindi = false,
            onShareDream = onShareDream,
            onAskSadhakPrivate = onAskSadhakPrivate,
            modifier = Modifier.padding(top = 18.dp)
        )
    }
}

/**
 * Editorial Dream Card (24.dp radius, #FFFDF9, 1.dp #E5DACB border).
 * Shows real seeker name + city + time, symbol pill, full dream text,
 * signature Verified Sadhak Drishti inset (#FAF1E6 with 3.dp left #C2410C bar — NEVER permanently truncated),
 * and bottom row: Pranam, Discuss count, Save, plus Report/Block overflow menu.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DreamConsultationCard(
    dream: PublicDreamItem,
    isSaved: Boolean = false,
    onCardClick: () -> Unit = {},
    onPranamClick: () -> Unit,
    onDiscussClick: () -> Unit,
    onSaveClick: () -> Unit = {},
    onConsultClick: () -> Unit,
    onReportClick: () -> Unit = {},
    onBlockClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val cardBg = if (isDark) colorScheme.surfaceContainerLow else CardSurface
    val borderColor = if (isDark) colorScheme.outlineVariant else HairlineBorder
    val primaryColor = if (isDark) colorScheme.primary else DeepSaffron
    val accentColor = if (isDark) colorScheme.primary else DeepSaffronAccent
    val inkPrimary = if (isDark) colorScheme.onSurface else PrimaryInk
    val inkMuted = if (isDark) colorScheme.onSurfaceVariant else MutedInk
    val softBg = if (isDark) colorScheme.surfaceVariant else SoftContainer

    val displayAuthor = dream.authorName.trim()
        .takeIf { it.isNotBlank() && !it.equals("Anonymous", ignoreCase = true) }
        ?: "Seeker"
    val timeLabel = formatDreamRelativeTime(dream.timestamp)
    val metaLine = if (dream.authorCity.isNotBlank()) "${dream.authorCity} · $timeLabel" else timeLabel
    val symbolVisual = remember(dream.dreamId, dream.tags, dream.dreamText) {
        resolveDreamSymbolLabel(dream.tags, dream.dreamText)
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cardBg,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 1.5.dp,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onCardClick)
            .testTag("dream_card_${dream.dreamId}")
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            // Seeker identity header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (isDark) colorScheme.primaryContainer else SaffronTint)
                        .border(1.dp, primaryColor.copy(alpha = 0.25f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = displayAuthor.take(1).uppercase(Locale.getDefault()),
                        fontFamily = ManropeHindFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryColor
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayAuthor,
                        fontFamily = ManropeHindFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = metaLine,
                        fontFamily = ManropeHindFontFamily,
                        fontSize = 12.sp,
                        color = inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("dream_menu_button_${dream.dreamId}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreHoriz,
                            contentDescription = "Dream options",
                            tint = inkMuted
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = cardBg
                    ) {
                        DropdownMenuItem(
                            text = { Text("Report Dream", color = MaterialTheme.colorScheme.error, fontSize = 13.sp) },
                            onClick = {
                                menuExpanded = false
                                onReportClick()
                            },
                            modifier = Modifier.testTag("dream_report_button_${dream.dreamId}")
                        )
                        DropdownMenuItem(
                            text = { Text("Block Seeker", color = inkPrimary, fontSize = 13.sp) },
                            onClick = {
                                menuExpanded = false
                                onBlockClick()
                            },
                            modifier = Modifier.testTag("dream_block_button_${dream.dreamId}")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Symbol pill
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (isDark) colorScheme.primaryContainer.copy(alpha = 0.5f) else SaffronTint,
                    border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.2f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        when (symbolVisual) {
                            is DreamSymbolVisual.DrawableSymbol -> Icon(
                                painter = painterResource(id = symbolVisual.resId),
                                contentDescription = null,
                                tint = primaryColor,
                                modifier = Modifier.size(13.dp)
                            )
                            is DreamSymbolVisual.VectorSymbol -> Icon(
                                imageVector = symbolVisual.icon,
                                contentDescription = null,
                                tint = primaryColor,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        val label = when (symbolVisual) {
                            is DreamSymbolVisual.DrawableSymbol -> symbolVisual.label
                            is DreamSymbolVisual.VectorSymbol -> symbolVisual.label
                        }
                        Text(
                            text = label,
                            fontFamily = ManropeHindFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentColor
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Full dream text (never truncated)
            Text(
                text = dream.dreamText,
                fontFamily = ManropeHindFontFamily,
                fontSize = 14.5.sp,
                lineHeight = 22.sp,
                color = inkPrimary
            )

            // Signature Verified Sadhak Drishti Inset (#FAF1E6 tint + 3.dp left #C2410C accent bar)
            if (dream.topSadhakComment != null) {
                Spacer(modifier = Modifier.height(14.dp))
                VerifiedSadhakDrishtiInset(
                    sadhakComment = dream.topSadhakComment,
                    showDeepLink = false,
                    onDeepConsultClick = onConsultClick
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = borderColor)
            Spacer(modifier = Modifier.height(4.dp))

            // Bottom row: Pranam, Discuss, Save
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onPranamClick)
                            .padding(horizontal = 10.dp)
                            .testTag("pranam_button_${dream.dreamId}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.VolunteerActivism,
                                contentDescription = "Pranam",
                                tint = if (dream.isLikedByMe) primaryColor else inkMuted,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Pranam · ${dream.likeCount}",
                                fontFamily = ManropeHindFontFamily,
                                fontSize = 12.5.sp,
                                fontWeight = if (dream.isLikedByMe) FontWeight.Bold else FontWeight.Medium,
                                color = if (dream.isLikedByMe) primaryColor else inkMuted
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onDiscussClick)
                            .padding(horizontal = 10.dp)
                            .testTag("discuss_button_${dream.dreamId}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.ChatBubbleOutline,
                                contentDescription = "Discuss",
                                tint = inkMuted,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${dream.commentCount}",
                                fontFamily = ManropeHindFontFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = inkMuted
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onSaveClick,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("save_dream_button_${dream.dreamId}")
                ) {
                    Icon(
                        imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = if (isSaved) "Remove saved dream" else "Save dream",
                        tint = if (isSaved) primaryColor else inkMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

/**
 * Signature Verified Sadhak Drishti Inset:
 * #FAF1E6 tint with 3.dp left #C2410C accent bar — displays full text, never clipped to 2 lines.
 */
@Composable
fun VerifiedSadhakDrishtiInset(
    sadhakComment: SadhakCommentSnippet,
    showDeepLink: Boolean = false,
    onDeepConsultClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val insetBg = if (isDark) colorScheme.surfaceVariant.copy(alpha = 0.72f) else DrishtiInsetBg
    val accentBarColor = if (isDark) colorScheme.primary else DeepSaffron
    val inkPrimary = if (isDark) colorScheme.onSurface else PrimaryInk
    val inkMuted = if (isDark) colorScheme.onSurfaceVariant else MutedInk

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = insetBg,
        modifier = modifier
            .fillMaxWidth()
            .testTag("sadhak_highlight_box")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            // 3.dp left #C2410C accent bar
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight()
                    .background(accentBarColor)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Verified,
                        contentDescription = null,
                        tint = StatusOnlineDot,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "VERIFIED SADHAK DRISHTI",
                        fontFamily = ManropeHindFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.7.sp,
                        color = accentBarColor
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = sadhakComment.authorName.ifBlank { "Verified Sadhak" },
                    fontFamily = ManropeHindFontFamily,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = inkMuted
                )
                Spacer(modifier = Modifier.height(6.dp))
                // Full Drishti text — never permanently truncated
                Text(
                    text = sadhakComment.text,
                    fontFamily = ManropeHindFontFamily,
                    fontSize = 13.5.sp,
                    lineHeight = 20.5.sp,
                    color = inkPrimary
                )
                if (showDeepLink) {
                    Spacer(modifier = Modifier.height(6.dp))
                    TextButton(
                        onClick = onDeepConsultClick,
                        contentPadding = PaddingValues(horizontal = 0.dp, vertical = 0.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("drishti_ask_deeper_button")
                    ) {
                        Text(
                            text = "Ask deeper in 1:1 Poocha",
                            fontFamily = ManropeHindFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentBarColor
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = accentBarColor,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DreamDisclaimerFooter(
    isHindi: Boolean,
    modifier: Modifier = Modifier
) {
    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("dream_feed_disclaimer"),
        shape = RoundedCornerShape(16.dp),
        color = if (isDark) colorScheme.surfaceContainerLow else CardSurface,
        border = BorderStroke(1.dp, if (isDark) colorScheme.outlineVariant else HairlineBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = if (isDark) colorScheme.secondaryContainer else StatusGreenPill,
                modifier = Modifier.size(32.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Spa,
                        contentDescription = null,
                        tint = if (isDark) colorScheme.onSecondaryContainer else StatusGreenText,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Text(
                text = if (isHindi) {
                    "यह आध्यात्मिक मार्गदर्शन है, मेडिकल या कानूनी सलाह नहीं।"
                } else {
                    "This is spiritual guidance, not medical or legal advice."
                },
                fontFamily = ManropeHindFontFamily,
                color = if (isDark) colorScheme.onSurfaceVariant else MutedInk,
                fontWeight = FontWeight.Medium,
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

fun formatDreamRelativeTime(timestamp: Long): String {
    if (timestamp <= 0L) return "Recently"
    val now = System.currentTimeMillis()
    val diff = now - timestamp

    return when {
        diff < 60_000L -> "Just now"
        diff < 3600_000L -> "${diff / 60_000L}m ago"
        diff < 86400_000L -> "${diff / 3600_000L}h ago"
        diff < 604800_000L -> "${diff / 86400_000L}d ago"
        else -> SimpleDateFormat("dd MMM, yyyy", Locale.ENGLISH).format(Date(timestamp))
    }
}
