package com.egobecau.lifeassistant.feature.currency

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.egobecau.lifeassistant.feature.common.ActionButton
import com.egobecau.lifeassistant.feature.common.IconAction
import com.egobecau.lifeassistant.feature.common.Keypad
import com.egobecau.lifeassistant.feature.common.NoticeBanner
import com.egobecau.lifeassistant.feature.common.NumberText
import com.egobecau.lifeassistant.feature.fees.FeeSheet
import com.egobecau.lifeassistant.ui.theme.RhineIcons
import com.egobecau.lifeassistant.ui.theme.RhineTextStyles
import com.egobecau.lifeassistant.ui.theme.RhineTheme
import com.egobecau.lifeassistant.ui.theme.SlabBottomShape

internal const val EXCHANGE_RATE_API_URL = "https://www.exchangerate-api.com"

/** Copies only the plain number, without thousands separators or symbols. */
internal fun extractCopyableAmount(displayAmount: String): String? {
    val trimmed = displayAmount.trim()
    val sign = if (trimmed.startsWith("-") || trimmed.startsWith("−")) "-" else ""
    val digits = trimmed.filter { it.isDigit() || it == '.' }
    return if (digits.any(Char::isDigit)) sign + digits else null
}

internal fun Context.copyToClipboard(label: String, text: String) {
    getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText(label, text))
}

/** The flag repeats the currency name next to it, so screen readers skip it. */
@Composable
private fun Flag(currency: CurrencyItem, show: Boolean, size: TextUnit) {
    if (show && currency.flag.isNotBlank()) {
        Text(currency.flag, Modifier.padding(start = 6.dp).clearAndSetSemantics {}, fontSize = size, maxLines = 1)
    }
}

private fun hasOperator(expression: String) = expression.drop(1).any { it in "+-×÷" }

@Composable
internal fun CurrencyScreen(
    state: CurrencyUiState,
    actions: CurrencyActions,
    editMode: Boolean,
    keypadOpen: Boolean,
    notice: String?,
    onEditMode: (Boolean) -> Unit,
    onAddCurrency: () -> Unit,
    onKeypadOpen: (Boolean) -> Unit,
    onAddToSettlement: () -> Unit,
    onNotice: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showFees by rememberSaveable { mutableStateOf(false) }

    BoxWithConstraints(modifier.fillMaxSize()) {
        val fontScale = LocalDensity.current.fontScale
        val wide = maxWidth >= 600.dp || maxWidth > maxHeight
        val listWidth = if (wide) maxWidth * 0.55f else maxWidth
        val columns = ((listWidth - 40.dp) / (140.dp * fontScale.coerceAtLeast(1f))).toInt().coerceIn(1, 4)
        // Without enough height for a fixed header, the amount scrolls together with the rates.
        val scrollHeader = maxHeight < 560.dp || fontScale > 1.4f
        val keyHeight = when {
            wide -> ((maxHeight - 40.dp) / 5).coerceIn(38.dp, 64.dp)
            maxHeight < 680.dp -> 40.dp
            maxHeight < 780.dp -> 46.dp
            else -> 52.dp
        }

        val listState = key(scrollHeader, editMode) { rememberLazyListState() }
        LaunchedEffect(state.expression, state.base, scrollHeader) {
            // Keep the amount being typed in view.
            if (scrollHeader && !editMode) listState.animateScrollToItem(0)
        }

        val list = @Composable { listModifier: Modifier ->
            Column(listModifier) {
                // Stays behind the status bar icons even when the header scrolls away.
                Spacer(Modifier.fillMaxWidth().background(RhineTheme.colors.slab).statusBarsPadding())
                val header = @Composable {
                    Header(
                        state, actions, editMode, onEditMode, onAddCurrency,
                        onOpenKeypad = { onKeypadOpen(true) },
                        onOpenFees = { showFees = true },
                        onAddToSettlement, onNotice,
                    )
                    Notices(state, notice)
                }
                if (!scrollHeader) header()
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    state = listState,
                    contentPadding = PaddingValues(bottom = 10.dp),
                ) {
                    if (scrollHeader) item(key = "header") { header() }
                    if (editMode) {
                        editRows(state, actions)
                    } else {
                        rateGrid(state, columns, onSelect = {
                            actions.selectBase(it)
                            onKeypadOpen(true)
                        }, onAddCurrency, onNotice)
                    }
                }
                if (!editMode) StatusStrip(state, keypadOpen) { onKeypadOpen(!keypadOpen) }
            }
        }

        if (wide) {
            Row(Modifier.fillMaxSize()) {
                list(Modifier.weight(0.55f).fillMaxHeight())
                if (keypadOpen && !editMode) {
                    Box(
                        // Continues the slab, so the status bar icons stay readable on this side too.
                        modifier = Modifier.weight(0.45f).fillMaxHeight().background(RhineTheme.colors.slab),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        Keypad(keyHeight, onKey = actions::key)
                    }
                }
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                list(Modifier.weight(1f))
                if (keypadOpen && !editMode) Keypad(keyHeight, onKey = actions::key)
            }
        }
    }

    if (showFees) {
        FeeSheet(
            code = state.base,
            currencies = state.rows.filter { it.currency.available }.map { it.currency.code },
            fees = state.fees,
            total = state.totalWithFees,
            issue = state.feeIssue,
            onApply = actions::applyTemplate,
            onUpdate = actions::updateFee,
            onRemove = actions::removeFee,
            onReset = actions::resetFee,
            onDismiss = { showFees = false },
            onAddToSettlement = {
                showFees = false
                onAddToSettlement()
            },
        )
    }
}

