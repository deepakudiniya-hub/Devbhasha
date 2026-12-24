package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.utils.localizedString

/**
 * Contextual Guest Mode Authentication Prompt Bottom Sheet.
 * Smoothly triggered whenever an unauthenticated / guest explorer taps on a restricted
 * feature (such as 1-on-1 chat, live audio call, 30-min consultation booking, or wallet recharge).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuestAuthPromptBottomSheet(
    featureContext: String = "consultation", // "chat", "call", "session", "wallet", "booking"
    isHindi: Boolean = true,
    onSignInClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colorScheme.surface,
        dragHandle = {
            Surface(
                modifier = Modifier
                    .padding(vertical = 10.dp)
                    .width(44.dp)
                    .height(4.dp),
                shape = RoundedCornerShape(2.dp),
                color = colorScheme.outlineVariant
            ) {}
        },
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 6.dp)
                .testTag("guest_auth_prompt_bottom_sheet")
        ) {
            // Header Bar: Emblem + Title + Dismiss Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colorScheme.primaryContainer,
                        border = BorderStroke(1.2.dp, colorScheme.primary.copy(alpha = 0.45f)),
                        modifier = Modifier.size(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = when (featureContext) {
                                    "call" -> Icons.Default.SelfImprovement
                                    "wallet", "reviews" -> Icons.Default.Stars
                                    else -> Icons.Default.Lock
                                },
                                contentDescription = null,
                                tint = colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column {
                        Text(
                            text = when (featureContext) {
                                "chat" -> context.localizedString(R.string.guest_auth_title_chat, isHindi)
                                "call" -> context.localizedString(R.string.guest_auth_title_call, isHindi)
                                "session" -> context.localizedString(R.string.guest_auth_title_session, isHindi)
                                "wallet" -> context.localizedString(R.string.guest_auth_title_wallet, isHindi)
                                "reviews" -> context.localizedString(R.string.guest_auth_title_reviews, isHindi)
                                else -> context.localizedString(R.string.guest_auth_title_default, isHindi)
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = context.localizedString(R.string.guest_auth_badge, isHindi),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colorScheme.primary
                        )
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("close_guest_auth_sheet_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = context.localizedString(R.string.guest_auth_close_cd, isHindi),
                        tint = colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Informative Contextual Copy
            Text(
                text = context.localizedString(R.string.guest_auth_body, isHindi),
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Value & Trust Pillars
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                GuestBenefitRow(
                    icon = Icons.Default.Verified,
                    title = context.localizedString(R.string.guest_auth_benefit_1_title, isHindi),
                    subtitle = context.localizedString(R.string.guest_auth_benefit_1_sub, isHindi)
                )
                GuestBenefitRow(
                    icon = Icons.Default.Security,
                    title = context.localizedString(R.string.guest_auth_benefit_2_title, isHindi),
                    subtitle = context.localizedString(R.string.guest_auth_benefit_2_sub, isHindi)
                )
                GuestBenefitRow(
                    icon = Icons.Default.Stars,
                    title = context.localizedString(R.string.guest_auth_benefit_3_title, isHindi),
                    subtitle = context.localizedString(R.string.guest_auth_benefit_3_sub, isHindi)
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Primary Action: Sign In / Login Button
            Button(
                onClick = onSignInClick,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colorScheme.primary,
                    contentColor = colorScheme.onPrimary
                ),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("guest_sheet_signin_button")
            ) {
                Text(
                    text = context.localizedString(R.string.guest_auth_cta_signin, isHindi),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onPrimary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = colorScheme.onPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Secondary Action: Continue as Guest / Dismiss
            TextButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("guest_sheet_dismiss_button")
            ) {
                Text(
                    text = context.localizedString(R.string.guest_auth_cta_dismiss, isHindi),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun GuestBenefitRow(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = colorScheme.secondaryContainer,
                modifier = Modifier.size(32.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
