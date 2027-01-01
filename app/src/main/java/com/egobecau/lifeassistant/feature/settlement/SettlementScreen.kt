package com.egobecau.lifeassistant.feature.settlement

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.egobecau.lifeassistant.core.settlement.FeeEffect
import com.egobecau.lifeassistant.core.settlement.SavedSettlementUi
import com.egobecau.lifeassistant.core.settlement.SettlementActions
import com.egobecau.lifeassistant.core.settlement.SettlementItemUi
import com.egobecau.lifeassistant.core.settlement.SettlementUiState
import com.egobecau.lifeassistant.feature.common.ActionButton
import com.egobecau.lifeassistant.feature.common.Composition
import com.egobecau.lifeassistant.feature.common.IconAction
import com.egobecau.lifeassistant.feature.common.InputField
import com.egobecau.lifeassistant.feature.common.Keypad
import com.egobecau.lifeassistant.feature.common.NoticeBanner
import com.egobecau.lifeassistant.feature.common.NumberText
import com.egobecau.lifeassistant.feature.common.RhineDialog
import com.egobecau.lifeassistant.feature.common.Share
import com.egobecau.lifeassistant.feature.currency.AddCurrencyDialog
import com.egobecau.lifeassistant.feature.currency.CurrencyItem
import com.egobecau.lifeassistant.feature.currency.copyToClipboard
import com.egobecau.lifeassistant.feature.fees.FeeSheet
import com.egobecau.lifeassistant.ui.theme.RhineIcons
import com.egobecau.lifeassistant.ui.theme.RhineTextStyles
import com.egobecau.lifeassistant.ui.theme.RhineTheme
import com.egobecau.lifeassistant.ui.theme.SlabTopShape
import kotlin.math.roundToInt

private enum class Panel { FEES, NOTE, RATE, ITEM_CURRENCY, TARGET, SAVE, SAVED, NEW }

