package com.egobecau.lifeassistant.feature.currency

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.egobecau.lifeassistant.ui.theme.RhineIcons
import com.egobecau.lifeassistant.ui.theme.RhineTextStyles
import com.egobecau.lifeassistant.ui.theme.RhineTheme

internal const val EXCHANGE_RATE_API_URL = "https://www.exchangerate-api.com"

private val EXPRESSION_OPERATOR_REGEX = Regex("[+\\-×÷*/]")

/**
 * Strips display formatting (thousands separators, spaces, currency symbols)
 * so long-press copies only the clean numeric value.
 */
internal fun extractCopyableAmount(displayAmount: String): String? {
    val trimmed = displayAmount.trim()
    if (trimmed.isEmpty() || trimmed == "—" || trimmed == "-") return null
    val cleaned = buildString {
        for ((index, ch) in trimmed.withIndex()) {
            when {
                ch.isDigit() || ch == '.' -> append(ch)
                ch == '-' && index == 0 -> append(ch)
            }
        }
    }
    return cleaned.takeIf { it.isNotEmpty() && it != "-" && it != "." }
}

private fun hasActiveOperator(expression: String): Boolean {
    if (expression.length <= 1) return false
    return EXPRESSION_OPERATOR_REGEX.containsMatchIn(expression.drop(1))
}