@Composable
private fun Header(
    state: CurrencyUiState,
    actions: CurrencyActions,
    editMode: Boolean,
    onEditMode: (Boolean) -> Unit,
    onAddCurrency: () -> Unit,
    onOpenKeypad: () -> Unit,
    onOpenFees: () -> Unit,
    onAddToSettlement: () -> Unit,
    onNotice: (String) -> Unit,
) {
    val colors = RhineTheme.colors
    Column(Modifier.fillMaxWidth().background(colors.slab, SlabBottomShape)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (editMode) "编辑币种" else "汇率换算",
                style = MaterialTheme.typography.titleLarge,
                color = colors.onSlab,
                modifier = Modifier.weight(1f).padding(vertical = 12.dp),
            )
            if (editMode) {
                IconAction(RhineIcons.Add, "添加币种", colors.onSlab, onClick = onAddCurrency)
                IconAction(RhineIcons.Check, "完成编辑", colors.slabAccent) { onEditMode(false) }
            } else {
                IconAction(
                    icon = RhineIcons.Refresh,
                    description = if (state.refreshing) "正在更新汇率" else "刷新汇率",
                    tint = if (state.refreshing) colors.slabAccent else colors.onSlab,
                    iconModifier = Modifier.rotate(if (state.refreshing) refreshAngle() else 0f),
                    enabled = !state.refreshing,
                    onClick = actions::refresh,
                )
                IconAction(RhineIcons.Add, "添加币种", colors.onSlab, onClick = onAddCurrency)
                IconAction(
                    icon = RhineIcons.EditList,
                    description = "编辑排序与删除",
                    tint = colors.onSlab,
                    enabled = state.rows.isNotEmpty(),
                ) { onEditMode(true) }
            }
        }
        if (editMode) {
            Spacer(Modifier.height(16.dp))
            return@Column
        }

        val base = state.rows.find { it.currency.code == state.base }
        if (base == null) {
            Text(
                text = if (state.refreshing) "正在加载汇率…" else "还没有可用的币种",
                style = MaterialTheme.typography.bodyLarge,
                color = colors.onSlabMuted,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
            )
            return@Column
        }
        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 2.dp, bottom = 10.dp)) {
            BaseAmount(state, base, onOpenKeypad, onNotice)
            if (state.fees.isNotEmpty()) FeeSummary(state, onOpenFees)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                SlabAction(RhineIcons.Fee, "额外费用", onOpenFees)
                SlabAction(RhineIcons.Receipt, "加入结算", onAddToSettlement)
            }
        }
    }
}

@Composable
private fun refreshAngle(): Float {
    val angle by rememberInfiniteTransition(label = "refresh").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart),
        label = "angle",
    )
    return angle
}

