package com.example.ui.screens

import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.LocalDarkTheme
import com.example.utils.localizedString

@Composable
internal fun loginText(
    @StringRes resId: Int,
    language: LoginLanguage,
    vararg args: Any
): String {
    if (LocalInspectionMode.current) {
        return if (args.isEmpty()) stringResource(resId) else stringResource(resId, *args)
    }
    val context = LocalContext.current
    val languageCode = language.code
    return remember(context, resId, languageCode, args.contentHashCode()) {
        runCatching { context.localizedString(resId, languageCode, *args) }
            .getOrElse {
                if (args.isEmpty()) context.getString(resId) else context.getString(resId, *args)
            }
    }
}

/**
 * Formats raw 10-digit mobile numbers as 5+5 ("98765 43210") for display while storing digits only.
 */
internal class FivePlusFivePhoneVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val digits = text.text.take(10)
        val formatted = if (digits.length > 5) {
            digits.substring(0, 5) + " " + digits.substring(5)
        } else {
            digits
        }
        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                val clamped = offset.coerceIn(0, digits.length)
                return if (clamped <= 5) clamped else clamped + 1
            }

            override fun transformedToOriginal(offset: Int): Int {
                val clamped = offset.coerceIn(0, formatted.length)
                val mapped = if (clamped <= 5) clamped else clamped - 1
                return mapped.coerceIn(0, digits.length)
            }
        }
        return TransformedText(AnnotatedString(formatted), offsetMapping)
    }
}

@Composable
internal fun LoginHeroSection(
    selectedLanguage: LoginLanguage,
    isSubmitting: Boolean,
    isKeyboardVisible: Boolean = false,
    titleInk: Color,
    mutedInk: Color,
    onLanguageSelected: (LoginLanguage) -> Unit
) {
    var languageMenuExpanded by remember { mutableStateOf(false) }
    val isDark = LocalDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val currentLanguageLabel = loginText(selectedLanguage.labelRes, selectedLanguage)
    val languageToggleCd = loginText(R.string.login_language_toggle_cd, selectedLanguage, currentLanguageLabel)
    val pillBg = if (isDark) colorScheme.surfaceContainerLow else colorScheme.surfaceContainerLowest

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = if (isKeyboardVisible) 8.dp else 16.dp
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                Surface(
                    onClick = { languageMenuExpanded = true },
                    enabled = !isSubmitting,
                    shape = CircleShape,
                    color = pillBg,
                    border = BorderStroke(1.dp, colorScheme.outline),
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .semantics { contentDescription = languageToggleCd }
                        .testTag("language_toggle_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Language,
                            contentDescription = null,
                            tint = colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = currentLanguageLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = titleInk
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowDown,
                            contentDescription = null,
                            tint = mutedInk,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                DropdownMenu(
                    expanded = languageMenuExpanded,
                    onDismissRequest = { languageMenuExpanded = false }
                ) {
                    LoginLanguage.entries.forEach { language ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = loginText(language.labelRes, language),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (language == selectedLanguage) {
                                        FontWeight.SemiBold
                                    } else {
                                        FontWeight.Normal
                                    }
                                )
                            },
                            onClick = {
                                languageMenuExpanded = false
                                onLanguageSelected(language)
                            }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(if (isKeyboardVisible) 4.dp else 12.dp))

        Image(
            painter = painterResource(id = R.drawable.login_logo),
            contentDescription = loginText(R.string.login_logo_cd, selectedLanguage),
            contentScale = ContentScale.Fit,
            modifier = Modifier.height(if (isKeyboardVisible) 64.dp else 88.dp)
        )

        Spacer(modifier = Modifier.height(if (isKeyboardVisible) 8.dp else 12.dp))

        Text(
            text = loginText(R.string.login_brand_name, selectedLanguage),
            style = MaterialTheme.typography.displaySmall,
            color = titleInk,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() }
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = loginText(R.string.login_hero_subtitle, selectedLanguage),
            style = MaterialTheme.typography.bodyMedium,
            color = mutedInk,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        )
    }
}