@Composable
internal fun CurrencyScreen(
    state: CurrencyUiState,
    actions: CurrencyActions,
    editMode: Boolean,
    keyboardExpanded: Boolean,
    copyNotice: String?,
    onToggleEditMode: () -> Unit,
    onOpenAddDialog: () -> Unit,
    onSetKeyboardExpanded: (Boolean) -> Unit,
    onCopied: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 600.dp || maxWidth > maxHeight
        val isShortPortrait = !isWide && maxHeight < 720.dp
        val isShortLandscape = maxHeight < 420.dp
        val portraitRowHeight = ((maxHeight - 430.dp) / 5).coerceIn(56.dp, 72.dp)

        if (isWide) {
            Row(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .weight(1.15f)
                        .fillMaxHeight(),
                ) {
                    CurrencyTopBar(
                        state = state,
                        editMode = editMode,
                        onRefresh = actions::refresh,
                        onOpenAdd = onOpenAddDialog,
                        onToggleEdit = onToggleEditMode,
                    )
                    CurrencyMetaStrip(state = state)
                    CurrencyNoticeBanners(
                        error = state.error,
                        refreshMessage = state.refreshMessage,
                        copyNotice = copyNotice,
                    )
                    CurrencyListContent(
                        state = state,
                        actions = actions,
                        editMode = editMode,
                        rowHeight = 54.dp,
                        keyboardExpanded = keyboardExpanded,
                        onSelectBase = { code ->
                            actions.selectBase(code)
                            if (!keyboardExpanded) onSetKeyboardExpanded(true)
                        },
                        onCopied = onCopied,
                        onOpenAdd = onOpenAddDialog,
                        modifier = Modifier.weight(1f),
                    )
                    if (!editMode && !keyboardExpanded) {
                        CollapsedKeypadBar(
                            baseCode = state.base,
                            expression = state.expression,
                            onExpand = { onSetKeyboardExpanded(true) },
                        )
                    }
                }

                if (!editMode && keyboardExpanded) {
                    VerticalDivider(thickness = 1.dp, color = RhineTheme.colors.border)
                    Box(
                        modifier = Modifier
                            .weight(0.85f)
                            .fillMaxHeight()
                            .background(RhineTheme.colors.canvas),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        CurrencyKeypad(
                            baseCode = state.base,
                            expression = state.expression,
                            compact = isShortLandscape,
                            showCollapseBar = true,
                            onKey = actions::key,
                            onCollapse = { onSetKeyboardExpanded(false) },
                        )
                    }
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                CurrencyTopBar(
                    state = state,
                    editMode = editMode,
                    onRefresh = actions::refresh,
                    onOpenAdd = onOpenAddDialog,
                    onToggleEdit = onToggleEditMode,
                )
                CurrencyMetaStrip(state = state)
                CurrencyNoticeBanners(
                    error = state.error,
                    refreshMessage = state.refreshMessage,
                    copyNotice = copyNotice,
                )
                CurrencyListContent(
                    state = state,
                    actions = actions,
                    editMode = editMode,
                    rowHeight = portraitRowHeight,
                    keyboardExpanded = keyboardExpanded,
                    onSelectBase = { code ->
                        actions.selectBase(code)
                        if (!keyboardExpanded) onSetKeyboardExpanded(true)
                    },
                    onCopied = onCopied,
                    onOpenAdd = onOpenAddDialog,
                    modifier = Modifier.weight(1f),
                )
                if (!editMode) {
                    if (keyboardExpanded) {
                        CurrencyKeypad(
                            baseCode = state.base,
                            expression = state.expression,
                            compact = isShortPortrait,
                            showCollapseBar = true,
                            onKey = actions::key,
                            onCollapse = { onSetKeyboardExpanded(false) },
                        )
                    } else {
                        CollapsedKeypadBar(
                            baseCode = state.base,
                            expression = state.expression,
                            onExpand = { onSetKeyboardExpanded(true) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CurrencyTopBar(
    state: CurrencyUiState,
    editMode: Boolean,
    onRefresh: () -> Unit,
    onOpenAdd: () -> Unit,
    onToggleEdit: () -> Unit,
) {
    val colors = RhineTheme.colors
    val statusDotColor = when {
        state.refreshing -> colors.accent
        state.error != null -> colors.danger
        state.cached || state.source.contains("内置") || state.refreshMessage != null -> colors.warning
        state.source.isNotBlank() -> colors.success
        else -> colors.textMuted
    }

    val spin = if (state.refreshing) {
        val transition = rememberInfiniteTransition(label = "refresh-spin")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "refresh-angle",
        ).value
    } else {
        0f
    }

    Column(modifier = Modifier.fillMaxWidth().background(colors.surface)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(statusDotColor),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (editMode) "编辑币种列表" else "汇率换算",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )

            if (!editMode) {
                TopBarIconButton(
                    icon = RhineIcons.Refresh,
                    contentDesc = "刷新汇率",
                    enabled = !state.refreshing,
                    tint = if (state.refreshing) colors.accent else colors.textSecondary,
                    iconModifier = Modifier.rotate(spin),
                    onClick = onRefresh,
                )
                Spacer(modifier = Modifier.width(6.dp))
                TopBarIconButton(
                    icon = RhineIcons.Add,
                    contentDesc = "添加币种",
                    enabled = true,
                    tint = colors.textPrimary,
                    onClick = onOpenAdd,
                )
                Spacer(modifier = Modifier.width(6.dp))
                TopBarIconButton(
                    icon = RhineIcons.EditList,
                    contentDesc = "编辑排序与删除",
                    enabled = state.rows.isNotEmpty(),
                    tint = colors.textPrimary,
                    onClick = onToggleEdit,
                )
            } else {
                val doneShape = RoundedCornerShape(4.dp)
                Row(
                    modifier = Modifier
                        .clip(doneShape)
                        .background(colors.primaryAction)
                        .clickable(role = Role.Button, onClick = onToggleEdit)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = RhineIcons.Check,
                        contentDescription = null,
                        tint = colors.onPrimaryAction,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "完成",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.onPrimaryAction,
                    )
                }
            }
        }
        HorizontalDivider(thickness = 1.dp, color = colors.borderSubtle)
    }
}

@Composable
private fun TopBarIconButton(
    icon: ImageVector,
    contentDesc: String,
    enabled: Boolean,
    tint: Color,
    iconModifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = RhineTheme.colors
    val shape = RoundedCornerShape(4.dp)
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(shape)
            .background(colors.canvas)
            .border(1.dp, colors.borderSubtle, shape)
            .alpha(if (enabled) 1f else 0.45f)
            .semantics { contentDescription = contentDesc }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = iconModifier.size(17.dp),
        )
    }
}

@Composable
private fun CurrencyMetaStrip(state: CurrencyUiState) {
    val colors = RhineTheme.colors
    val uriHandler = LocalUriHandler.current
    val status = when {
        state.refreshing -> "正在更新"
        !state.attribution -> state.source
        state.cached -> "缓存汇率"
        else -> "参考汇率"
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.canvas),
    ) {
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = listOf(status, state.date).filter { it.isNotBlank() }.joinToString(" · "),
                modifier = Modifier.padding(end = 8.dp),
                style = RhineTextStyles.meta,
                color = colors.textMuted,
            )
            if (state.attribution) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(3.dp))
                        .clickable(role = Role.Button) {
                            runCatching { uriHandler.openUri(EXCHANGE_RATE_API_URL) }
                        }
                        .padding(horizontal = 2.dp, vertical = 1.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Rates By Exchange Rate API",
                        style = RhineTextStyles.meta.copy(
                            fontSize = 10.sp,
                            textDecoration = TextDecoration.Underline,
                        ),
                        color = colors.info,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Icon(
                        imageVector = RhineIcons.ExternalLink,
                        contentDescription = "打开 Exchange Rate API",
                        tint = colors.info,
                        modifier = Modifier.size(11.dp),
                    )
                }
            }
        }
        HorizontalDivider(thickness = 1.dp, color = colors.borderSubtle)
    }
}

