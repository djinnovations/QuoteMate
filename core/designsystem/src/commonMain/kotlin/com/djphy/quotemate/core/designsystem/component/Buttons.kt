package com.djphy.quotemate.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.djphy.quotemate.core.designsystem.theme.QuoteMateTheme
import com.djphy.quotemate.core.designsystem.theme.Spacing

private const val STATE_CHANGE_MS = 120

enum class ButtonKind { Primary, Secondary, Accent, Danger }

@Composable
fun QmButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: ButtonKind = ButtonKind.Primary,
    icon: QmIcon? = null,
    trailingIcon: QmIcon? = null,
    enabled: Boolean = true,
    minHeight: Dp = 48.dp,
) {
    val scheme = MaterialTheme.colorScheme
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = minHeight),
        enabled = enabled,
        shape = MaterialTheme.shapes.medium,
        colors = when (kind) {
            ButtonKind.Primary -> ButtonDefaults.buttonColors()
            ButtonKind.Secondary -> buttonColors(scheme.surfaceContainerLowest, scheme.onSurface)
            ButtonKind.Accent -> buttonColors(scheme.secondaryContainer, scheme.onSecondaryContainer)
            ButtonKind.Danger -> buttonColors(scheme.surfaceContainerLowest, scheme.error)
        },
        border = if (kind == ButtonKind.Secondary || kind == ButtonKind.Danger) {
            BorderStroke(1.dp, scheme.outlineVariant)
        } else {
            null
        },
        contentPadding = PaddingValues(horizontal = Spacing.lg, vertical = Spacing.sm),
    ) {
        if (icon != null) QmIcon(icon, Modifier.padding(end = Spacing.xs), size = 18.dp)
        Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (trailingIcon != null) QmIcon(trailingIcon, Modifier.padding(start = Spacing.sm))
    }
}

@Composable
private fun buttonColors(container: Color, content: Color): ButtonColors =
    ButtonDefaults.buttonColors(containerColor = container, contentColor = content)

@Composable
fun QmIconButton(icon: QmIcon, description: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(48.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(4.dp)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest, MaterialTheme.shapes.medium)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
        contentAlignment = Alignment.Center,
    ) { QmIcon(icon, description = description) }
}

/** Dashed outline used for every "add another" action. */
@Composable
fun DashedButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.primary
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(role = Role.Button, onClick = onClick)
            .drawBehind {
                val dash = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))
                drawRoundRect(
                    color = color,
                    cornerRadius = CornerRadius(12.dp.toPx()),
                    style = Stroke(width = 1.5.dp.toPx(), pathEffect = dash),
                )
            }
            .padding(Spacing.md),
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        QmIcon(QmIcon.AddCircle, tint = color)
        Text(text, style = MaterialTheme.typography.labelLarge, color = color)
    }
}

/** A tap-to-choose answer. [compact] chips are for specs inside a card. */
@Composable
fun ChoiceChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: QmIcon? = null,
    compact: Boolean = false,
    showCheck: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    val idle = if (compact) scheme.surfaceContainerLow else scheme.surfaceContainerLowest
    val container by animateColorAsState(if (selected) scheme.primary else idle, tween(STATE_CHANGE_MS))
    val content by animateColorAsState(if (selected) scheme.onPrimary else scheme.onSurface, tween(STATE_CHANGE_MS))
    val shape = if (compact) MaterialTheme.shapes.small else MaterialTheme.shapes.medium
    Row(
        modifier
            .defaultMinSize(minHeight = if (compact) 36.dp else 44.dp)
            .clip(shape)
            .background(container)
            .border(1.dp, if (selected || compact) container else scheme.outlineVariant, shape)
            .selectable(selected = selected, role = Role.Checkbox, onClick = onClick)
            .padding(horizontal = if (compact) 10.dp else Spacing.md),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val leading = if (showCheck && selected) QmIcon.Check else icon
        if (leading != null) QmIcon(leading, size = 18.dp, tint = if (selected) content else scheme.primary)
        Text(text, style = MaterialTheme.typography.labelMedium, color = content, maxLines = 1)
    }
}

/** Two or three mutually exclusive views, e.g. Quotation / Invoice. */
@Composable
fun SegmentedControl(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier.fillMaxWidth().background(scheme.surfaceContainer, MaterialTheme.shapes.large).padding(4.dp),
    ) { options.forEachIndexed { index, option -> Segment(option, index == selected) { onSelect(index) } } }
}

@Composable
private fun RowScope.Segment(text: String, selected: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.medium
    Box(
        Modifier
            .weight(1f)
            .heightIn(min = 44.dp)
            .clip(shape)
            .background(if (selected) scheme.surfaceContainerLowest else Color.Transparent)
            .border(1.dp, if (selected) scheme.outlineVariant else Color.Transparent, shape)
            .selectable(selected, role = Role.Tab, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) scheme.primary else scheme.onSurfaceVariant,
        )
    }
}

enum class BadgeTone { Primary, Accent, Success, Neutral }

@Composable
fun Badge(text: String, tone: BadgeTone, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val status = QuoteMateTheme.status
    val (container, content) = when (tone) {
        BadgeTone.Primary -> scheme.surfaceVariant to scheme.primary
        BadgeTone.Accent -> scheme.secondaryContainer to scheme.onSecondaryContainer
        BadgeTone.Success -> status.successContainer to status.onSuccessContainer
        BadgeTone.Neutral -> scheme.surfaceContainer to scheme.onSurfaceVariant
    }
    Text(
        text,
        modifier.background(container, MaterialTheme.shapes.extraSmall).padding(horizontal = 8.dp, vertical = 2.dp),
        color = content,
        style = MaterialTheme.typography.labelSmall,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/** The round tick on selectable cards. */
@Composable
fun SelectionMark(selected: Boolean, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    QmIcon(
        if (selected) QmIcon.CheckCircle else QmIcon.Unchecked,
        modifier.clip(CircleShape),
        size = 24.dp,
        tint = if (selected) scheme.primary else scheme.outlineVariant,
    )
}
