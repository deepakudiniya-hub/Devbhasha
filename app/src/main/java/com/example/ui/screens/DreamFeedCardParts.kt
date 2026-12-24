package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.models.SadhakCommentSnippet
import com.example.ui.theme.LocalDarkTheme
import com.example.ui.theme.online
import com.example.utils.localizedString
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun VerifiedSadhakDrishtiInset(
    sadhakComment: SadhakCommentSnippet,
    showDeepLink: Boolean = false,
    isHindi: Boolean = false,
    onDeepConsultClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val insetBg = if (isDark) colorScheme.surfaceVariant.copy(alpha = 0.72f) else colorScheme.primaryContainer.copy(alpha = 0.55f)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = insetBg,
        border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = if (isDark) 0.22f else 0.16f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("sadhak_highlight_box")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            Box(
                modifier = Modifier
                    .width(3.5.dp)
                    .fillMaxHeight()
                    .background(colorScheme.primary)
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
                        tint = colorScheme.online,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = context.localizedString(R.string.dream_drishti_label, isHindi),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = sadhakComment.authorName.ifBlank { context.localizedString(R.string.dream_verified_sadhak, isHindi) },
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = sadhakComment.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurface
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
                            text = context.localizedString(R.string.dream_ask_deeper_cta, isHindi),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = colorScheme.primary,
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
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("dream_feed_disclaimer"),
        shape = RoundedCornerShape(18.dp),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outlineVariant)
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
                color = colorScheme.secondaryContainer,
                modifier = Modifier.size(32.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Spa,
                        contentDescription = null,
                        tint = colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Text(
                text = context.localizedString(R.string.dream_disclaimer, isHindi),
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

fun formatDreamRelativeTime(timestamp: Long, isHindi: Boolean = false): String {
    if (timestamp <= 0L) return if (isHindi) "हाल ही में" else "Recently"
    val now = System.currentTimeMillis()
    val diff = now - timestamp

    return when {
        diff < 60_000L -> if (isHindi) "अभी" else "Just now"
        diff < 3600_000L -> {
            val mins = diff / 60_000L
            if (isHindi) "$mins मि पहले" else "${mins}m ago"
        }
        diff < 86400_000L -> {
            val hrs = diff / 3600_000L
            if (isHindi) "$hrs घं पहले" else "${hrs}h ago"
        }
        diff < 604800_000L -> {
            val days = diff / 86400_000L
            if (isHindi) "$days दि पहले" else "${days}d ago"
        }
        else -> SimpleDateFormat("dd MMM, yyyy", Locale.ENGLISH).format(Date(timestamp))
    }
}