@Composable
private fun CurrencyNoticeBanners(
    error: String?,
    refreshMessage: String?,
    copyNotice: String?,
) {
    val colors = RhineTheme.colors
    if (!error.isNullOrBlank()) {
        NoticeBanner(text = error, foreground = colors.danger, background = colors.dangerBg)
    }
    if (!refreshMessage.isNullOrBlank()) {
        NoticeBanner(text = refreshMessage, foreground = colors.warning, background = colors.warningBg)
    }
    if (!copyNotice.isNullOrBlank()) {
        NoticeBanner(text = copyNotice, foreground = colors.success, background = colors.successBg)
    }
}

@Composable
private fun NoticeBanner(
    text: String,
    foreground: Color,
    background: Color,
) {
    Column(modifier = Modifier.fillMaxWidth().background(background)) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = foreground,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
        )
        HorizontalDivider(thickness = 1.dp, color = foreground.copy(alpha = 0.22f))
    }
}

@Composable
private fun CurrencyListContent(
    state: CurrencyUiState,
    actions: CurrencyActions,
    editMode: Boolean,
    rowHeight: Dp,
    keyboardExpanded: Boolean,
    onSelectBase: (String) -> Unit,
    onCopied: (String) -> Unit,
    onOpenAdd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RhineTheme.colors
    if (state.rows.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = if (state.refreshing) "正在加载汇率数据…" else "暂无已选币种",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textSecondary,
                )
                val btnShape = RoundedCornerShape(4.dp)
                Row(
                    modifier = Modifier
                        .clip(btnShape)
                        .background(colors.primaryAction)
                        .clickable(role = Role.Button, onClick = onOpenAdd)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = RhineIcons.Add,
                        contentDescription = null,
                        tint = colors.onPrimaryAction,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "添加币种",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.onPrimaryAction,
                    )
                }
            }
        }
        return
    }

    val availableCount = state.rows.count { it.currency.available }
    val listState = rememberLazyListState()
    LaunchedEffect(state.base, keyboardExpanded, editMode) {
        if (!keyboardExpanded || editMode) return@LaunchedEffect
        val index = state.rows.indexOfFirst { it.currency.code == state.base }
        val layout = listState.layoutInfo
        val selected = layout.visibleItemsInfo.firstOrNull { it.index == index }
        if (index >= 0 && (selected == null || selected.offset < 0 ||
                selected.offset + selected.size > layout.viewportEndOffset)) {
            listState.scrollToItem(index)
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(vertical = 4.dp),
    ) {
        itemsIndexed(
            items = state.rows,
            key = { _, row -> row.currency.code },
        ) { index, row ->
            val isBase = row.currency.code == state.base
            val canDelete = state.rows.size > 1 && (!row.currency.available || availableCount > 1)
            CurrencyRowItem(
                row = row,
                isBase = isBase,
                expression = state.expression,
                overwrite = state.overwrite,
                editMode = editMode,
                rowHeight = rowHeight,
                canMoveUp = index > 0,
                canMoveDown = index < state.rows.lastIndex,
                canDelete = canDelete,
                onSelect = { onSelectBase(row.currency.code) },
                onMoveUp = { actions.move(row.currency.code, -1) },
                onMoveDown = { actions.move(row.currency.code, 1) },
                onRemove = { actions.remove(row.currency.code) },
                onCopied = onCopied,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CurrencyRowItem(
    row: CurrencyRow,
    isBase: Boolean,
    expression: String,
    overwrite: Boolean,
    editMode: Boolean,
    rowHeight: Dp,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    canDelete: Boolean,
    onSelect: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit,
    onCopied: (String) -> Unit,
) {
    val colors = RhineTheme.colors
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val available = row.currency.available
    val interactive = !editMode && available

    val rowBg = when {
        isBase && available -> colors.surface
        else -> colors.canvas
    }
    val showExpression = isBase && available && hasActiveOperator(expression)

    val rowDescription = buildString {
        append("${row.currency.code} ${row.currency.name}")
        if (!available) {
            append(" 暂无汇率")
        } else {
            append(" ${row.amount}")
            if (isBase) append(" 当前基准币种")
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 2.dp),
    ) {
        val cardShape = RoundedCornerShape(6.dp)
        val borderColor = when {
            isBase && available -> colors.accent.copy(alpha = 0.65f)
            else -> colors.borderSubtle
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .heightIn(min = rowHeight)
                .clip(cardShape)
                .background(rowBg)
                .border(1.dp, borderColor, cardShape)
                .alpha(if (available || editMode) 1f else 0.52f)
                .semantics { contentDescription = rowDescription }
                .then(
                    if (interactive) {
                        Modifier.combinedClickable(
                            role = Role.Button,
                            onClick = onSelect,
                            onLongClick = {
                                val clean = extractCopyableAmount(row.amount)
                                if (clean != null) {
                                    val cm = context.getSystemService(ClipboardManager::class.java)
                                    cm?.setPrimaryClip(
                                        ClipData.newPlainText(row.currency.code, clean),
                                    )
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onCopied("已复制 ${row.currency.code} $clean")
                                }
                            },
                        )
                    } else {
                        Modifier
                    },
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Signature 3dp terracotta left accent bar for the active base currency
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight()
                    .background(if (isBase && available) colors.accent else Color.Transparent),
            )

            val symbol = row.currency.symbol
            val amountText = if (symbol.isNotBlank() && row.amount != "—") {
                "$symbol ${row.amount}"
            } else row.amount
            val stacked = !editMode && available && amountText.length > 16
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 10.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
                horizontalAlignment = Alignment.End,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Flag + Code + Chinese Name + Unit Rate
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (row.currency.flag.isNotBlank()) {
                                Text(
                                    text = row.currency.flag,
                                    fontSize = 16.sp,
                                    maxLines = 1,
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Text(
                                text = row.currency.code,
                                style = RhineTextStyles.currencyCode,
                                color = if (isBase && available) colors.accent else colors.textPrimary,
                                maxLines = 1,
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = row.currency.name,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (!editMode) {
                            Spacer(modifier = Modifier.height(2.dp))
                            val subtitle = when {
                                !available -> "当前数据源无此币种"
                                row.unitRate.isNotBlank() -> row.unitRate
                                isBase -> "基准币种"
                                else -> ""
                            }
                            if (subtitle.isNotBlank()) {
                                Text(
                                    text = subtitle,
                                    style = RhineTextStyles.unitRate,
                                    color = if (!available) colors.warning else colors.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    if (editMode) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            EditRowIconButton(
                                icon = RhineIcons.ChevronUp,
                                contentDesc = "上移 ${row.currency.code}",
                                enabled = canMoveUp,
                                tint = colors.textPrimary,
                                onClick = onMoveUp,
                            )
                            EditRowIconButton(
                                icon = RhineIcons.ChevronDown,
                                contentDesc = "下移 ${row.currency.code}",
                                enabled = canMoveDown,
                                tint = colors.textPrimary,
                                onClick = onMoveDown,
                            )
                            EditRowIconButton(
                                icon = RhineIcons.Delete,
                                contentDesc = "删除 ${row.currency.code}",
                                enabled = canDelete,
                                tint = colors.danger,
                                onClick = onRemove,
                            )
                        }
                    } else if (!available) {
                        Text(
                            text = "暂无汇率",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textMuted,
                            maxLines = 1,
                        )
                    } else if (!stacked) {
                        AmountLabel(amountText, isBase, overwrite, if (showExpression) expression else null)
                    }
                }
                if (stacked) {
                    AmountLabel(amountText, isBase, overwrite, if (showExpression) expression else null)
                }
            }
        }
    }
}

@Composable
private fun AmountLabel(
    amount: String,
    isBase: Boolean,
    overwrite: Boolean,
    expression: String?,
) {
    val colors = RhineTheme.colors
    val highlighted = isBase && overwrite
    val normalStyle = if (isBase) RhineTextStyles.amountActive else RhineTextStyles.amountSecondary
    val amountStyle = when {
        amount.length > 34 -> normalStyle.copy(fontSize = 13.sp)
        amount.length > 12 -> normalStyle.copy(fontSize = if (isBase) 16.sp else 15.sp)
        else -> normalStyle
    }
    Column(horizontalAlignment = Alignment.End) {
        if (expression != null) {
            Text(
                text = expression,
                modifier = Modifier.widthIn(max = 170.dp),
                style = RhineTextStyles.expression,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.StartEllipsis,
            )
        }
        val background = if (highlighted) {
            Modifier.clip(RoundedCornerShape(4.dp))
                .background(colors.accentSoft)
                .padding(horizontal = 6.dp, vertical = 1.dp)
        } else Modifier
        Column(modifier = background, horizontalAlignment = Alignment.End) {
            Text(
                text = amount,
                style = amountStyle,
                color = colors.textPrimary,
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                maxLines = 1,
                softWrap = false,
            )
            if (highlighted) {
                Box(modifier = Modifier.width(44.dp).height(1.5.dp).background(colors.accent))
            }
        }
    }
}

@Composable
private fun EditRowIconButton(
    icon: ImageVector,
    contentDesc: String,
    enabled: Boolean,
    tint: Color,
    onClick: () -> Unit,
) {
    val colors = RhineTheme.colors
    val shape = RoundedCornerShape(4.dp)
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.border, shape)
            .alpha(if (enabled) 1f else 0.3f)
            .semantics { contentDescription = contentDesc }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(16.dp),
        )
    }
}
