package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.exifinterface.media.ExifInterface
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
internal fun UnderlineTextField(
    label: String,
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit,
    fieldTestTag: String,
    required: Boolean = false,
    errorText: String? = null,
    enabled: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    var isFocused by remember { mutableStateOf(false) }
    val hasError = !errorText.isNullOrBlank()
    val colors = MaterialTheme.colorScheme

    val underlineColor by animateColorAsState(
        targetValue = when {
            hasError -> colors.error
            isFocused -> colors.primary
            else -> colors.outlineVariant
        },
        animationSpec = tween(durationMillis = 150),
        label = "underline_color"
    )
    val underlineThickness by animateDpAsState(
        targetValue = if (isFocused || hasError) 1.5.dp else 1.dp,
        animationSpec = tween(durationMillis = 150),
        label = "underline_thickness"
    )

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = buildAnnotatedString {
                append(label)
                if (required) {
                    withStyle(SpanStyle(color = colors.primary, fontWeight = FontWeight.SemiBold)) {
                        append("*")
                    }
                }
            },
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Medium
            ),
            color = if (isFocused) colors.primary else colors.onSurfaceVariant
        )

        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                color = colors.onSurface
            ),
            cursorBrush = SolidColor(colors.primary),
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .onFocusChanged { isFocused = it.isFocused }
                .testTag(fieldTestTag),
            decorationBox = { innerTextField ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.onSurfaceVariant.copy(alpha = 0.65f)
                        )
                    }
                    innerTextField()
                }
            }
        )

        HorizontalDivider(
            color = underlineColor,
            thickness = underlineThickness
        )

        AnimatedVisibility(
            visible = hasError,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Text(
                text = errorText.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = colors.error,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
internal fun UnderlineClickableField(
    label: String,
    value: String,
    placeholder: String,
    trailingIcon: ImageVector,
    trailingIconCd: String,
    enabled: Boolean,
    onClick: () -> Unit,
    fieldTestTag: String
) {
    val colors = MaterialTheme.colorScheme
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Medium
            ),
            color = colors.onSurfaceVariant
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .clickable(enabled = enabled, onClick = onClick)
                .padding(vertical = 12.dp)
                .testTag(fieldTestTag),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = value.ifBlank { placeholder },
                style = MaterialTheme.typography.bodyLarge,
                color = if (value.isBlank()) colors.onSurfaceVariant.copy(alpha = 0.65f) else colors.onSurface,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = trailingIcon,
                contentDescription = trailingIconCd,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }

        HorizontalDivider(
            color = colors.outlineVariant,
            thickness = 1.dp
        )
    }
}

internal fun formatMaskedPhone(rawPhone: String): String {
    val trimmed = rawPhone.trim()
    if (trimmed.isBlank()) return ""
    val digitsOnly = trimmed.filter { it.isDigit() }
    if (digitsOnly.length < 6) return trimmed

    val (countryCode, localDigits) = when {
        digitsOnly.length == 10 -> "+91" to digitsOnly
        digitsOnly.length == 12 && digitsOnly.startsWith("91") -> "+91" to digitsOnly.substring(2)
        digitsOnly.length > 10 -> "+${digitsOnly.dropLast(10)}" to digitsOnly.takeLast(10)
        else -> "" to digitsOnly
    }

    val maskedLocal = if (localDigits.length == 10) {
        "${localDigits.take(3)}xxxx${localDigits.takeLast(3)}"
    } else {
        "${localDigits.take(2)}xxxx${localDigits.takeLast(2)}"
    }
    return if (countryCode.isNotBlank()) "$countryCode-$maskedLocal" else maskedLocal
}

internal fun parseDateToCalendar(rawDate: String): Calendar {
    val fallback = Calendar.getInstance().apply {
        set(1995, Calendar.JANUARY, 1)
    }
    val cleaned = rawDate.trim()
    if (cleaned.isBlank()) return fallback

    val patterns = listOf("dd-MMMM-yyyy", "dd-MMM-yyyy", "dd/MM/yyyy", "yyyy-MM-dd", "dd-MM-yyyy")
    for (pattern in patterns) {
        try {
            val parsed = SimpleDateFormat(pattern, Locale.ENGLISH).apply { isLenient = false }.parse(cleaned)
            if (parsed != null) {
                return Calendar.getInstance().apply { time = parsed }
            }
        } catch (_: Exception) {
            // Try next format
        }
    }
    return fallback
}

internal fun parseTimeToHourMinute(rawTime: String): Pair<Int, Int> {
    val cleaned = rawTime.trim()
    if (cleaned.isBlank()) return 9 to 0

    val patterns = listOf("hh:mm a", "h:mm a", "HH:mm", "H:mm")
    for (pattern in patterns) {
        try {
            val parsed = SimpleDateFormat(pattern, Locale.ENGLISH).apply { isLenient = false }.parse(cleaned)
            if (parsed != null) {
                val cal = Calendar.getInstance().apply { time = parsed }
                return cal.get(Calendar.HOUR_OF_DAY) to cal.get(Calendar.MINUTE)
            }
        } catch (_: Exception) {
            // Try next format
        }
    }
    return 9 to 0
}

private fun readExifTransformMatrix(context: Context, uri: Uri): Matrix? {
    val orientation = try {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            ExifInterface(stream).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        } ?: ExifInterface.ORIENTATION_NORMAL
    } catch (_: Exception) {
        ExifInterface.ORIENTATION_NORMAL
    }

    val matrix = Matrix()
    when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
        ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
        ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
        ExifInterface.ORIENTATION_TRANSPOSE -> {
            matrix.postRotate(90f)
            matrix.preScale(-1f, 1f)
        }
        ExifInterface.ORIENTATION_TRANSVERSE -> {
            matrix.postRotate(270f)
            matrix.preScale(-1f, 1f)
        }
        else -> return null
    }
    return matrix
}

internal fun compressUriToJpegBytes(context: Context, uri: Uri): ByteArray? {
    val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, boundsOptions)
    }
    if (boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0) return null

    val maxDim = 1024
    var sampleSize = 1
    while (boundsOptions.outWidth / sampleSize > maxDim * 2 || boundsOptions.outHeight / sampleSize > maxDim * 2) {
        sampleSize *= 2
    }

    val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, decodeOptions)
    } ?: return null

    var finalBitmap: Bitmap? = null
    return try {
        val scale = minOf(
            1f,
            maxDim.toFloat() / maxOf(decoded.width, decoded.height).toFloat()
        )
        val exifMatrix = readExifTransformMatrix(context, uri)
        finalBitmap = if (scale < 1f || exifMatrix != null) {
            val transform = Matrix().apply {
                if (scale < 1f) {
                    postScale(scale, scale)
                }
                if (exifMatrix != null) {
                    postConcat(exifMatrix)
                }
            }
            Bitmap.createBitmap(
                decoded,
                0,
                0,
                decoded.width,
                decoded.height,
                transform,
                true
            )
        } else {
            decoded
        }

        val output = ByteArrayOutputStream()
        finalBitmap.compress(Bitmap.CompressFormat.JPEG, 85, output)
        output.toByteArray()
    } finally {
        if (finalBitmap != null && finalBitmap !== decoded && !finalBitmap.isRecycled) {
            finalBitmap.recycle()
        }
        if (!decoded.isRecycled) {
            decoded.recycle()
        }
    }
}
