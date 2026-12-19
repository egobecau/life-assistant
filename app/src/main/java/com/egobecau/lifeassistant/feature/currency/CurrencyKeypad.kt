package com.egobecau.lifeassistant.feature.currency

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.egobecau.lifeassistant.ui.theme.RhineIcons
import com.egobecau.lifeassistant.ui.theme.RhineTextStyles
import com.egobecau.lifeassistant.ui.theme.RhineTheme

@Composable
internal fun CollapsedKeypadBar(
    baseCode: String,
    expression: String,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RhineTheme.colors
    Column(modifier = modifier.fillMaxWidth().background(colors.surface)) {
        HorizontalDivider(thickness = 1.dp, color = colors.border)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .clickable(role = Role.Button, onClick = onExpand)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = RhineIcons.Keyboard,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "展开计算键盘",
                style = MaterialTheme.typography.labelLarge,
                color = colors.textPrimary,
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "$baseCode · $expression",
                style = RhineTextStyles.meta,
                color = colors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = RhineIcons.ChevronUp,
                contentDescription = "展开计算键盘",
                tint = colors.textSecondary,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
internal fun CurrencyKeypad(
    baseCode: String,
    expression: String,
    compact: Boolean,
    showCollapseBar: Boolean,
    onKey: (String) -> Unit,
    onCollapse: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RhineTheme.colors
    val haptic = LocalHapticFeedback.current
    val keyHeight = if (compact) 38.dp else 50.dp
    val gap = if (compact) 4.dp else 6.dp

    fun press(value: String) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onKey(value)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.canvas),
    ) {
        if (showCollapseBar) {
            HorizontalDivider(thickness = 1.dp, color = colors.border)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                .height(34.dp)
                    .background(colors.surface)
                    .clickable(role = Role.Button, onClick = onCollapse)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = baseCode,
                    style = RhineTextStyles.meta,
                    color = colors.accent,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = expression,
                    style = RhineTextStyles.meta,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.StartEllipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "收起",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                )
                Spacer(modifier = Modifier.width(2.dp))
                Icon(
                    imageVector = RhineIcons.ChevronDown,
                    contentDescription = "收起计算键盘",
                    tint = colors.textMuted,
                    modifier = Modifier.size(14.dp),
                )
            }
            HorizontalDivider(thickness = 1.dp, color = colors.borderSubtle)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = if (compact) 6.dp else 8.dp),
            verticalArrangement = Arrangement.spacedBy(gap),
        ) {
            // Row 1: C, Backspace, ÷, ×
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(gap),
            ) {
                KeypadButton(
                    label = "C",
                    contentDesc = "清空",
                    background = colors.keyOperator,
                    contentColor = colors.danger,
                    borderColor = colors.border,
                    isOperator = true,
                    height = keyHeight,
                    modifier = Modifier.weight(1f),
                    onClick = { press("C") },
                )
                KeypadIconButton(
                    icon = RhineIcons.Backspace,
                    contentDesc = "退格",
                    background = colors.keyOperator,
                    contentColor = colors.textPrimary,
                    borderColor = colors.border,
                    height = keyHeight,
                    modifier = Modifier.weight(1f),
                    onClick = { press("⌫") },
                )
                KeypadButton(
                    label = "÷",
                    contentDesc = "除以",
                    background = colors.keyOperator,
                    contentColor = colors.accent,
                    borderColor = colors.border,
                    isOperator = true,
                    height = keyHeight,
                    modifier = Modifier.weight(1f),
                    onClick = { press("÷") },
                )
                KeypadButton(
                    label = "×",
                    contentDesc = "乘以",
                    background = colors.keyOperator,
                    contentColor = colors.accent,
                    borderColor = colors.border,
                    isOperator = true,
                    height = keyHeight,
                    modifier = Modifier.weight(1f),
                    onClick = { press("×") },
                )
            }

            // Row 2: 7, 8, 9, − (sends ASCII "-")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(gap),
            ) {
                KeypadDigit("7", keyHeight, Modifier.weight(1f)) { press("7") }
                KeypadDigit("8", keyHeight, Modifier.weight(1f)) { press("8") }
                KeypadDigit("9", keyHeight, Modifier.weight(1f)) { press("9") }
                KeypadButton(
                    label = "−",
                    contentDesc = "减",
                    background = colors.keyOperator,
                    contentColor = colors.accent,
                    borderColor = colors.border,
                    isOperator = true,
                    height = keyHeight,
                    modifier = Modifier.weight(1f),
                    onClick = { press("-") },
                )
            }

            // Row 3: 4, 5, 6, +
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(gap),
            ) {
                KeypadDigit("4", keyHeight, Modifier.weight(1f)) { press("4") }
                KeypadDigit("5", keyHeight, Modifier.weight(1f)) { press("5") }
                KeypadDigit("6", keyHeight, Modifier.weight(1f)) { press("6") }
                KeypadButton(
                    label = "+",
                    contentDesc = "加",
                    background = colors.keyOperator,
                    contentColor = colors.accent,
                    borderColor = colors.border,
                    isOperator = true,
                    height = keyHeight,
                    modifier = Modifier.weight(1f),
                    onClick = { press("+") },
                )
            }

            // Rows 4 & 5: [1 2 3 / 0(span 2) .] + tall "=" button on the right
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(gap),
            ) {
                Column(
                    modifier = Modifier.weight(3f),
                    verticalArrangement = Arrangement.spacedBy(gap),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(gap),
                    ) {
                        KeypadDigit("1", keyHeight, Modifier.weight(1f)) { press("1") }
                        KeypadDigit("2", keyHeight, Modifier.weight(1f)) { press("2") }
                        KeypadDigit("3", keyHeight, Modifier.weight(1f)) { press("3") }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(gap),
                    ) {
                        KeypadDigit("0", keyHeight, Modifier.weight(2f)) { press("0") }
                        KeypadDigit(".", keyHeight, Modifier.weight(1f)) { press(".") }
                    }
                }

                val eqShape = RoundedCornerShape(4.dp)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(eqShape)
                        .background(colors.accent)
                        .semantics { contentDescription = "等于" }
                        .clickable(role = Role.Button) { press("=") },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "=",
                        style = RhineTextStyles.keypadOperator,
                        color = Color.White,
                    )
                }
            }
        }
    }
}

@Composable
private fun KeypadDigit(
    digit: String,
    height: Dp,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = RhineTheme.colors
    KeypadButton(
        label = digit,
        contentDesc = if (digit == ".") "小数点" else digit,
        background = colors.surface,
        contentColor = colors.textPrimary,
        borderColor = colors.borderSubtle,
        isOperator = false,
        height = height,
        modifier = modifier,
        onClick = onClick,
    )
}

@Composable
private fun KeypadButton(
    label: String,
    contentDesc: String,
    background: Color,
    contentColor: Color,
    borderColor: Color,
    isOperator: Boolean,
    height: Dp,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(4.dp)
    Box(
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(background)
            .border(1.dp, borderColor, shape)
            .semantics { contentDescription = contentDesc }
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = if (isOperator) RhineTextStyles.keypadOperator else RhineTextStyles.keypadDigit,
            color = contentColor,
        )
    }
}

@Composable
private fun KeypadIconButton(
    icon: ImageVector,
    contentDesc: String,
    background: Color,
    contentColor: Color,
    borderColor: Color,
    height: Dp,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(4.dp)
    Box(
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(background)
            .border(1.dp, borderColor, shape)
            .semantics { contentDescription = contentDesc }
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(19.dp),
        )
    }
}
