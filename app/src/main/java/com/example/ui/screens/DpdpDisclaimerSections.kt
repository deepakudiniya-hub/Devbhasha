package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.utils.DisclaimerContent
import com.example.utils.localizedString

@Composable
internal fun DpdpPrivacyRightsSection(
    isHindi: Boolean,
    accentColor: Color,
    cardBg: Color,
    cardBorder: Color,
    titleInk: Color,
    mutedInk: Color,
    isDark: Boolean
) {
    val context = LocalContext.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dpdp_privacy_section_card"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(1.dp, cardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 0.dp else 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = accentColor.copy(alpha = 0.12f),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = context.localizedString(R.string.dpdp_rights_title, isHindi),
                        style = MaterialTheme.typography.titleMedium,
                        color = accentColor
                    )
                    Text(
                        text = context.localizedString(R.string.dpdp_rights_subtitle, isHindi),
                        style = MaterialTheme.typography.bodySmall,
                        color = mutedInk
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = cardBorder)
            Spacer(modifier = Modifier.height(12.dp))

            val rights = listOf(
                context.localizedString(R.string.dpdp_right_1, isHindi),
                context.localizedString(R.string.dpdp_right_2, isHindi),
                context.localizedString(R.string.dpdp_right_3, isHindi),
                context.localizedString(R.string.dpdp_right_4, isHindi),
                context.localizedString(R.string.dpdp_right_5, isHindi)
            )

            rights.forEachIndexed { index, right ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Surface(
                        shape = CircleShape,
                        color = accentColor.copy(alpha = 0.14f),
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(22.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "${index + 1}",
                                style = MaterialTheme.typography.labelMedium,
                                color = accentColor
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = right,
                        style = MaterialTheme.typography.bodySmall,
                        color = titleInk
                    )
                }
            }
        }
    }
}

@Composable
internal fun SpiritualDisclaimerSection(
    isHindi: Boolean,
    accentColor: Color,
    cardBg: Color,
    cardBorder: Color,
    titleInk: Color,
    mutedInk: Color,
    isDark: Boolean
) {
    val context = LocalContext.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dpdp_disclaimer_section_card"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(1.dp, cardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 0.dp else 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = accentColor.copy(alpha = 0.12f),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Gavel,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = context.localizedString(R.string.dpdp_disclaimer_title, isHindi),
                        style = MaterialTheme.typography.titleMedium,
                        color = accentColor
                    )
                    Text(
                        text = context.localizedString(R.string.dpdp_disclaimer_subtitle, isHindi),
                        style = MaterialTheme.typography.bodySmall,
                        color = mutedInk
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = cardBorder)
            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = if (isHindi) DisclaimerContent.HINDI_INTRO else DisclaimerContent.ENGLISH_INTRO,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.SemiBold
                ),
                color = titleInk
            )

            Spacer(modifier = Modifier.height(10.dp))

            val points = if (isHindi) DisclaimerContent.HINDI_POINTS else DisclaimerContent.ENGLISH_POINTS
            points.forEach { point ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = "• ",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = accentColor
                    )
                    Text(
                        text = point,
                        style = MaterialTheme.typography.bodySmall,
                        color = mutedInk
                    )
                }
            }
        }
    }
}

@Composable
internal fun GrievanceOfficerSection(
    isHindi: Boolean,
    context: Context,
    userId: String,
    accentColor: Color,
    cardBg: Color,
    cardBorder: Color,
    insetBg: Color,
    mutedInk: Color,
    isDark: Boolean
) {
    val colorScheme = MaterialTheme.colorScheme
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dpdp_grievance_section_card"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(1.dp, cardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 0.dp else 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = accentColor.copy(alpha = 0.12f),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Email,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = context.localizedString(R.string.dpdp_grievance_title, isHindi),
                        style = MaterialTheme.typography.titleMedium,
                        color = accentColor
                    )
                    Text(
                        text = context.localizedString(R.string.dpdp_grievance_subtitle, isHindi),
                        style = MaterialTheme.typography.bodySmall,
                        color = mutedInk
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = cardBorder)
            Spacer(modifier = Modifier.height(12.dp))

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = insetBg,
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = context.localizedString(R.string.dpdp_grievance_heading, isHindi),
                        style = MaterialTheme.typography.labelMedium,
                        color = mutedInk
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = context.localizedString(
                            R.string.dpdp_grievance_name,
                            isHindi,
                            DisclaimerContent.GRIEVANCE_OFFICER_NAME
                        ),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = accentColor
                    )
                    Text(
                        text = context.localizedString(
                            R.string.dpdp_grievance_email,
                            isHindi,
                            DisclaimerContent.GRIEVANCE_EMAIL
                        ),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Medium
                        ),
                        color = accentColor
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = context.localizedString(R.string.dpdp_grievance_sla, isHindi),
                        style = MaterialTheme.typography.bodySmall,
                        color = mutedInk
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = {
                            val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
                                data = Uri.parse("mailto:${DisclaimerContent.GRIEVANCE_EMAIL}")
                                putExtra(Intent.EXTRA_SUBJECT, "Devbhasha DPDP Grievance / Data Protection Query")
                                putExtra(Intent.EXTRA_TEXT, "User ID: $userId\n\nIssue / Data Protection Query:\n")
                            }
                            try {
                                context.startActivity(emailIntent)
                            } catch (_: Exception) {
                                Toast.makeText(
                                    context,
                                    context.localizedString(
                                        R.string.dpdp_grievance_email_fallback,
                                        isHindi,
                                        DisclaimerContent.GRIEVANCE_EMAIL
                                    ),
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        },
                        shape = RoundedCornerShape(15.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentColor,
                            contentColor = colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("send_grievance_email_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Email,
                            contentDescription = null,
                            tint = colorScheme.onPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = context.localizedString(R.string.dpdp_grievance_cta, isHindi),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = colorScheme.onPrimary
                        )
                    }
                }
            }
        }
    }
}
