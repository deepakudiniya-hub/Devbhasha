package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*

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
            // Header Bar: Glowing Saffron Emblem + Title + Dismiss Button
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
                                "chat" -> if (isHindi) "लाइव चैट हेतु साइन इन करें" else "Sign In for Live Chat"
                                "call" -> if (isHindi) "ऑडियो कॉल हेतु साइन इन करें" else "Sign In for Voice Call"
                                "session" -> if (isHindi) "परामर्श सत्र हेतु साइन इन करें" else "Sign In to Book a Session"
                                "wallet" -> if (isHindi) "वॉलेट व रिचार्ज हेतु साइन इन करें" else "Sign In for Wallet & Recharge"
                                "reviews" -> if (isHindi) "सत्यापित समीक्षाएं देखने हेतु साइन इन करें" else "Sign In to View Verified Reviews"
                                else -> if (isHindi) "परामर्श शुरू करने के लिए साइन इन करें" else "Sign In to Start Consultation"
                            },
                            fontFamily = ManropeHindFontFamily,
                            fontSize = 17.5.sp,
                            lineHeight = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (isHindi) "गेस्ट मोड • प्रमाणीकरण आवश्यक" else "Guest Mode • Authentication Required",
                            fontFamily = ManropeHindFontFamily,
                            fontSize = 11.5.sp,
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
                        contentDescription = if (isHindi) "बंद करें" else "Close",
                        tint = colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Informative Contextual Copy
            Text(
                text = if (isHindi)
                    "प्रमाणित वैदिक आचार्यों से व्यक्तिगत मार्गदर्शन, सुरक्षित वॉलेट एवं गोपनीय परामर्श इतिहास बनाए रखने के लिए अपने खाते से साइन इन करें।"
                else
                    "Sign in to connect 1-on-1 with verified Vedic scholars, maintain a secure consultation wallet, and keep your personal remedies private.",
                fontFamily = ManropeHindFontFamily,
                fontSize = 13.sp,
                lineHeight = 19.sp,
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
                    title = if (isHindi) "सत्यापित वैदिक विद्वान" else "Verified Vedic Scholars",
                    subtitle = if (isHindi) "आध्यात्मिक, अंकशास्त्र व मार्गदर्शन के अनुभवी आचार्य" else "Experienced Sadhaks in spiritual, guidance & remedies"
                )
                GuestBenefitRow(
                    icon = Icons.Default.Security,
                    title = if (isHindi) "100% सुरक्षित व गोपनीय संवाद" else "100% Private & Confidential",
                    subtitle = if (isHindi) "आपकी जन्म मार्गदर्शन व बातचीत पूर्णतः सुरक्षित रहती है" else "Your birth charts, calls and notes are end-to-end protected"
                )
                GuestBenefitRow(
                    icon = Icons.Default.Stars,
                    title = if (isHindi) "सुरक्षित वॉलेट व परामर्श इतिहास" else "Secure Wallet & Saved Remedies",
                    subtitle = if (isHindi) "रिचार्ज बैलेंस और परामर्श उपाय हमेशा उपलब्ध रहेंगे" else "Safeguard your wallet balance and review guidance anytime"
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
                    .height(50.dp)
                    .testTag("guest_sheet_signin_button")
            ) {
                Text(
                    text = if (isHindi) "साइन इन करें (Sign In / Login)" else "Sign In / Login",
                    fontFamily = ManropeHindFontFamily,
                    fontSize = 15.sp,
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
                    .height(42.dp)
                    .testTag("guest_sheet_dismiss_button")
            ) {
                Text(
                    text = if (isHindi) "अभी गेस्ट मोड में जारी रखें" else "Continue Browsing as Guest",
                    fontFamily = ManropeHindFontFamily,
                    fontSize = 13.5.sp,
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
                    fontFamily = ManropeHindFontFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = subtitle,
                    fontFamily = ManropeHindFontFamily,
                    fontSize = 11.5.sp,
                    color = colorScheme.onSurfaceVariant,
                    lineHeight = 15.sp
                )
            }
        }
    }
}