@Composable
internal fun SettlementScreen(
    state: SettlementUiState,
    actions: SettlementActions,
    catalog: List<CurrencyItem>,
    currencies: List<String>,
    notice: String?,
    onNotice: (String) -> Unit,
    onRefreshRates: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RhineTheme.colors
    var editing by rememberSaveable { mutableStateOf(false) }
    var panel by rememberSaveable { mutableStateOf<Panel?>(null) }
    val selected = state.items.find { it.id == state.selectedId }
    val keypadOpen = editing && selected != null
    val listState = rememberLazyListState()

    BackHandler(enabled = keypadOpen) { editing = false }
    LaunchedEffect(state.selectedId, keypadOpen) {
        val index = state.items.indexOfFirst { it.id == state.selectedId }
        if (keypadOpen && index >= 0) listState.animateScrollToItem(index)
    }

    fun addItem() {
        val code = selected?.currency?.code ?: state.items.lastOrNull()?.currency?.code ?: currencies.firstOrNull() ?: "CNY"
        actions.addItem(code)
        editing = true
    }

    BoxWithConstraints(modifier.fillMaxSize().background(colors.canvas).statusBarsPadding()) {
        val wide = maxWidth >= 600.dp || maxWidth > maxHeight
        val short = maxHeight < 560.dp
        val keyHeight = when {
            wide -> ((maxHeight - 130.dp) / 5).coerceIn(36.dp, 60.dp)
            maxHeight < 640.dp -> 38.dp
            else -> 44.dp
        }
        val list = @Composable { listModifier: Modifier ->
            Column(listModifier) {
                TopBar(state, actions, onNotice, onRefreshRates) { panel = it }
                state.message?.let { NoticeBanner(it, colors.warning, colors.warningBg) }
                notice?.let { NoticeBanner(it, colors.success, colors.successBg) }
                LazyColumn(Modifier.weight(1f).fillMaxWidth(), listState, contentPadding = PaddingValues(bottom = 16.dp)) {
                    itemsIndexed(state.items, key = { _, item -> item.id }) { index, item ->
                        ItemRow(
                            number = index + 1,
                            item = item,
                            target = state.target.code,
                            editing = keypadOpen && item.id == state.selectedId,
                            expression = state.expression,
                            onSelect = {
                                actions.selectItem(item.id)
                                editing = true
                            },
                            onPanel = { panel = it },
                            onRemove = { actions.removeItem(item.id) },
                        )
                    }
                    item(key = "add") {
                        Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                            if (state.items.isEmpty()) {
                                Text(
                                    text = "把不同币种的花费逐笔记下来，合成一个总价。也可以在汇率页点「加入结算」。",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colors.textSecondary,
                                    modifier = Modifier.padding(bottom = 16.dp),
                                )
                            }
                            ActionButton("加一笔", icon = RhineIcons.Add, onClick = ::addItem)
                            if (state.items.isNotEmpty() && state.rateDate.isNotBlank()) {
                                Text(
                                    text = "参考汇率 ${state.rateDate}，税费为估算",
                                    style = RhineTextStyles.meta,
                                    color = colors.textSecondary,
                                    modifier = Modifier.padding(top = 12.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
        val total = @Composable { compact: Boolean -> TotalSlab(state, compact) { panel = Panel.TARGET } }
        val keypad = @Composable {
            KeypadHandle("${selected?.currency?.code.orEmpty()}  ${state.expression}") { editing = false }
            Keypad(keyHeight, onKey = actions::key)
        }

        if (wide) {
            Row(Modifier.fillMaxSize()) {
                list(Modifier.weight(0.55f).fillMaxHeight())
                VerticalDivider(thickness = 1.dp, color = colors.border)
                Column(Modifier.weight(0.45f).fillMaxHeight(), verticalArrangement = Arrangement.Bottom) {
                    if (state.items.isNotEmpty()) total(short && keypadOpen)
                    if (keypadOpen) keypad()
                }
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                list(Modifier.weight(1f))
                if (state.items.isNotEmpty()) total(keypadOpen)
                if (keypadOpen) keypad()
            }
        }
    }

    Panels(state, actions, selected, catalog, currencies, panel, onNotice) { panel = it }
}

@Composable
private fun TopBar(
    state: SettlementUiState,
    actions: SettlementActions,
    onNotice: (String) -> Unit,
    onRefreshRates: () -> Unit,
    onPanel: (Panel) -> Unit,
) {
    val colors = RhineTheme.colors
    val context = LocalContext.current
    var menu by remember { mutableStateOf(false) }
    val filled = state.items.isNotEmpty()

    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = state.name ?: "结算",
            style = MaterialTheme.typography.titleLarge,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(vertical = 12.dp),
        )
        IconAction(RhineIcons.Copy, "复制结算明细", colors.textPrimary, enabled = filled) {
            context.copyToClipboard("结算明细", actions.copyText())
            onNotice("已复制结算明细")
        }
        Box {
            IconAction(RhineIcons.More, "更多操作", colors.textPrimary) { menu = true }
            DropdownMenu(
                expanded = menu,
                onDismissRequest = { menu = false },
                shape = RectangleShape,
                containerColor = colors.surface,
            ) {
                @Composable
                fun Entry(label: String, enabled: Boolean = true, onClick: () -> Unit) = DropdownMenuItem(
                    text = { Text(label, style = MaterialTheme.typography.bodyLarge) },
                    enabled = enabled,
                    onClick = {
                        menu = false
                        onClick()
                    },
                )
                state.name?.let { name ->
                    Entry("保存修改") {
                        actions.save(name)
                        onNotice("已保存「$name」")
                    }
                }
                Entry(if (state.name == null) "保存" else "另存为", filled) { onPanel(Panel.SAVE) }
                Entry("已保存的结算单（${state.saved.size}）", state.saved.isNotEmpty()) { onPanel(Panel.SAVED) }
                Entry("用最新汇率重算", filled) {
                    onRefreshRates()
                    onNotice("已换成最新的参考汇率")
                }
                Entry("新建结算单", filled || state.name != null) { onPanel(Panel.NEW) }
            }
        }
    }
}

@Composable
private fun ItemRow(
    number: Int,
    item: SettlementItemUi,
    target: String,
    editing: Boolean,
    expression: String,
    onSelect: () -> Unit,
    onPanel: (Panel) -> Unit,
    onRemove: () -> Unit,
) {
    val colors = RhineTheme.colors
    val foreign = item.currency.code != target
    Column(Modifier.fillMaxWidth().background(if (editing) colors.surface else colors.canvas)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .semantics { selected = editing }
                .clickable(role = Role.Button, onClickLabel = "修改这一笔", onClick = onSelect)
                .padding(horizontal = 20.dp, vertical = 11.dp),
        ) {
            val scale = LocalDensity.current.fontScale.coerceIn(1f, 1.6f)
            Text(
                text = "$number",
                style = RhineTextStyles.expression,
                color = colors.textSecondary,
                maxLines = 1,
                modifier = Modifier.alignByBaseline().width(22.dp * scale).semantics { contentDescription = "第 $number 笔" },
            )
            Column(Modifier.alignByBaseline().width(52.dp * scale)) {
                Text(
                    text = item.currency.code,
                    style = RhineTextStyles.slabCode,
                    color = if (editing) colors.accentText else colors.textPrimary,
                )
                Text(
                    text = item.currency.name,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = item.note.ifBlank { "未备注" },
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (item.note.isBlank()) colors.textMuted else colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(end = 10.dp),
                    )
                    NumberText(
                        text = if (item.amount == "—" && editing) expression else item.amount,
                        style = RhineTextStyles.rowAmount,
                        color = colors.textPrimary,
                    )
                }
                for (fee in item.fees) {
                    // Fee amounts are already converted to the settlement currency.
                    DetailRow(
                        label = fee.label,
                        value = if (foreign && fee.amount != "待填写") "${fee.amount} $target" else fee.amount,
                        color = when {
                            fee.amount == "待填写" -> colors.warning
                            fee.line.effect == FeeEffect.SUBTRACT -> colors.success
                            else -> colors.textPrimary
                        },
                    )
                }
                if (foreign || item.fees.isNotEmpty()) {
                    DetailRow(
                        label = if (foreign) item.rate + if (item.manualRate) "（手动）" else "" else "小计",
                        value = "${item.subtotal} $target",
                        color = colors.textSecondary,
                    )
                }
            }
        }
        if (editing) {
            FlowRow(
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ActionButton("额外费用", icon = RhineIcons.Fee) { onPanel(Panel.FEES) }
                ActionButton("备注") { onPanel(Panel.NOTE) }
                ActionButton("换币种") { onPanel(Panel.ITEM_CURRENCY) }
                if (foreign) ActionButton("改汇率") { onPanel(Panel.RATE) }
                ActionButton("删除", danger = true, onClick = onRemove)
            }
        }
        HorizontalDivider(Modifier.padding(horizontal = 20.dp), thickness = 1.dp, color = colors.border)
    }
}

@Composable
private fun DetailRow(label: String, value: String, color: Color) {
    Row(Modifier.fillMaxWidth().padding(top = 3.dp)) {
        Text(
            text = label,
            style = RhineTextStyles.meta.copy(fontSize = MaterialTheme.typography.bodyMedium.fontSize),
            color = RhineTheme.colors.textSecondary,
            modifier = Modifier.weight(1f).padding(end = 10.dp),
        )
        Text(value, style = RhineTextStyles.meta.copy(fontSize = MaterialTheme.typography.bodyMedium.fontSize), color = color)
    }
}

@Composable
private fun KeypadHandle(text: String, onClose: () -> Unit) {
    val colors = RhineTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth().background(colors.surface).padding(start = 20.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            style = RhineTextStyles.expression,
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.StartEllipsis,
            modifier = Modifier.weight(1f),
        )
        IconAction(RhineIcons.ChevronDown, "收起键盘", colors.textSecondary, Modifier.height(40.dp), onClick = onClose)
    }
}

@Composable
private fun TotalSlab(state: SettlementUiState, compact: Boolean, onTarget: () -> Unit) {
    val colors = RhineTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .background(colors.slab, SlabTopShape)
            .padding(start = 20.dp, end = 20.dp, top = if (compact) 6.dp else 14.dp, bottom = if (compact) 4.dp else 10.dp),
    ) {
        if (!compact && state.incomplete == null) {
            FlowRow(
                modifier = Modifier.fillMaxWidth().padding(start = 14.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                val parts = listOfNotNull(
                    "商品 ${state.goodsTotal}",
                    "费用 +${state.feeTotal}",
                    state.refundTotal?.let { "减去 −$it" },
                )
                for (part in parts) {
                    Text(part, style = RhineTextStyles.meta, color = colors.onSlabMuted, modifier = Modifier.padding(end = 10.dp))
                }
            }
            CurrencyShares(state.items)
        }
        state.incomplete?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.slabAccent,
                maxLines = if (compact) 2 else 4,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 14.dp),
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clickable(role = Role.Button, onClickLabel = "更换合计币种", onClick = onTarget)
                    .padding(end = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("合计", style = MaterialTheme.typography.bodyLarge, color = colors.onSlab)
                Spacer(Modifier.width(6.dp))
                Text(state.target.code, style = RhineTextStyles.slabCode, color = colors.slabAccent)
                Icon(RhineIcons.ChevronDown, contentDescription = null, tint = colors.slabAccent, modifier = Modifier.size(16.dp))
            }
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                NumberText(
                    text = state.total,
                    style = if (compact) RhineTextStyles.sheetTotal else RhineTextStyles.total,
                    color = colors.onSlab,
                )
            }
        }
    }
}

