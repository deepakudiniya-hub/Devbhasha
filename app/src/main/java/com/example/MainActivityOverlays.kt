package com.example

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.utils.localizedString

internal fun handleTrustedNotificationLinkIntent(context: Context, targetIntent: Intent?) {
    val link = targetIntent?.getStringExtra("EXTRA_NOTIFICATION_LINK")?.takeIf { it.isNotBlank() }
        ?: targetIntent?.getStringExtra("link")?.takeIf { it.isNotBlank() }
        ?: return
    targetIntent?.removeExtra("EXTRA_NOTIFICATION_LINK")
    targetIntent?.removeExtra("link")
    val parsedUri = runCatching { Uri.parse(link) }.getOrNull() ?: return
    val host = parsedUri.host?.lowercase().orEmpty()
    val isTrustedHost = host == "devbhasha.com" ||
        host.endsWith(".devbhasha.com") ||
        host == "devbhasha-d9e22.web.app" ||
        host == "devbhasha-d9e22.firebaseapp.com"
    if (parsedUri.scheme != "https" || !isTrustedHost) {
        Log.w("MainActivity", "Blocked untrusted notification link host: $host")
        return
    }
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, parsedUri))
    }.onFailure { e ->
        Log.e("MainActivity", "Failed to open notification link: ${parsedUri.scheme}://${parsedUri.host}", e)
    }
}

internal fun handleNotificationTabIntent(targetIntent: Intent?, onOpenTab: (String) -> Unit) {
    val tab = targetIntent?.getStringExtra(com.example.utils.MorningDreamReminderManager.EXTRA_OPEN_TAB)
        ?.takeIf { it.isNotBlank() }
        ?: return
    targetIntent.removeExtra(com.example.utils.MorningDreamReminderManager.EXTRA_OPEN_TAB)
    if (tab == com.example.utils.MorningDreamReminderManager.TAB_DREAMS) {
        onOpenTab(tab)
    }
}

internal fun openAppNotificationSettings(context: Context) {
    val primaryIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        }
    } else {
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
        }
    }
    runCatching { context.startActivity(primaryIntent) }.onFailure {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", context.packageName, null)
                }
            )
        }
    }
}

@Composable
internal fun BiometricLockScreen(
    context: Context,
    errorText: String?,
    isHindiUi: Boolean,
    onRetry: () -> Unit,
    onExit: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(32.dp)
            .testTag("biometric_lock_screen"),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.biometric_title),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            if (!errorText.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = errorText,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f),
                    textAlign = TextAlign.Center
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = onRetry,
                modifier = Modifier.testTag("biometric_retry_button")
            ) {
                Text(text = context.localizedString(R.string.biometric_retry_cta, isHindiUi))
            }
            Spacer(modifier = Modifier.height(8.dp))
            TextButton(
                onClick = onExit,
                modifier = Modifier.testTag("biometric_exit_button")
            ) {
                Text(text = context.localizedString(R.string.biometric_exit_cta, isHindiUi))
            }
        }
    }
}

@Composable
internal fun MaintenanceScreen(message: String = "") {
    val maintenanceTitle = stringResource(R.string.maintenance_title)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Filled.Settings,
                contentDescription = maintenanceTitle,
                modifier = Modifier.size(80.dp),
                tint = MaterialTheme.colorScheme.secondary
            )
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = maintenanceTitle,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = message.ifBlank { maintenanceTitle },
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
internal fun UpdateRequiredScreen(context: Context) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Filled.SystemUpdate,
                contentDescription = stringResource(R.string.update_required_icon_cd),
                modifier = Modifier.size(80.dp),
                tint = MaterialTheme.colorScheme.secondary
            )
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = stringResource(R.string.update_required_title),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.update_required_body),
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(32.dp))
            Button(
                onClick = {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${context.packageName}")))
                    }.onFailure {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=${context.packageName}")))
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(stringResource(R.string.update_required_cta), fontWeight = FontWeight.Bold)
            }
        }
    }
}
