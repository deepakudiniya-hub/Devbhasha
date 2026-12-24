package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.LocalDarkTheme
import com.example.utils.localizedString
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Daily Guidance Hero Card with subtle concentric line-art accent, date label,
 * expandable reflection quote, and Share Dream / Today's Upay actions.
 */
@Composable
fun DailyGuidanceHeroCard(
    isHindi: Boolean,
    onShareDreamClick: () -> Unit,
    onTodaysUpayClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    var isExpanded by rememberSaveable { mutableStateOf(false) }

    val dateLabel = remember(isHindi) {
        val locale = if (isHindi) Locale.forLanguageTag("hi-IN") else Locale.ENGLISH
        SimpleDateFormat("EEE, dd MMM", locale).format(Calendar.getInstance().time)
    }

    val quoteRes = remember {
        when (Calendar.getInstance().get(Calendar.DAY_OF_WEEK)) {
            Calendar.SUNDAY -> R.string.home_redesign_quote_sun
            Calendar.MONDAY -> R.string.home_redesign_quote_mon
            Calendar.TUESDAY -> R.string.home_redesign_quote_tue
            Calendar.WEDNESDAY -> R.string.home_redesign_quote_wed
            Calendar.THURSDAY -> R.string.home_redesign_quote_thu
            Calendar.FRIDAY -> R.string.home_redesign_quote_fri
            else -> R.string.home_redesign_quote_sat
        }
    }
    val dailyQuote = context.localizedString(quoteRes, isHindi)

    val startBg = if (isDark) colorScheme.surfaceContainerLow else colorScheme.surfaceContainerLowest
    val endBg = colorScheme.surfaceContainerHigh
    val borderColor = colorScheme.outlineVariant
    val primaryColor = colorScheme.primary
    val accentColor = colorScheme.onPrimaryContainer
    val inkPrimary = colorScheme.onSurface
    val inkMuted = colorScheme.onSurfaceVariant

    Surface(
        shape = MaterialTheme.shapes.large,
        color = startBg,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = if (isDark) 0.dp else 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .testTag("home_daily_guidance_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(colors = listOf(startBg, endBg)))
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val center = Offset(size.width * 0.92f, size.height * 0.16f)
                val lineColor = primaryColor.copy(alpha = if (isDark) 0.14f else 0.11f)
                drawCircle(
                    color = lineColor,
                    radius = size.width * 0.28f,
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )
                drawCircle(
                    color = lineColor.copy(alpha = lineColor.alpha * 0.7f),
                    radius = size.width * 0.18f,
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )
                drawCircle(
                    color = lineColor.copy(alpha = lineColor.alpha * 0.5f),
                    radius = size.width * 0.08f,
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )
            }

            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.22f))
                    ) {
                        Text(
                            text = context.localizedString(R.string.home_redesign_daily_guidance_badge, isHindi),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = accentColor
                            ),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.labelMedium.copy(color = inkMuted)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = dailyQuote,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontStyle = FontStyle.Normal,
                        color = inkPrimary
                    ),
                    maxLines = if (isExpanded) Int.MAX_VALUE else 3,
                    overflow = TextOverflow.Ellipsis
                )

                TextButton(
                    onClick = { isExpanded = !isExpanded },
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .testTag("home_quote_expand_button")
                ) {
                    Text(
                        text = context.localizedString(
                            if (isExpanded) R.string.home_redesign_quote_less else R.string.home_redesign_quote_read_full,
                            isHindi
                        ),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = primaryColor
                        )
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onShareDreamClick,
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = primaryColor,
                            contentColor = colorScheme.onPrimary
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("home_cta_share_dream")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Bedtime,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = context.localizedString(R.string.home_redesign_cta_share_dream, isHindi),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    OutlinedButton(
                        onClick = onTodaysUpayClick,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.45f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = colorScheme.surface.copy(alpha = if (isDark) 0.6f else 0.85f),
                            contentColor = accentColor
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("home_cta_todays_upay")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Spa,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = context.localizedString(R.string.home_redesign_cta_todays_upay, isHindi),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