@Composable
internal fun PhoneInputRow(
    selectedCountry: CountryOption,
    language: LoginLanguage,
    phoneDigits: String,
    isError: Boolean,
    enabled: Boolean,
    inputBg: Color,
    inputBorder: Color,
    titleInk: Color,
    mutedInk: Color,
    focusRequester: FocusRequester,
    onPhoneChanged: (String) -> Unit,
    onImeDone: () -> Unit,
    onPhoneFieldBoundsChanged: (Rect) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    var isFocused by remember { mutableStateOf(false) }

    val selectedCountryName = loginText(selectedCountry.nameRes, language)
    val countryCodeCd = loginText(
        R.string.login_country_picker_cd,
        language,
        selectedCountryName,
        selectedCountry.dialCode
    )

    val borderColor by animateColorAsState(
        targetValue = when {
            isError -> colorScheme.error
            isFocused -> colorScheme.primary
            else -> inputBorder
        },
        animationSpec = tween(durationMillis = 160),
        label = "phone_input_border_color"
    )
    val borderWidth = if (isFocused || isError) 1.5.dp else 1.dp

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = inputBg,
        border = BorderStroke(width = borderWidth, color = borderColor),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .onPlaced { onPhoneFieldBoundsChanged(it.boundsInRoot()) }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .padding(start = 16.dp, end = 12.dp, top = 14.dp, bottom = 14.dp)
                    .clearAndSetSemantics { contentDescription = countryCodeCd }
                    .testTag("country_code_picker")
            ) {
                Text(
                    text = selectedCountry.dialCode,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (enabled) titleInk else titleInk.copy(alpha = 0.38f),
                    maxLines = 1
                )
            }

            VerticalDivider(
                modifier = Modifier.height(26.dp),
                thickness = 1.dp,
                color = colorScheme.outline
            )

            Box(
                contentAlignment = Alignment.CenterStart,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 14.dp, vertical = 14.dp)
            ) {
                BasicTextField(
                    value = phoneDigits,
                    onValueChange = onPhoneChanged,
                    enabled = enabled,
                    singleLine = true,
                    visualTransformation = remember { FivePlusFivePhoneVisualTransformation() },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Phone,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { onImeDone() }),
                    cursorBrush = SolidColor(colorScheme.primary),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = if (enabled) titleInk else titleInk.copy(alpha = 0.5f),
                        letterSpacing = 0.5.sp
                    ),
                    decorationBox = { innerTextField ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (phoneDigits.isEmpty()) {
                                Text(
                                    text = loginText(R.string.login_phone_placeholder, language),
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        letterSpacing = 0.5.sp
                                    ),
                                    color = mutedInk.copy(alpha = 0.7f),
                                    maxLines = 1
                                )
                            }
                            innerTextField()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .onFocusChanged { isFocused = it.isFocused }
                        .testTag("phone_number_input")
                )
            }
        }
    }
}

@Composable
internal fun LoginLegalNotice(
    language: LoginLanguage,
    mutedInk: Color,
    onTermsClick: () -> Unit,
    onPrivacyClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val template = loginText(R.string.login_legal_notice, language)
    val termsLabel = loginText(R.string.login_legal_terms, language)
    val privacyLabel = loginText(R.string.login_consent_privacy, language)
    val primaryColor = MaterialTheme.colorScheme.primary

    val linkStyles = remember(primaryColor) {
        TextLinkStyles(
            style = SpanStyle(
                color = primaryColor,
                textDecoration = TextDecoration.Underline,
                fontWeight = FontWeight.Medium
            )
        )
    }

    val legalAnnotatedText = remember(template, termsLabel, privacyLabel, linkStyles) {
        buildAnnotatedString {
            val token1 = "%1\$s"
            val token2 = "%2\$s"
            val idx1 = template.indexOf(token1)
            val idx2 = template.indexOf(token2)

            if (idx1 >= 0 && idx2 >= 0) {
                val tokens = listOf(
                    Triple(idx1, token1, "terms" to termsLabel),
                    Triple(idx2, token2, "privacy" to privacyLabel)
                ).sortedBy { it.first }

                var cursor = 0
                for ((pos, token, pair) in tokens) {
                    if (pos > cursor) {
                        append(template.substring(cursor, pos))
                    }
                    val (tag, label) = pair
                    withLink(
                        LinkAnnotation.Clickable(
                            tag = tag,
                            styles = linkStyles,
                            linkInteractionListener = {
                                if (tag == "terms") onTermsClick() else onPrivacyClick()
                            }
                        )
                    ) {
                        append(label)
                    }
                    cursor = pos + token.length
                }
                if (cursor < template.length) {
                    append(template.substring(cursor))
                }
            } else {
                append(template)
            }
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
    ) {
        Text(
            text = legalAnnotatedText,
            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
            color = mutedInk,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("login_legal_notice")
        )
    }
}

@Composable
internal fun InlineErrorRow(
    message: String,
    language: LoginLanguage,
    modifier: Modifier = Modifier
) {
    val errorIconCd = loginText(R.string.login_error_icon_cd, language)

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier
                .padding(top = 1.dp)
                .defaultMinSize(minWidth = 18.dp, minHeight = 18.dp)
                .clearAndSetSemantics { contentDescription = errorIconCd }
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = 5.dp)
            ) {
                Text(
                    text = "!",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onError
                )
            }
        }
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.weight(1f)
        )
    }
}
