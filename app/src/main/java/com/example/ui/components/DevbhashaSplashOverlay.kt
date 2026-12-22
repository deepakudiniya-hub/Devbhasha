package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.LocalDarkTheme
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.TiroDevanagariHindi
import com.example.utils.UserSession
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.BreakIterator
import java.util.Locale

private val SplashBgLight = Color(0xFFFAF7F2)
private val SplashBgDark = Color(0xFF141210)
private val SplashEmblemBgLight = Color(0xFFFFFDF9)
private val SplashEmblemBgDark = Color(0xFF1F1B17)
private val SplashBorderLight = Color(0xFFE5DACB)
private val SplashBorderDark = Color(0xFF332C24)
private val SplashInkLight = Color(0xFF1C1917)
private val SplashInkDark = Color(0xFFF5EFE6)

/**
 * Minimal, GPU-composited launch splash overlay rendered over the active startup
 * destination so Home/Login/Consent load in parallel with zero blank flash.
 *
 * Uses [BreakIterator.getCharacterInstance] to split the wordmark by grapheme
 * clusters so Devanagari matras remain intact during the left-to-right reveal.
 */
@Composable
fun DevbhashaSplashOverlay(
    startAnimation: Boolean = true,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDark = LocalDarkTheme.current
    val isHindi = remember(context) { runCatching { UserSession(context).isHindi() }.getOrDefault(false) }
    val wordmark = if (isHindi) "\u0926\u0947\u0935\u092D\u093E\u0937\u093E" else "Devbhasha"
    val latestOnFinished = rememberUpdatedState(onFinished)

    val clusters = remember(wordmark, isHindi) {
        runCatching {
            val locale = if (isHindi) Locale.forLanguageTag("hi-IN") else Locale.ENGLISH
            val iterator = BreakIterator.getCharacterInstance(locale)
            iterator.setText(wordmark)
            buildList {
                var start = iterator.first()
                var end = iterator.next()
                while (end != BreakIterator.DONE) {
                    add(wordmark.substring(start, end))
                    start = end
                    end = iterator.next()
                }
            }
        }.getOrElse {
            wordmark.map { it.toString() }
        }.ifEmpty {
            listOf(wordmark)
        }
    }

    val backgroundColor = if (isDark) SplashBgDark else SplashBgLight
    val emblemContainerColor = if (isDark) SplashEmblemBgDark else SplashEmblemBgLight
    val borderColor = if (isDark) SplashBorderDark else SplashBorderLight
    val inkColor = if (isDark) SplashInkDark else SplashInkLight

    val logoScale = remember { Animatable(0.88f) }
    val logoAlpha = remember { Animatable(0f) }
    val revealProgress = remember { Animatable(0f) }
    val exitScale = remember { Animatable(1f) }
    val overlayAlpha = remember { Animatable(1f) }

    LaunchedEffect(startAnimation) {
        if (!startAnimation) return@LaunchedEffect

        val revealDurationMs = (clusters.size * 65).coerceIn(320, 640)
        val totalTarget = clusters.size + 0.8f

        // Phase 1 (0-320ms) and Phase 2 (180-820ms) run in parallel.
        coroutineScope {
            launch {
                logoScale.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
                )
            }
            launch {
                logoAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
                )
            }
            launch {
                delay(180L)
                revealProgress.animateTo(
                    targetValue = totalTarget,
                    animationSpec = tween(durationMillis = revealDurationMs, easing = LinearEasing)
                )
            }
        }

        // Phase 3: Calm hold (~230ms) with emblem and full wordmark visible.
        delay(230L)

        // Phase 4: Gentle scale-up and overlay fade-out (300ms).
        coroutineScope {
            launch {
                exitScale.animateTo(
                    targetValue = 1.08f,
                    animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
                )
            }
            launch {
                overlayAlpha.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
                )
            }
        }

        latestOnFinished.value()
    }

    val progress = revealProgress.value
    val annotatedWordmark = buildAnnotatedString {
        clusters.forEachIndexed { index, cluster ->
            val charAlpha = ((progress - index) / 0.8f).coerceIn(0f, 1f)
            withStyle(SpanStyle(color = inkColor.copy(alpha = charAlpha))) {
                append(cluster)
            }
        }
    }

    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = overlayAlpha.value }
            .background(backgroundColor)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {}
            )
            .testTag("devbhasha_splash_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.graphicsLayer {
                scaleX = exitScale.value
                scaleY = exitScale.value
            }
        ) {
            Surface(
                shape = CircleShape,
                color = emblemContainerColor,
                border = BorderStroke(1.dp, borderColor),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .size(116.dp)
                    .graphicsLayer {
                        scaleX = logoScale.value
                        scaleY = logoScale.value
                        alpha = logoAlpha.value
                    }
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_devbhasha_new_logo),
                    contentDescription = wordmark,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = annotatedWordmark,
                fontFamily = if (isHindi) TiroDevanagariHindi else LoraFontFamily,
                fontSize = 26.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = if (isHindi) 0.sp else 0.5.sp,
                maxLines = 1,
                modifier = Modifier.clearAndSetSemantics {
                    contentDescription = wordmark
                }
            )
        }
    }
}