/** Share of each currency in the total: the largest three, then the rest together. */
@Composable
private fun CurrencyShares(items: List<SettlementItemUi>) {
    val colors = RhineTheme.colors
    val sums = items.groupBy { it.currency.code }
        .mapValues { (_, list) -> list.sumOf { it.share.toDouble() }.toFloat() }
        .filterValues { it > 0f }.toList().sortedByDescending { it.second }
    if (sums.size < 2) return
    val shown = if (sums.size <= 4) sums else sums.take(3) + ("其他" to sums.drop(3).sumOf { it.second.toDouble() }.toFloat())
    val palette = listOf(colors.onSlab, colors.slabNeutral, colors.slabAccent, colors.info)
    Composition(
        shares = shown.mapIndexed { index, (code, value) -> Share("$code ${(value * 100).roundToInt()}%", value, palette[index]) },
        labelColor = colors.onSlabMuted,
        modifier = Modifier.padding(bottom = 4.dp),
    )
}

@Composable
private fun Panels(
    state: SettlementUiState,
    actions: SettlementActions,
    selected: SettlementItemUi?,
    catalog: List<CurrencyItem>,
    currencies: List<String>,
    panel: Panel?,
    onNotice: (String) -> Unit,
    onPanel: (Panel?) -> Unit,
) {
    val colors = RhineTheme.colors
    val close = { onPanel(null) }
    when (panel) {
        null -> Unit
        Panel.TARGET -> AddCurrencyDialog(catalog, emptySet(), actions::setTarget, close, title = "合计用哪种币种", preferred = currencies)
        Panel.SAVED -> SavedDialog(state, actions, close)
        Panel.SAVE -> {
            var name by rememberSaveable { mutableStateOf(state.name.orEmpty()) }
            RhineDialog("保存结算单", "保存", {
                actions.save(name)
                onNotice("已保存「${name.trim()}」")
                close()
            }, close, enabled = name.isNotBlank()) {
                InputField("名称", name, { name = it.take(30) }, autoFocus = true)
            }
        }
        Panel.NEW -> RhineDialog("新建结算单？", "新建", {
            actions.newSettlement()
            close()
        }, close) {
            Text("当前页面会清空。没有保存的内容无法找回。", style = MaterialTheme.typography.bodyLarge, color = colors.textSecondary)
        }
        else -> if (selected != null) ItemPanel(state, actions, selected, catalog, currencies, panel, close)
    }
}