@Composable
private fun BaseAmount(state: CurrencyUiState, base: CurrencyRow, onOpenKeypad: () -> Unit, onNotice: (String) -> Unit) {
    val colors = RhineTheme.colors
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val currency = base.currency
    val calculating = hasOperator(state.expression)
    val unfinished = base.amount == "—"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                role = Role.Button,
                onClickLabel = "输入金额",
                onLongClickLabel = "复制金额",
                onLongClick = {
                    extractCopyableAmount(base.amount)?.let {
                        context.copyToClipboard(currency.code, it)
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onNotice("已复制 ${currency.code} $it")
                    }
                },
                onClick = onOpenKeypad,
            )
            .semantics { contentDescription = "${currency.name} ${if (unfinished) state.expression else base.amount}" },
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(currency.code, style = RhineTextStyles.slabCode, color = colors.slabAccent)
            Flag(currency, state.showFlags, 18.sp)
            Spacer(Modifier.width(8.dp))
            Text(
                text = currency.name,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSlabMuted,
                maxLines = 1,
                modifier = Modifier.padding(bottom = 2.dp),
            )
            if (calculating && !unfinished) {
                Text(
                    text = state.expression,
                    style = RhineTextStyles.expression,
                    color = colors.onSlabMuted,
                    maxLines = 1,
                    overflow = TextOverflow.StartEllipsis,
                    modifier = Modifier.weight(1f).padding(start = 12.dp, bottom = 1.dp),
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            NumberText(
                text = if (unfinished) state.expression else base.amount,
                style = RhineTextStyles.hero,
                color = colors.onSlab,
                modifier = Modifier.weight(1f, fill = false),
            )
            // The caret shows that the next digit is appended instead of starting over.
            if (!state.overwrite) {
                Spacer(Modifier.width(5.dp))
                Box(Modifier.size(3.dp, 40.dp).background(colors.slabAccent))
            }
        }
    }
}

@Composable
private fun FeeSummary(state: CurrencyUiState, onOpenFees: () -> Unit) {
    val colors = RhineTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 40.dp)
            .clickable(role = Role.Button, onClickLabel = "查看费用", onClick = onOpenFees),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (state.totalWithFees != null) {
            Text("含费用", style = MaterialTheme.typography.bodyMedium, color = colors.onSlabMuted)
            Spacer(Modifier.width(8.dp))
            NumberText(state.totalWithFees, RhineTextStyles.rowAmount, colors.onSlab, Modifier.weight(1f, fill = false))
            Spacer(Modifier.width(6.dp))
            Text(state.base, style = RhineTextStyles.meta, color = colors.onSlabMuted)
        } else {
            Text(
                text = state.feeIssue ?: "费用还没填完",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.slabAccent,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SlabAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    val colors = RhineTheme.colors
    Row(
        modifier = Modifier.heightIn(min = 46.dp).clickable(role = Role.Button, onClick = onClick).padding(end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = colors.slabAccent, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp), color = colors.onSlab)
    }
}

@Composable
private fun Notices(state: CurrencyUiState, notice: String?) {
    val colors = RhineTheme.colors
    state.error?.let { NoticeBanner(it, colors.danger, colors.dangerBg) }
    state.refreshMessage?.let { NoticeBanner(it, colors.warning, colors.warningBg) }
    notice?.let { NoticeBanner(it, colors.success, colors.successBg) }
}

private fun LazyListScope.rateGrid(
    state: CurrencyUiState,
    columns: Int,
    onSelect: (String) -> Unit,
    onAddCurrency: () -> Unit,
    onNotice: (String) -> Unit,
) {
    val others = state.rows.filter { it.currency.code != state.base }
    if (others.isEmpty()) {
        item(key = "empty") {
            Column(Modifier.padding(20.dp)) {
                ActionButton("添加币种", icon = RhineIcons.Add, onClick = onAddCurrency)
            }
        }
        return
    }
    item(key = "grid-top") { Spacer(Modifier.height(12.dp)) }
    val rows = others.chunked(columns)
    items(rows.size, key = { rows[it].first().currency.code }) { index ->
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            rows[index].forEachIndexed { column, row ->
                RateCell(row, state.showFlags, index == 0, column == 0, { onSelect(row.currency.code) }, onNotice, Modifier.weight(1f))
            }
            val spare = columns - rows[index].size
            if (spare > 0) Spacer(Modifier.weight(spare.toFloat()))
        }
    }
}

