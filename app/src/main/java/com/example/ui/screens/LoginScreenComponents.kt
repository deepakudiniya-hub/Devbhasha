package com.example.ui.screens

import androidx.annotation.StringRes
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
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
import com.example.R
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
    val isHindi = language == LoginLanguage.HINDI
    return remember(context, resId, isHindi, args.contentHashCode()) {
        runCatching { context.localizedString(resId, isHindi, *args) }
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
    val currentLanguageLabel = stringResource(selectedLanguage.labelRes)
    val languageToggleCd = loginText(R.string.login_language_toggle_cd, selectedLanguage, currentLanguageLabel)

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
                start = 24.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = if (isKeyboardVisible) 12.dp else 20.dp
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                TextButton(
                    onClick = { languageMenuExpanded = true },
                    enabled = !isSubmitting,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .semantics { contentDescription = languageToggleCd }
                        .testTag("language_toggle_button")
                ) {
                    Text(
                        text = currentLanguageLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = titleInk
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = null,
                        tint = mutedInk,
                        modifier = Modifier.size(18.dp)
                    )
                }

                DropdownMenu(
                    expanded = languageMenuExpanded,
                    onDismissRequest = { languageMenuExpanded = false }
                ) {
                    LoginLanguage.entries.forEach { language ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = stringResource(language.labelRes),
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

        Image(
            painter = painterResource(id = R.drawable.login_logo),
            contentDescription = loginText(R.string.login_logo_cd, selectedLanguage),
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .height(96.dp)
                .padding(top = 4.dp)
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = loginText(R.string.login_brand_name, selectedLanguage),
            style = MaterialTheme.typography.displaySmall,
            color = titleInk,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() }
        )

        Spacer(modifier = Modifier.height(4.dp))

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
    val selectedCountryName = loginText(selectedCountry.nameRes, language)
    val countryCodeCd = loginText(
        R.string.login_country_picker_cd,
        language,
        selectedCountryName,
        selectedCountry.dialCode
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = inputBg,
            border = BorderStroke(
                width = 1.dp,
                color = if (isError) {
                    MaterialTheme.colorScheme.error
                } else {
                    inputBorder
                }
            ),
            modifier = Modifier
                .heightIn(min = 56.dp)
                .defaultMinSize(minWidth = 60.dp)
                .clearAndSetSemantics { contentDescription = countryCodeCd }
                .testTag("country_code_picker")
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
            ) {
                Text(
                    text = selectedCountry.dialCode,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (enabled) {
                        titleInk
                    } else {
                        titleInk.copy(alpha = 0.38f)
                    },
                    maxLines = 1
                )
            }
        }

        OutlinedTextField(
            value = phoneDigits,
            onValueChange = onPhoneChanged,
            enabled = enabled,
            isError = isError,
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
            visualTransformation = remember { FivePlusFivePhoneVisualTransformation() },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Phone,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(onDone = { onImeDone() }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = inputBorder,
                errorBorderColor = MaterialTheme.colorScheme.error,
                focusedContainerColor = inputBg,
                unfocusedContainerColor = inputBg,
                errorContainerColor = inputBg,
                focusedTextColor = titleInk,
                unfocusedTextColor = titleInk,
                focusedPlaceholderColor = mutedInk,
                unfocusedPlaceholderColor = mutedInk
            ),
            placeholder = {
                Text(
                    text = loginText(R.string.login_phone_placeholder, language),
                    style = MaterialTheme.typography.bodyLarge,
                    color = mutedInk
                )
            },
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                color = titleInk
            ),
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 56.dp)
                .onPlaced { onPhoneFieldBoundsChanged(it.boundsInRoot()) }
                .focusRequester(focusRequester)
                .testTag("phone_number_input")
        )
    }
}

@Composable
internal fun ConsentRow(
    checked: Boolean,
    enabled: Boolean,
    language: LoginLanguage,
    mutedInk: Color,
    onCheckedChange: (Boolean) -> Unit,
    onTermsClick: () -> Unit,
    onPrivacyClick: () -> Unit
) {
    val checkboxCd = loginText(R.string.login_consent_checkbox_cd, language)
    val prefix = loginText(R.string.login_consent_prefix, language).trimEnd()
    val termsLabel = loginText(R.string.login_consent_terms, language).trim()
    val conjunction = loginText(R.string.login_consent_and, language).trim()
    val privacyLabel = loginText(R.string.login_consent_privacy, language).trim()

    val linkStyles = TextLinkStyles(
        style = SpanStyle(
            color = MaterialTheme.colorScheme.primary,
            textDecoration = TextDecoration.Underline,
            fontWeight = FontWeight.Medium
        )
    )

    val consentAnnotatedText = buildAnnotatedString {
        append(prefix)
        append(" ")
        withLink(
            LinkAnnotation.Clickable(
                tag = "terms",
                styles = linkStyles,
                linkInteractionListener = { onTermsClick() }
            )
        ) {
            append(termsLabel)
        }
        append(" ")
        append(conjunction)
        append(" ")
        withLink(
            LinkAnnotation.Clickable(
                tag = "privacy",
                styles = linkStyles,
                linkInteractionListener = { onPrivacyClick() }
            )
        ) {
            append(privacyLabel)
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .semantics { contentDescription = checkboxCd }
                .testTag("terms_checkbox")
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 48.dp)
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                text = consentAnnotatedText,
                style = MaterialTheme.typography.bodyMedium,
                color = mutedInk
            )
        }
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
