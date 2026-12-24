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
import androidx.compose.material3.MaterialTheme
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
import com.example.R
import com.example.utils.UserSession
import com.example.utils.localizedString
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.BreakIterator
import java.util.Locale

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
    val colorScheme = MaterialTheme.colorScheme
    val isHindi = remember(context) { runCatching { UserSession(context).isHindi() }.getOrDefault(false) }
    val wordmark = context.localizedString(R.string.splash_wordmark, isHindi)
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

    val backgroundColor = colorScheme.background
    val emblemContainerColor = colorScheme.surfaceContainerLowest
    val borderColor = colorScheme.outlineVariant
    val inkColor = colorScheme.onBackground

    val logoScale = remember { Animatable(0.92f) }
    val logoAlpha = remember { Animatable(0f) }
    val revealProgress = remember { Animatable(0f) }
    val exitScale = remember { Animatable(1f) }
    val overlayAlpha = remember { Animatable(1f) }

    LaunchedEffect(startAnimation) {
        if (!startAnimation) return@LaunchedEffect

        val revealDurationMs = 240
        val totalTarget = clusters.size + 0.8f

        // Phase 1 & 2 (0-280ms) run in parallel.
        coroutineScope {
            launch {
                logoScale.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
                )
            }
            launch {
                logoAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
                )
            }
            launch {
                delay(40L)
                revealProgress.animateTo(
                    targetValue = totalTarget,
                    animationSpec = tween(durationMillis = revealDurationMs, easing = LinearEasing)
                )
            }
        }

        // Phase 3: Brief hold (40ms).
        delay(40L)

        // Phase 4: Gentle scale-up and fade-out (160ms). Total <= 480ms.
        coroutineScope {
            launch {
                exitScale.animateTo(
                    targetValue = 1.04f,
                    animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
                )
            }
            launch {
                overlayAlpha.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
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
                onClick = { latestOnFinished.value() }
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
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontWeight = FontWeight.SemiBold
                ),
                maxLines = 1,
                modifier = Modifier.clearAndSetSemantics {
                    contentDescription = wordmark
                }
            )
        }
    }
}
