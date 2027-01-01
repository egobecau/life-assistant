package com.egobecau.lifeassistant.feature.currency

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.egobecau.lifeassistant.ui.theme.RhineIcons
import com.egobecau.lifeassistant.ui.theme.RhineTextStyles
import com.egobecau.lifeassistant.ui.theme.RhineTheme

private val CURRENCY_ALIASES: Map<String, String> = mapOf(
    "CNY" to "人民币 rmb 块 元",
    "USD" to "美金 美元 刀",
    "JPY" to "日币 日元 樱花币",
    "EUR" to "欧元 欧币",
    "HKD" to "港币 港元",
    "GBP" to "英镑 镑",
    "KRW" to "韩币 韩元",
    "TWD" to "台币 新台币",
    "AUD" to "澳币 澳元",
    "CAD" to "加币 加元",
    "SGD" to "新币 坡币 新加坡元",
    "CHF" to "瑞郎 瑞士法郎",
    "THB" to "泰铢 铢",
    "MYR" to "马币 马来西亚林吉特 林吉特",
    "NZD" to "纽币 新西兰元",
    "MOP" to "澳门元 澳门币 葡币",
)

private fun matchesCurrencyQuery(item: CurrencyItem, query: String): Boolean {
    if (query.isBlank()) return true
    val q = query.trim().lowercase()
    if (item.code.lowercase().contains(q)) return true
    if (item.name.lowercase().contains(q)) return true
    if (item.symbol.lowercase().contains(q)) return true
    val aliases = CURRENCY_ALIASES[item.code.uppercase()].orEmpty()
    return aliases.lowercase().contains(q)
}

@Composable
internal fun AddCurrencyDialog(
    catalog: List<CurrencyItem>,
    existingCodes: Set<String>,
    onAdd: (String) -> Unit,
    onDismiss: () -> Unit,
    title: String = "添加币种",
    preferred: List<String>? = null, // Picks one currency instead of adding: these come first.
) {
    val colors = RhineTheme.colors
    var query by rememberSaveable { mutableStateOf("") }

    val filtered = remember(catalog, existingCodes, preferred, query) {
        catalog
            .filter { matchesCurrencyQuery(it, query) }
            .sortedWith(
                compareBy<CurrencyItem> { !it.available }
                    .thenBy { existingCodes.contains(it.code) }
                    .thenBy { item -> preferred.orEmpty().indexOf(item.code).let { if (it < 0) Int.MAX_VALUE else it } },
            )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        val dialogShape = RectangleShape
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.80f)
                .clip(dialogShape)
                .background(colors.canvas)
                .border(1.dp, colors.border, dialogShape),
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surface)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    modifier = Modifier.weight(1f),
                )
                val closeShape = RectangleShape
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(closeShape)
                        .background(colors.canvas)
                        .border(1.dp, colors.borderSubtle, closeShape)
                        .semantics { contentDescription = "关闭" }
                        .clickable(role = Role.Button, onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = RhineIcons.Close,
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            HorizontalDivider(thickness = 1.dp, color = colors.borderSubtle)

            // Search bar
            val inputShape = RectangleShape
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .clip(inputShape)
                    .background(colors.surface)
                    .border(1.dp, colors.border, inputShape)
                    .padding(horizontal = 10.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = RhineIcons.Search,
                    contentDescription = null,
                    tint = colors.textMuted,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            text = "搜索代码、中文名或简称（如 USD / 美金）",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                        cursorBrush = SolidColor(colors.accent),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (query.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = RhineIcons.Close,
                        contentDescription = "清除搜索",
                        tint = colors.textMuted,
                        modifier = Modifier
                            .size(16.dp)
                            .clickable(role = Role.Button) { query = "" },
                    )
                }
            }
            HorizontalDivider(thickness = 1.dp, color = colors.borderSubtle)

            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (catalog.isEmpty()) "暂无可选币种" else "未找到匹配「$query」的币种",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textMuted,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 4.dp),
                ) {
                    items(items = filtered, key = { it.code }) { item ->
                        val alreadyAdded = existingCodes.contains(item.code)
                        val canAdd = item.available && !alreadyAdded
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(if (item.available) 1f else 0.5f)
                                .clickable(enabled = canAdd, role = Role.Button) {
                                    onAdd(item.code)
                                    onDismiss()
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (item.flag.isNotBlank()) {
                                Text(
                                    text = item.flag,
                                    fontSize = 17.sp,
                                    maxLines = 1,
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = item.code,
                                        style = RhineTextStyles.currencyCode,
                                        color = colors.textPrimary,
                                    )
                                    if (item.symbol.isNotBlank()) {
                                        Text(
                                            text = item.symbol,
                                            style = RhineTextStyles.meta,
                                            color = colors.textMuted,
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(1.dp))
                                Text(
                                    text = if (item.available) item.name else "${item.name} · 当前数据源暂无报价",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (item.available) colors.textSecondary else colors.warning,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            when {
                                alreadyAdded -> {
                                    StatusTag(
                                        label = "已添加",
                                        fg = colors.textMuted,
                                        bg = colors.inset,
                                    )
                                }
                                !item.available -> {
                                    StatusTag(
                                        label = "暂无汇率",
                                        fg = colors.warning,
                                        bg = colors.warningBg,
                                    )
                                }
                                preferred == null -> {
                                    Icon(
                                        imageVector = RhineIcons.Add,
                                        contentDescription = "添加 ${item.code}",
                                        tint = colors.accentText,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = colors.borderSubtle,
                            modifier = Modifier.padding(horizontal = 14.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusTag(
    label: String,
    fg: androidx.compose.ui.graphics.Color,
    bg: androidx.compose.ui.graphics.Color,
) {
    val shape = RectangleShape
    Box(
        modifier = Modifier
            .clip(shape)
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
        )
    }
}
