package com.example.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.sadhaks.ui.sadhaks.Sadhak
import com.example.sadhaks.ui.sadhaks.SadhaksContentState
import com.example.sadhaks.ui.sadhaks.SadhaksRoute
import com.example.sadhaks.ui.theme.SadhaksTheme
import com.example.ui.models.SadhakItem
import com.example.ui.theme.LocalDarkTheme

/**
 * Bridges the host app's [SadhakItem] list into the new Material 3 [SadhaksRoute]
 * (`com.example.sadhaks.ui.sadhaks.SadhaksScreen`).
 */
@Composable
fun SadhakScreen(
    sadhakList: List<SadhakItem>,
    onChatClick: (SadhakItem) -> Unit,
    onCallClick: (SadhakItem) -> Unit,
    onSessionClick: (SadhakItem) -> Unit,
    onSadhakClick: (SadhakItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val themePrefs = remember { com.example.utils.ThemePreferencesManager.getInstance(context) }
    val isDarkTheme by themePrefs.darkModeFlow.collectAsStateWithLifecycle(initialValue = LocalDarkTheme.current)

    LaunchedEffect(Unit) {
        com.example.utils.AnalyticsHelper.logSadhakView(source = "sadhak_tab")
    }

    val itemById = remember(sadhakList) {
        sadhakList.associateBy { it.id }
    }

    val mappedSadhaks = remember(sadhakList) {
        sadhakList.map { item ->
            val rawSpecialties = item.titleEn.ifBlank { item.titleHi }
                .split(",", "·", "•", "|", "/")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
            val specialties = if (rawSpecialties.isNotEmpty()) {
                rawSpecialties
            } else {
                listOf("Vedic Guidance")
            }
            val parsedYears = Regex("\\d+")
                .find(item.experienceEn.ifBlank { item.experienceHi })
                ?.value
                ?.toIntOrNull()
                ?: 5

            Sadhak(
                id = item.id,
                name = item.nameEn.ifBlank { item.nameHi }.ifBlank { "Vedic Sadhak" },
                isVerified = item.isVerified,
                isOnline = item.isOnline,
                rating = item.rating.toFloatOrNull()?.takeIf { it > 0f },
                specialties = specialties,
                experienceYears = parsedYears,
                chatPricePerMin = item.chatPricePerMin.takeIf { it > 0 } ?: 15,
                callPricePerMin = item.callPricePerMin.takeIf { it > 0 } ?: 25,
                sessionPrice = item.sessionPrice30Min.takeIf { it > 0 } ?: 500,
            )
        }
    }

    val contentState = remember(mappedSadhaks) {
        if (mappedSadhaks.isEmpty()) {
            SadhaksContentState.Empty
        } else {
            SadhaksContentState.Content(mappedSadhaks)
        }
    }

    SadhaksTheme(darkTheme = isDarkTheme) {
        SadhaksRoute(
            content = contentState,
            onChat = { id ->
                itemById[id]?.let(onChatClick)
            },
            onCall = { id ->
                itemById[id]?.let(onCallClick)
            },
            onBookSession = { id ->
                itemById[id]?.let(onSessionClick)
            },
            onRetry = {},
            modifier = modifier,
            showBottomBar = false,
            onOfferOpened = {
                sadhakList.firstOrNull { it.isOnline }?.let(onSadhakClick)
            },
        )
    }
}
