package com.djphy.quotemate.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.djphy.quotemate.core.designsystem.theme.QuoteMateTheme
import com.djphy.quotemate.core.designsystem.theme.Spacing

@Composable
fun QmTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    icon: QmIcon? = null,
    error: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.Sentences,
    imeAction: ImeAction = ImeAction.Next,
    singleLine: Boolean = true,
    minHeight: Dp = 48.dp,
) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val numeric = keyboardType != KeyboardType.Text && keyboardType != KeyboardType.Email
    val textStyle = if (numeric) QuoteMateTheme.mono.medium else MaterialTheme.typography.bodyLarge
    val border = when {
        error != null -> scheme.error
        focused -> scheme.primary
        else -> scheme.outlineVariant
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Text(
            label,
            // The field announces its own label, so screen readers shouldn't read this one too.
            Modifier.clearAndSetSemantics {},
            style = MaterialTheme.typography.labelMedium,
            color = scheme.onSurfaceVariant,
        )
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = label },
            textStyle = textStyle.copy(color = scheme.onSurface),
            singleLine = singleLine,
            keyboardOptions = KeyboardOptions(
                capitalization = if (numeric) KeyboardCapitalization.None else capitalization,
                keyboardType = keyboardType,
                imeAction = if (singleLine) imeAction else ImeAction.Default,
            ),
            cursorBrush = SolidColor(scheme.primary),
            interactionSource = interaction,
            decorationBox = { field ->
                Row(
                    Modifier
                        .heightIn(min = minHeight)
                        .background(scheme.surfaceContainerLowest, MaterialTheme.shapes.medium)
                        .border(if (focused) 2.dp else 1.dp, border, MaterialTheme.shapes.medium)
                        .padding(horizontal = Spacing.md, vertical = Spacing.sm),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (icon != null) QmIcon(icon, tint = scheme.onSurfaceVariant)
                    Box(Modifier.weight(1f)) {
                        if (value.isEmpty()) Text(placeholder, style = textStyle, color = scheme.outline)
                        field()
                    }
                }
            },
        )
        if (error != null) Text(error, style = MaterialTheme.typography.bodySmall, color = scheme.error)
    }
}

/**
 * A numeric field bound to a typed [value]. Keeps exactly what the user is typing, and only rewrites the text when
 * [value] was changed elsewhere, such as by a +/− button.
 */
@Composable
fun <T> NumberField(
    value: T,
    parse: (String) -> T,
    format: (T) -> String,
    onValueChange: (T) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    decimal: Boolean = true,
    error: String? = null,
    imeAction: ImeAction = ImeAction.Next,
) {
    var text by remember { mutableStateOf(format(value)) }
    if (parse(text) != value) text = format(value)
    QmTextField(
        value = text,
        onValueChange = { input ->
            val clean = input.filter { it.isDigit() || (decimal && it == '.') }.take(MAX_NUMBER_LENGTH)
            text = clean
            onValueChange(parse(clean))
        },
        label = label,
        modifier = modifier,
        error = error,
        keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number,
        imeAction = imeAction,
    )
}

private const val MAX_NUMBER_LENGTH = 13
