package com.example.ui.components

import android.util.Base64
import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.ui.models.SadhakItem
import com.example.ui.theme.online
import com.example.utils.localizedString
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.tasks.await
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

private object SadhakPhotoUrlCache {
    val resolvedStorageUrls = ConcurrentHashMap<String, String>()
}

/**
 * Renders the Sadhak's real uploaded profile picture (supporting HTTPS URLs,
 * Firebase Storage gs:// URIs or storage paths like `providers/{uid}/public/...`,
 * and Base64 data URIs), framed with a dual-ring border, inner gallery mat,
 * shimmer loading state, and live online indicator badge.
 */
@Composable
fun SadhakAvatar(
    sadhak: SadhakItem,
    isHindi: Boolean,
    size: Dp,
    modifier: Modifier = Modifier,
    borderColor: Color? = MaterialTheme.colorScheme.secondaryContainer,
    borderWidth: Dp = 2.dp,
    backgroundColor: Color = MaterialTheme.colorScheme.primaryContainer,
    backgroundBrush: Brush? = null,
    initialTextColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    initialFontSize: TextUnit = MaterialTheme.typography.titleMedium.fontSize,
    showOnlineBadge: Boolean = false,
    showOfflineBadge: Boolean = false,
    onlineBadgeSize: Dp = 14.dp,
    onlineBadgeColor: Color = MaterialTheme.colorScheme.online,
    offlineBadgeColor: Color = MaterialTheme.colorScheme.outline,
    onlineBadgeBorderWidth: Dp = 2.dp
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val rawPhoto = sadhak.photoUrl.trim()

    val isInsecureHttp = rawPhoto.startsWith("http://", ignoreCase = true)

    var resolvedImageModel by remember(rawPhoto) {
        mutableStateOf<Any?>(
            when {
                rawPhoto.isBlank() || isInsecureHttp -> null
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
            !isInsecureHttp &&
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

    val initialText = remember(sadhak.initialEn, sadhak.initialHi, sadhak.nameEn, sadhak.nameHi, isHindi) {
        if (isHindi) {
            sadhak.initialHi.trim().ifBlank {
                sadhak.nameHi.trim().firstOrNull()?.toString() ?: "सा"
            }
        } else {
            val rawInit = sadhak.initialEn.trim().take(2)
            if (rawInit.isNotBlank()) {
                rawInit.uppercase(Locale.ROOT)
            } else {
                val words = sadhak.nameEn.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
                when {
                    words.size >= 2 -> "${words[0].first().uppercaseChar()}${words[1].first().uppercaseChar()}"
                    words.size == 1 -> words[0].first().uppercaseChar().toString()
                    else -> sadhak.nameHi.trim().firstOrNull()?.toString() ?: "S"
                }
            }
        }
    }

    val contentDesc = sadhak.nameEn.ifBlank { sadhak.nameHi }.ifBlank { "Sadhak" }

    @Composable
    fun InitialFallback() {
        val fallbackBrush = backgroundBrush ?: Brush.linearGradient(
            colors = listOf(
                backgroundColor,
                cs.secondaryContainer.copy(alpha = 0.72f)
            )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(fallbackBrush),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = CircleShape,
                color = Color.Transparent,
                border = BorderStroke(0.75.dp, initialTextColor.copy(alpha = 0.14f)),
                modifier = Modifier.fillMaxSize()
            ) {}
            Text(
                text = initialText,
                fontSize = initialFontSize,
                fontWeight = FontWeight.Bold,
                color = initialTextColor,
                maxLines = 1
            )
        }
    }

    @Composable
    fun ShimmerLoadingPlaceholder() {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(cs.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initialText,
                fontSize = initialFontSize,
                fontWeight = FontWeight.Bold,
                color = initialTextColor.copy(alpha = 0.55f)
            )
        }
    }

    val primaryColor = cs.primary
    val softRingColor = cs.primaryContainer
    val ringBrush = remember(borderColor, sadhak.isOnline, primaryColor, softRingColor) {
        when {
            borderColor == null -> null
            sadhak.isOnline -> Brush.linearGradient(
                colors = listOf(
                    softRingColor,
                    borderColor,
                    primaryColor.copy(alpha = 0.85f)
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
            color = cs.surface,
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

        if (showOnlineBadge && (sadhak.isOnline || showOfflineBadge)) {
            val statusCd = context.localizedString(
                if (sadhak.isOnline) R.string.sadhak_status_online_cd else R.string.sadhak_status_offline_cd,
                isHindi
            )
            Box(
                modifier = Modifier
                    .size(onlineBadgeSize)
                    .align(Alignment.BottomEnd)
                    .shadow(if (sadhak.isOnline) 1.5.dp else 0.5.dp, CircleShape)
                    .clip(CircleShape)
                    .background(cs.surface)
                    .padding(onlineBadgeBorderWidth)
                    .clip(CircleShape)
                    .background(if (sadhak.isOnline) onlineBadgeColor else offlineBadgeColor)
                    .semantics { contentDescription = statusCd }
            )
        }
    }
}