@Composable
private fun RateCell(
    row: CurrencyRow,
    showFlag: Boolean,
    top: Boolean,
    left: Boolean,
    onSelect: () -> Unit,
    onNotice: (String) -> Unit,
    modifier: Modifier,
) {
    val colors = RhineTheme.colors
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val currency = row.currency
    val line = colors.border
    Column(
        modifier = modifier
            .background(colors.surface)
            .drawBehind {
                val width = 1.dp.toPx()
                val half = width / 2
                drawLine(line, Offset(0f, size.height - half), Offset(size.width, size.height - half), width)
                drawLine(line, Offset(size.width - half, 0f), Offset(size.width - half, size.height), width)
                if (top) drawLine(line, Offset(0f, half), Offset(size.width, half), width)
                if (left) drawLine(line, Offset(half, 0f), Offset(half, size.height), width)
            }
            .combinedClickable(
                enabled = currency.available,
                role = Role.Button,
                onClickLabel = "设为输入币种",
                onLongClickLabel = "复制金额",
                onLongClick = {
                    extractCopyableAmount(row.amount)?.let {
                        context.copyToClipboard(currency.code, it)
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onNotice("已复制 ${currency.code} $it")
                    }
                },
                onClick = onSelect,
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(currency.code, style = RhineTextStyles.currencyCode, color = colors.textPrimary, maxLines = 1)
            Flag(currency, showFlag, 15.sp)
            Text(
                text = currency.name,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f).padding(start = 8.dp),
            )
        }
        NumberText(
            text = if (currency.available) row.amount else "—",
            style = RhineTextStyles.cellAmount,
            color = if (currency.available) colors.textPrimary else colors.textMuted,
        )
        Text(
            text = if (currency.available) row.unitRate else "暂无汇率",
            style = RhineTextStyles.meta,
            color = if (currency.available) colors.textSecondary else colors.warning,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun LazyListScope.editRows(state: CurrencyUiState, actions: CurrencyActions) {
    val available = state.rows.count { it.currency.available }
    itemsIndexed(state.rows, key = { _, row -> row.currency.code }) { index, row ->
        val colors = RhineTheme.colors
        val code = row.currency.code
        Column(Modifier.animateItem().padding(horizontal = 20.dp)) {
            Row(Modifier.heightIn(min = 60.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(code, style = RhineTextStyles.slabCode, color = colors.textPrimary)
                        Flag(row.currency, state.showFlags, 18.sp)
                    }
                    Text(row.currency.name, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                }
                IconAction(RhineIcons.ChevronUp, "上移 $code", colors.textPrimary, enabled = index > 0) {
                    actions.move(code, -1)
                }
                IconAction(RhineIcons.ChevronDown, "下移 $code", colors.textPrimary, enabled = index < state.rows.lastIndex) {
                    actions.move(code, 1)
                }
                IconAction(
                    icon = RhineIcons.Delete,
                    description = "删除 $code",
                    tint = colors.danger,
                    enabled = state.rows.size > 1 && (!row.currency.available || available > 1),
                ) { actions.remove(code) }
            }
            HorizontalDivider(thickness = 1.dp, color = colors.border)
        }
    }
}

@Composable
private fun StatusStrip(state: CurrencyUiState, keypadOpen: Boolean, onToggleKeypad: () -> Unit) {
    val colors = RhineTheme.colors
    val uriHandler = LocalUriHandler.current
    val status = when {
        state.refreshing -> "正在更新"
        !state.attribution -> state.source
        state.cached -> "缓存汇率"
        else -> "参考汇率"
    }
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        FlowRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.SpaceBetween,
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "$status ${state.date}".trim(),
                style = RhineTextStyles.meta,
                color = if (state.cached || state.source.contains("内置")) colors.warning else colors.textSecondary,
                modifier = Modifier.padding(end = 10.dp),
            )
            if (state.attribution) {
                Text(
                    text = "Rates By Exchange Rate API",
                    style = RhineTextStyles.meta.copy(textDecoration = TextDecoration.Underline),
                    color = colors.textSecondary,
                    modifier = Modifier
                        .clickable(role = Role.Button) { runCatching { uriHandler.openUri(EXCHANGE_RATE_API_URL) } }
                        .padding(vertical = 6.dp),
                )
            }
        }
        IconAction(
            icon = if (keypadOpen) RhineIcons.ChevronDown else RhineIcons.Keyboard,
            description = if (keypadOpen) "收起键盘" else "展开键盘",
            tint = if (keypadOpen) colors.textSecondary else colors.accentText,
            onClick = onToggleKeypad,
        )
    }
}
