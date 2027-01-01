package com.egobecau.lifeassistant.feature.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.egobecau.lifeassistant.ui.theme.RhineIcons
import com.egobecau.lifeassistant.ui.theme.RhineTextStyles
import com.egobecau.lifeassistant.ui.theme.RhineTheme

private val spokenKeys = mapOf(
    "C" to "清空", "⌫" to "退格", "÷" to "除以", "×" to "乘以", "-" to "减", "+" to "加", "=" to "等于", "." to "小数点",
)

/** Flat calculator pad. Its height is five keys plus four 1dp lines. */
@Composable
internal fun Keypad(keyHeight: Dp, modifier: Modifier = Modifier, onKey: (String) -> Unit) {
    val colors = RhineTheme.colors
    val haptic = LocalHapticFeedback.current
    BoxWithConstraints(modifier.fillMaxWidth().background(colors.border).padding(top = 1.dp)) {
        val unit = (maxWidth - 3.dp) / 4

        @Composable
        fun Key(key: String, width: Dp = unit, height: Dp = keyHeight) {
            val digit = key[0].isDigit() || key == "."
            val content = when {
                digit -> colors.textPrimary
                key == "=" -> colors.onAccent
                else -> colors.accentText
            }
            Box(
                modifier = Modifier
                    .size(width, height)
                    .background(if (digit) colors.surface else if (key == "=") colors.accent else colors.keyOperator)
                    .semantics { contentDescription = spokenKeys[key] ?: key }
                    .clickable(role = Role.Button) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onKey(key)
                    },
                contentAlignment = Alignment.Center,
            ) {
                if (key == "⌫") {
                    Icon(RhineIcons.Backspace, contentDescription = null, tint = content, modifier = Modifier.size(20.dp))
                } else {
                    Text(
                        text = if (key == "-") "−" else key,
                        style = RhineTextStyles.keypad.copy(
                            // Barlow draws the operators small next to its digits.
                            fontSize = limitedSp(RhineTextStyles.keypad.fontSize) * if (digit || key == "C") 1f else 1.3f,
                        ),
                        color = content,
                        maxLines = 1,
                    )
                }
            }
        }

        val line = Arrangement.spacedBy(1.dp)
        Column(verticalArrangement = line) {
            for (row in listOf(listOf("C", "⌫", "÷", "×"), listOf("7", "8", "9", "-"), listOf("4", "5", "6", "+"))) {
                Row(horizontalArrangement = line) { row.forEach { Key(it) } }
            }
            Row(horizontalArrangement = line) {
                Column(verticalArrangement = line) {
                    Row(horizontalArrangement = line) { listOf("1", "2", "3").forEach { Key(it) } }
                    Row(horizontalArrangement = line) {
                        Key("0", width = unit * 2 + 1.dp)
                        Key(".")
                    }
                }
                Key("=", height = keyHeight * 2 + 1.dp)
            }
        }
    }
}
