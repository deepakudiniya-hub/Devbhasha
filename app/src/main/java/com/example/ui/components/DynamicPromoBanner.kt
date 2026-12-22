package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import com.example.ui.theme.SaffronPrimary

data class PromoBannerData(
    val title: String,
    val description: String,
    val buttonText: String,
    val imageUrl: String? = null,
    val gradientColors: List<Color> = emptyList()
)

@Composable
fun DynamicPromoBanner(
    dataList: List<PromoBannerData>,
    onButtonClick: (PromoBannerData) -> Unit,
    modifier: Modifier = Modifier
) {
    if (dataList.isEmpty()) return

    val colorScheme = MaterialTheme.colorScheme
    val pagerState = rememberPagerState(pageCount = { dataList.size })

    // Auto-rotation logic
    LaunchedEffect(dataList.size) {
        if (dataList.size <= 1) return@LaunchedEffect
        while (true) {
            delay(5000)
            if (pagerState.pageCount > 1) {
                pagerState.animateScrollToPage((pagerState.currentPage + 1) % pagerState.pageCount)
            }
        }
    }

    HorizontalPager(
        state = pagerState,
        modifier = modifier.fillMaxWidth()
    ) { page ->
        val data = dataList.getOrNull(page) ?: return@HorizontalPager
        val resolvedGradient = data.gradientColors.takeIf { it.size >= 2 }
            ?: listOf(colorScheme.primary, colorScheme.secondary)

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .clip(RoundedCornerShape(24.dp))
                .clickable { onButtonClick(data) },
            shape = RoundedCornerShape(24.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
        ) {
            Box(
                modifier = Modifier
                    .background(Brush.linearGradient(resolvedGradient))
                    .padding(24.dp)
            ) {
                // Background Image with Caching
                if (data.imageUrl != null) {
                    AsyncImage(
                        model = data.imageUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize().alpha(0.2f)
                    )
                }

                // Subtle Watermark
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = colorScheme.onPrimary.copy(alpha = 0.15f),
                    modifier = Modifier
                        .size(100.dp)
                        .align(Alignment.BottomEnd)
                        .offset(x = 20.dp, y = 20.dp)
                )

                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = data.title,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = data.description,
                        fontSize = 14.sp,
                        color = colorScheme.onPrimary.copy(alpha = 0.9f),
                        modifier = Modifier.fillMaxWidth(0.7f)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { onButtonClick(data) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colorScheme.surface,
                            contentColor = resolvedGradient.first()
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = data.buttonText,
                            color = resolvedGradient.first(),
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
