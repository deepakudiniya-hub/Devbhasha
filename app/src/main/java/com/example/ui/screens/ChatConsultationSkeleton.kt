package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.DevShimmerBox
import com.example.ui.theme.LocalDarkTheme
import com.example.utils.localizedString

@Composable
internal fun ChatMessageSkeletonList(
    isHindi: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val isDark = LocalDarkTheme.current
    val cardColor = if (isDark) colorScheme.surfaceContainerLow else colorScheme.surfaceContainerLowest
    val loadingLabel = context.localizedString(R.string.chat_connecting_shimmer_cd, isHindi)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = loadingLabel }
            .testTag("chat_shimmer_loading"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Incoming Sadhak bubble skeleton
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Start
        ) {
            Surface(
                shape = RoundedCornerShape(
                    topStart = 16.dp,
                    topEnd = 16.dp,
                    bottomStart = 4.dp,
                    bottomEnd = 16.dp
                ),
                color = cardColor,
                border = BorderStroke(1.dp, colorScheme.outline),
                modifier = Modifier.widthIn(max = 260.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    DevShimmerBox(
                        modifier = Modifier
                            .fillMaxWidth(0.38f)
                            .height(10.dp),
                        cornerRadius = 5.dp
                    )
                    DevShimmerBox(
                        modifier = Modifier
                            .fillMaxWidth(0.9f)
                            .height(12.dp),
                        cornerRadius = 6.dp
                    )
                    DevShimmerBox(
                        modifier = Modifier
                            .fillMaxWidth(0.65f)
                            .height(12.dp),
                        cornerRadius = 6.dp
                    )
                }
            }
        }

        // Outgoing Seeker bubble skeleton
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Surface(
                shape = RoundedCornerShape(
                    topStart = 16.dp,
                    topEnd = 16.dp,
                    bottomStart = 16.dp,
                    bottomEnd = 4.dp
                ),
                color = colorScheme.primaryContainer.copy(alpha = if (isDark) 0.45f else 0.7f),
                border = BorderStroke(1.dp, colorScheme.outline),
                modifier = Modifier.widthIn(max = 230.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    DevShimmerBox(
                        modifier = Modifier
                            .fillMaxWidth(0.85f)
                            .height(12.dp),
                        cornerRadius = 6.dp
                    )
                    DevShimmerBox(
                        modifier = Modifier
                            .fillMaxWidth(0.5f)
                            .height(10.dp),
                        cornerRadius = 5.dp
                    )
                }
            }
        }

        // Second incoming Sadhak bubble skeleton
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Start
        ) {
            Surface(
                shape = RoundedCornerShape(
                    topStart = 16.dp,
                    topEnd = 16.dp,
                    bottomStart = 4.dp,
                    bottomEnd = 16.dp
                ),
                color = cardColor,
                border = BorderStroke(1.dp, colorScheme.outline),
                modifier = Modifier.widthIn(max = 240.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    DevShimmerBox(
                        modifier = Modifier
                            .fillMaxWidth(0.45f)
                            .height(10.dp),
                        cornerRadius = 5.dp
                    )
                    DevShimmerBox(
                        modifier = Modifier
                            .fillMaxWidth(0.78f)
                            .height(12.dp),
                        cornerRadius = 6.dp
                    )
                }
            }
        }
    }
}