@Composable
private fun ItemPanel(
    state: SettlementUiState,
    actions: SettlementActions,
    item: SettlementItemUi,
    catalog: List<CurrencyItem>,
    currencies: List<String>,
    panel: Panel,
    close: () -> Unit,
) {
    val colors = RhineTheme.colors
    val code = item.currency.code
    val target = state.target.code
    when (panel) {
        Panel.FEES -> FeeSheet(
            code = target,
            currencies = (listOf(code) + currencies).distinct(),
            fees = item.fees,
            total = item.subtotal.takeUnless { it == "—" },
            issue = state.incomplete.takeIf { item.subtotal == "—" },
            onApply = { template, options -> actions.applyTemplate(item.id, template, options) },
            onUpdate = { actions.updateFee(item.id, it) },
            onRemove = { actions.removeFee(item.id, it) },
            onReset = { actions.resetFee(item.id, it) },
            onDismiss = close,
        )
        Panel.NOTE -> {
            var note by rememberSaveable { mutableStateOf(item.note) }
            RhineDialog("备注", "保存", {
                actions.setNote(item.id, note.trim())
                close()
            }, close) { InputField("这一笔是什么", note, { note = it.take(40) }, autoFocus = true) }
        }
        Panel.ITEM_CURRENCY ->
            AddCurrencyDialog(catalog, emptySet(), { actions.setItemCurrency(item.id, it) }, close, title = "这一笔用哪种币种", preferred = currencies)
        Panel.RATE -> {
            var text by rememberSaveable { mutableStateOf("") }
            val rate = text.replace(',', '.').trim().toBigDecimalOrNull()
                ?.takeIf { it.signum() > 0 && it.scale() in -12..18 && it.precision() <= 24 }
            RhineDialog("$code 的汇率", "使用", {
                actions.setManualRate(code, rate)
                close()
            }, close, enabled = rate != null) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    InputField("1 $code 等于多少 $target", text, { text = it.take(24) }, suffix = target, number = true, autoFocus = true)
                    Text(
                        text = "现在按 ${item.rate} 计算${if (item.manualRate) "（手动）" else ""}。修改后只影响这张结算单里的 $code 条目。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(vertical = 10.dp),
                    )
                    if (item.manualRate) {
                        ActionButton("恢复参考汇率") {
                            actions.setManualRate(code, null)
                            close()
                        }
                    }
                }
            }
        }
        else -> Unit
    }
}

