package com.example.ui.components

import android.util.Base64
import android.util.Log
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.ui.models.SadhakItem
import com.example.ui.theme.AppFontFamily
import com.example.ui.theme.SaffronDark
import com.example.ui.theme.SaffronPrimary
import com.example.ui.theme.SaffronSurface
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.tasks.await
import java.util.concurrent.ConcurrentHashMap

private object SadhakPhotoUrlCache {
    val resolvedStorageUrls = ConcurrentHashMap<String, String>()
}

/**
 * Renders the Sadhak's real uploaded profile picture (supporting HTTPS/HTTP URLs,
 * Firebase Storage gs:// URIs or storage paths like `providers/{uid}/public/...`,
 * and Base64 data URIs), framed with a dual-ring Vedic border, inner gallery mat,
 * shimmer loading state, and live online indicator badge.
 */
@Composable
fun SadhakAvatar(
    sadhak: SadhakItem,
    isHindi: Boolean,
    size: Dp,
    modifier: Modifier = Modifier,
    borderColor: Color? = Color(0xFFD0BF75),
    borderWidth: Dp = 2.dp,
    backgroundColor: Color = SaffronSurface,
    backgroundBrush: Brush? = null,
    initialTextColor: Color = SaffronDark,
    initialFontSize: TextUnit = 18.sp,
    showOnlineBadge: Boolean = false,
    onlineBadgeSize: Dp = 14.dp,
    onlineBadgeColor: Color = Color(0xFF16A34A),
    onlineBadgeBorderWidth: Dp = 2.dp
) {
    val context = LocalContext.current
    val rawPhoto = sadhak.photoUrl.trim()

    var resolvedImageModel by remember(rawPhoto) {
        mutableStateOf<Any?>(
            when {
                rawPhoto.isBlank() -> null
                rawPhoto.startsWith("http://", ignoreCase = true) ||
                    rawPhoto.startsWith("https://", ignoreCase = true) -> rawPhoto
                rawPhoto.startsWith("data:image", ignoreCase = true) -> {
                    runCatching {
                        val base64Part = rawPhoto.substringAfter("base64,", "")
                        if (base64Part.isNotBlank()) Base64.decode(base64Part, Base64.DEFAULT) else null
                    }.getOrNull()
                }
                else -> SadhakPhotoUrlCache.resolvedStorageUrls[rawPhoto]
            }
        )
    }

    LaunchedEffect(rawPhoto) {
        if (rawPhoto.isNotBlank() &&
            !rawPhoto.startsWith("http://", ignoreCase = true) &&
            !rawPhoto.startsWith("https://", ignoreCase = true) &&
            !rawPhoto.startsWith("data:image", ignoreCase = true) &&
            !rawPhoto.startsWith("avatar_", ignoreCase = true)
        ) {
            val cached = SadhakPhotoUrlCache.resolvedStorageUrls[rawPhoto]
            if (cached != null) {
                resolvedImageModel = cached
            } else {
                val downloadUrl = runCatching {
                    val storage = FirebaseStorage.getInstance()
                    val ref = if (rawPhoto.startsWith("gs://", ignoreCase = true)) {
                        storage.getReferenceFromUrl(rawPhoto)
                    } else {
                        storage.reference.child(rawPhoto.trimStart('/'))
                    }
                    ref.downloadUrl.await().toString()
                }.onFailure { err ->
                    Log.w("SadhakAvatar", "Failed to resolve storage photo '$rawPhoto': ${err.message}")
                }.getOrNull()

                if (!downloadUrl.isNullOrBlank()) {
                    SadhakPhotoUrlCache.resolvedStorageUrls[rawPhoto] = downloadUrl
                    resolvedImageModel = downloadUrl
                }
            }
        }
    }

    val initialText = if (isHindi) {
        sadhak.initialHi.ifBlank { sadhak.nameHi.firstOrNull()?.toString() ?: "सा" }
    } else {
        sadhak.initialEn.take(2).ifBlank { sadhak.nameEn.firstOrNull()?.uppercase() ?: "S" }
    }

    val contentDesc = sadhak.nameEn.ifBlank { sadhak.nameHi }.ifBlank { "Sadhak" }

    @Composable
    fun InitialFallback() {
        val fallbackBrush = backgroundBrush ?: Brush.linearGradient(
            colors = listOf(
                backgroundColor,
                backgroundColor.copy(alpha = 0.85f)
            )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(fallbackBrush),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initialText,
                fontFamily = AppFontFamily,
                fontSize = initialFontSize,
                fontWeight = FontWeight.Bold,
                color = initialTextColor
            )
        }
    }

    @Composable
    fun ShimmerLoadingPlaceholder() {
        val transition = rememberInfiniteTransition(label = "avatar_shimmer")
        val alpha by transition.animateFloat(
            initialValue = 0.45f,
            targetValue = 0.9f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 750, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "avatar_shimmer_alpha"
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(backgroundColor.copy(alpha = alpha)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initialText,
                fontFamily = AppFontFamily,
                fontSize = initialFontSize,
                fontWeight = FontWeight.Bold,
                color = initialTextColor.copy(alpha = 0.45f)
            )
        }
    }

    val ringBrush = remember(borderColor, sadhak.isOnline) {
        when {
            borderColor == null -> null
            sadhak.isOnline -> Brush.linearGradient(
                colors = listOf(
                    Color(0xFFF59E0B),
                    borderColor,
                    SaffronPrimary.copy(alpha = 0.85f)
                )
            )
            else -> Brush.linearGradient(
                colors = listOf(
                    borderColor,
                    borderColor.copy(alpha = 0.65f)
                )
            )
        }
    }

    val innerInset = if (size >= 52.dp && borderWidth > 0.dp) 2.dp else 0.dp

    Box(modifier = modifier.size(size)) {
        Surface(
            shape = CircleShape,
            color = Color.White,
            border = if (ringBrush != null && borderWidth > 0.dp) {
                BorderStroke(borderWidth, ringBrush)
            } else if (borderColor != null && borderWidth > 0.dp) {
                BorderStroke(borderWidth, borderColor)
            } else {
                null
            },
            shadowElevation = if (size >= 56.dp) 2.dp else 0.dp,
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerInset)
                    .clip(CircleShape)
            ) {
                val model = resolvedImageModel
                if (model != null) {
                    SubcomposeAsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(model)
                            .crossfade(250)
                            .build(),
                        contentDescription = contentDesc,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape),
                        loading = { ShimmerLoadingPlaceholder() },
                        error = { InitialFallback() }
                    )
                } else {
                    InitialFallback()
                }
            }
        }

        if (showOnlineBadge && sadhak.isOnline) {
            Box(
                modifier = Modifier
                    .size(onlineBadgeSize)
                    .align(Alignment.BottomEnd)
                    .shadow(1.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Color.White)
                    .padding(onlineBadgeBorderWidth)
                    .clip(CircleShape)
                    .background(onlineBadgeColor)
            )
        }
    }
}
