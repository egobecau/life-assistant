package com.egobecau.lifeassistant.feature.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.egobecau.lifeassistant.ui.theme.RhineIcons
import com.egobecau.lifeassistant.ui.theme.RhineTextStyles
import com.egobecau.lifeassistant.ui.theme.RhineTheme

/** Display sizes are already large, so they follow the system font size only up to 130%. */
@Composable
internal fun limitedSp(size: TextUnit): TextUnit = with(LocalDensity.current) {
    (size.value * fontScale.coerceAtMost(1.3f)).dp.toSp()
}

/** One-line amount that shrinks to stay complete instead of being cut off. */
@Composable
internal fun NumberText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    minSize: TextUnit = 11.sp,
) {
    val large = style.fontSize.value >= 26
    val size = if (large) limitedSp(style.fontSize) else style.fontSize
    val line = if (large) limitedSp(style.lineHeight) else style.lineHeight
    // Keep the full line height so the layout does not jump while the text shrinks.
    val height = with(LocalDensity.current) { line.toDp() }
    BasicText(
        text = text,
        modifier = modifier.heightIn(min = height).wrapContentHeight(),
        style = style.copy(color = color, fontSize = size, lineHeight = line),
        maxLines = 1,
        softWrap = false,
        autoSize = TextAutoSize.StepBased(minFontSize = minSize, maxFontSize = size, stepSize = 0.5.sp),
    )
}

@Composable
internal fun IconAction(
    icon: ImageVector,
    description: String,
    tint: Color,
    modifier: Modifier = Modifier,
    iconModifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .size(48.dp)
            .alpha(if (enabled) 1f else 0.4f)
            .semantics { contentDescription = description }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = iconModifier.size(20.dp))
    }
}

@Composable
internal fun ActionButton(
    label: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    primary: Boolean = false,
    danger: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val colors = RhineTheme.colors
    val content = when {
        primary -> colors.onAccent
        danger -> colors.danger
        else -> colors.textPrimary
    }
    Row(
        modifier = modifier
            .heightIn(min = 46.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .background(if (primary) colors.accent else colors.surface)
            .border(1.dp, if (primary) colors.accent else colors.border)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(label, style = MaterialTheme.typography.titleSmall, color = content, maxLines = 2)
    }
}

/** Selectable chip. */
@Composable
internal fun Choice(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val colors = RhineTheme.colors
    Box(
        modifier = modifier
            .heightIn(min = 40.dp)
            .background(if (selected) colors.primaryAction else colors.surface)
            .border(1.dp, if (selected) colors.primaryAction else colors.border)
            .clickableChoice(selected, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) colors.onPrimaryAction else colors.textPrimary,
        )
    }
}

internal data class Segment(val title: String, val caption: String? = null)

/** Bordered segments; wraps into rows of [perRow]. */
@Composable
internal fun Segments(
    items: List<Segment>,
    selected: Int?,
    modifier: Modifier = Modifier,
    perRow: Int = 3,
    onSelect: (Int) -> Unit,
) {
    val colors = RhineTheme.colors
    Column(
        modifier = modifier.fillMaxWidth().background(colors.border).padding(1.dp),
        verticalArrangement = Arrangement.spacedBy(1.dp),
    ) {
        val large = LocalDensity.current.fontScale > 1.5f && items.any { it.caption != null }
        val size = if (large) 2 else perRow
        items.withIndex().chunked(size).forEach { row ->
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                for ((index, item) in row) {
                    val on = index == selected
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(if (on) colors.inset else colors.surface)
                            .clickableChoice(on) { onSelect(index) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Spacer(Modifier.height(if (item.caption == null) 11.dp else 7.dp))
                        Text(
                            text = item.title,
                            style = if (item.caption == null) MaterialTheme.typography.labelLarge
                                else RhineTextStyles.feeAmount,
                            color = colors.textPrimary,
                            maxLines = 1,
                        )
                        if (item.caption != null) {
                            Text(
                                text = item.caption,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                        }
                        Spacer(Modifier.height(if (item.caption == null) 9.dp else 5.dp))
                        Spacer(Modifier.weight(1f))
                        Box(
                            Modifier.fillMaxWidth().height(3.dp)
                                .background(if (on) colors.accent else Color.Transparent),
                        )
                    }
                }
                repeat(size - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** Check row for a yes/no option. */
@Composable
internal fun OptionRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val colors = RhineTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 46.dp)
            .clickableChoice(checked, role = Role.Checkbox) { onChange(!checked) }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .background(if (checked) colors.accent else colors.surface)
                .border(1.dp, if (checked) colors.accent else colors.textMuted),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) {
                Icon(RhineIcons.Check, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(16.dp))
            }
        }
        Spacer(Modifier.width(10.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
    }
}

@Composable
internal fun InputField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    suffix: String? = null,
    number: Boolean = false,
    autoFocus: Boolean = false,
) {
    val colors = RhineTheme.colors
    val focus = remember { FocusRequester() }
    if (autoFocus) LaunchedEffect(Unit) { focus.requestFocus() }
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .background(colors.surface)
                .border(1.dp, colors.border)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = true,
                textStyle = (if (number) RhineTextStyles.feeAmount else MaterialTheme.typography.bodyLarge)
                    .copy(color = colors.textPrimary),
                cursorBrush = SolidColor(colors.accent),
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (number) KeyboardType.Decimal else KeyboardType.Text,
                ),
                modifier = Modifier.weight(1f).focusRequester(focus).semantics { contentDescription = label },
            )
            if (suffix != null) {
                Text(suffix, style = RhineTextStyles.expression, color = colors.textSecondary)
            }
        }
    }
}

internal data class Share(val label: String, val value: Float, val color: Color)

/** Proportional bar with its legend. */
@Composable
internal fun Composition(shares: List<Share>, labelColor: Color, modifier: Modifier = Modifier) {
    Column(modifier) {
        Row(Modifier.fillMaxWidth().height(10.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            for (share in shares) {
                Box(Modifier.weight(share.value.coerceAtLeast(0.012f)).fillMaxHeight().background(share.color))
            }
        }
        Spacer(Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            for (share in shares) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).background(share.color))
                    Spacer(Modifier.width(5.dp))
                    Text(share.label, style = RhineTextStyles.meta, color = labelColor)
                }
            }
        }
    }
}

@Composable
internal fun NoticeBanner(text: String, foreground: Color, background: Color) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = foreground,
        maxLines = 3,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.fillMaxWidth().background(background).padding(horizontal = 20.dp, vertical = 8.dp),
    )
}

@Composable
internal fun RhineDialog(
    title: String,
    confirm: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    enabled: Boolean = true,
    showCancel: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colors = RhineTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RectangleShape,
        containerColor = colors.canvas,
        title = { Text(title, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary) },
        text = content,
        dismissButton = { if (showCancel) ActionButton("取消", onClick = onDismiss) },
        confirmButton = { ActionButton(confirm, primary = true, enabled = enabled, onClick = onConfirm) },
    )
}

private fun Modifier.clickableChoice(
    selected: Boolean,
    role: Role = Role.RadioButton,
    onClick: () -> Unit,
) = selectable(selected = selected, role = role, onClick = onClick)