@Composable
private fun SavedDialog(state: SettlementUiState, actions: SettlementActions, close: () -> Unit) {
    val colors = RhineTheme.colors
    var opening by remember { mutableStateOf<SavedSettlementUi?>(null) }
    var deleting by remember { mutableStateOf<SavedSettlementUi?>(null) }
    val open = opening
    val delete = deleting
    when {
        delete != null -> RhineDialog("删除「${delete.name}」？", "删除", {
            actions.deleteSaved(delete.id)
            deleting = null
        }, { deleting = null }) {
            Text("删除后无法找回。", style = MaterialTheme.typography.bodyLarge, color = colors.textSecondary)
        }
        open != null -> RhineDialog("打开「${open.name}」？", "打开", {
            actions.open(open.id)
            close()
        }, { opening = null }) {
            Text("当前页面会被替换。没有保存的内容无法找回。", style = MaterialTheme.typography.bodyLarge, color = colors.textSecondary)
        }
        else -> RhineDialog("已保存的结算单", "完成", close, close, showCancel = false) {
            LazyColumn(Modifier.heightIn(max = 360.dp)) {
                if (state.saved.isEmpty()) {
                    item { Text("还没有保存的结算单。", style = MaterialTheme.typography.bodyLarge, color = colors.textSecondary) }
                }
                items(state.saved, key = { it.id }) { saved ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.Button, onClickLabel = "打开") {
                                if (state.items.isEmpty()) {
                                    actions.open(saved.id)
                                    close()
                                } else opening = saved
                            }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(saved.name, style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
                            Text("${saved.total} · 汇率 ${saved.date}", style = RhineTextStyles.meta, color = colors.textSecondary)
                        }
                        IconAction(RhineIcons.Delete, "删除 ${saved.name}", colors.danger) { deleting = saved }
                    }
                    HorizontalDivider(thickness = 1.dp, color = colors.borderSubtle)
                }
            }
        }
    }
}
