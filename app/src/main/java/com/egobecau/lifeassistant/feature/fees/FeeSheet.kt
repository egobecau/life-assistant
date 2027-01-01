package com.egobecau.lifeassistant.feature.fees

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.egobecau.lifeassistant.core.settlement.FeeAmount
import com.egobecau.lifeassistant.core.settlement.isImportTax
import com.egobecau.lifeassistant.core.settlement.isPostage
import com.egobecau.lifeassistant.core.settlement.FeeBase
import com.egobecau.lifeassistant.core.settlement.FeeEffect
import com.egobecau.lifeassistant.core.settlement.FeeLine
import com.egobecau.lifeassistant.core.settlement.FeeRowUi
import com.egobecau.lifeassistant.core.settlement.RulePeriod
import com.egobecau.lifeassistant.core.settlement.Rules
import com.egobecau.lifeassistant.feature.common.ActionButton
import com.egobecau.lifeassistant.feature.common.Choice
import com.egobecau.lifeassistant.feature.common.Composition
import com.egobecau.lifeassistant.feature.common.IconAction
import com.egobecau.lifeassistant.feature.common.InputField
import com.egobecau.lifeassistant.feature.common.NumberText
import com.egobecau.lifeassistant.feature.common.OptionRow
import com.egobecau.lifeassistant.feature.common.Segment
import com.egobecau.lifeassistant.feature.common.Segments
import com.egobecau.lifeassistant.feature.common.Share
import com.egobecau.lifeassistant.ui.theme.RhineIcons
import com.egobecau.lifeassistant.ui.theme.RhineTextStyles
import com.egobecau.lifeassistant.ui.theme.RhineTheme
import com.egobecau.lifeassistant.ui.theme.SlabTopShape
import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID

private enum class Template(val id: String) {
    JAPAN("jp_import"), CHINA("cn_mail"), CARD("card"), SHOP("jp_shop")
}

private val destinations = linkedMapOf(
    "jp_import" to "日本", "cn_mail" to "中国", "us" to "美国", "gb" to "英国",
    "eu" to "欧盟", "kr" to "韩国", "ca" to "加拿大", "au" to "澳大利亚", "other" to "其他国家"
)

private val chinaRates = listOf("0.13" to "食品、数码", "0.20" to "衣物、其他", "0.50" to "烟酒、高档品")
private val dutyRates = listOf(
    "0" to "数码、书、手表", "0.03" to "塑料、金属制品", "0.05" to "其他商品",
    "0.10" to "非针织衣物、食品", "0.15" to "咖啡、茶", "0.20" to "冰淇淋、毛皮",
)
private val shopModes = listOf("excluded" to "标价不含税", "included" to "标价含税", "refund" to "免税购物")

/** Template rows without an official rate: the user always fills them in. */
private val userFilled = setOf("card/card", "jp_shop/service", "shipping/fee")

private fun FeeLine.hasEditedDefault() = userEdited && ruleId != null && ruleId !in userFilled &&
    Rules.restore(this, LocalDate.now()).amount != null

/** "0.015" -> "1.5%" */
private fun percent(rate: BigDecimal) = rate.movePointRight(2).stripTrailingZeros().toPlainString() + "%"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FeeSheet(
    code: String,
    currencies: List<String>,
    fees: List<FeeRowUi>,
    total: String?,
    issue: String?,
    onApply: (String, Map<String, String>) -> Unit,
    onUpdate: (FeeLine) -> Unit,
    onRemove: (String) -> Unit,
    onReset: (String) -> Unit,
    onDismiss: () -> Unit,
    onAddToSettlement: (() -> Unit)? = null,
    title: String = "额外费用",
    onConfirm: (() -> Unit)? = null,
    header: @Composable () -> Unit = {},
) {
    val colors = RhineTheme.colors
    var editing by remember { mutableStateOf<FeeLine?>(null) }
    var group by rememberSaveable {
        val first = fees.firstOrNull()?.line
        mutableStateOf(when {
            first == null || first.isImportTax || first.isPostage -> 0
            first.ruleId?.startsWith("jp_shop/") == true || first.options["group"] == "tax" -> 1
            else -> 2
        })
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = SlabTopShape,
        containerColor = colors.canvas,
        contentColor = colors.textPrimary,
        dragHandle = null,
        contentWindowInsets = { WindowInsets.statusBars },
    ) {
        Column(Modifier.navigationBarsPadding().imePadding()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 34.dp, end = 8.dp, top = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = when {
                        editing == null -> title
                        fees.any { it.id == editing?.id } -> "修改费用"
                        else -> "新费用"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                )
                IconAction(RhineIcons.Close, if (editing == null) "关闭" else "返回费用列表", colors.textSecondary) {
                    if (editing == null) onDismiss() else editing = null
                }
            }
            val line = editing
            if (line != null) {
                FeeEditor(
                    line = line,
                    code = code,
                    currencies = (listOf(code) + currencies).distinct(),
                    existing = fees.any { it.id == line.id },
                    onSave = { onUpdate(it); editing = null },
                    onRemove = { onRemove(line.id); editing = null },
                    onReset = { onReset(line.id); editing = null },
                )
                return@Column
            }

            Column(
                modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            ) {
                header()
                Segments(listOf(Segment("邮寄"), Segment("消费税"), Segment("手续费")), group) { group = it }
                Spacer(Modifier.height(12.dp))
                when (group) {
                    0 -> ShippingPanel(fees, code, onApply, onUpdate) { editing = it }
                    1 -> {
                        Label("在日本消费")
                        RulePanel(Template.SHOP, fees, onApply)
                        Spacer(Modifier.height(10.dp))
                        ActionButton("自定义税率", icon = RhineIcons.Add) {
                            editing = FeeLine(UUID.randomUUID().toString(), "消费税", null,
                                FeeBase.ORIGINAL, options = mapOf("group" to "tax"))
                        }
                    }
                    else -> {
                        CardPanel(fees, onApply)
                        Spacer(Modifier.height(10.dp))
                        CustomPanel(code, listOf("代理费", "通关手续费", "自定义")) { editing = it }
                    }
                }
                Spacer(Modifier.height(10.dp))
                for (row in fees) FeeRow(row) { editing = row.line }
                if (total != null && fees.isNotEmpty()) FeeShares(fees, total)
                Spacer(Modifier.height(8.dp))
            }

            Column(Modifier.padding(horizontal = 20.dp)) {
                Column(Modifier.heightIn(max = 72.dp).verticalScroll(rememberScrollState())) {
                    if (issue != null) {
                        Text(
                            text = issue,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.warning,
                            modifier = Modifier.padding(vertical = 8.dp),
                        )
                    } else if (total != null) {
                        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("合计 $code", style = RhineTextStyles.expression, modifier = Modifier.weight(1f))
                            NumberText(total, RhineTextStyles.sheetTotal, colors.textPrimary)
                        }
                    }
                }
                Row(Modifier.padding(top = 4.dp, bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (onAddToSettlement != null) {
                        ActionButton("加入结算", Modifier.weight(1f), onClick = onAddToSettlement)
                    }
                    if (onConfirm != null) {
                        ActionButton("确定加入", Modifier.weight(1f), primary = true, onClick = onConfirm)
                    } else {
                        ActionButton("完成", Modifier.weight(1f), primary = true, onClick = onDismiss)
                    }
                }
            }
        }
    }
}

@Composable
private fun FeeRow(row: FeeRowUi, onEdit: () -> Unit) {
    val colors = RhineTheme.colors
    val pending = row.amount == "待填写"
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .clickable(role = Role.Button, onClickLabel = "修改", onClick = onEdit)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(row.label, style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
            val detail = listOfNotNull(
                row.detail.takeUnless { it == "待填写" },
                "已修改".takeIf { row.line.hasEditedDefault() },
            ).joinToString(" · ")
            if (detail.isNotEmpty()) {
                Text(detail, style = RhineTextStyles.meta, color = colors.textSecondary)
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = if (pending) "去填写" else row.amount,
            style = if (pending) MaterialTheme.typography.titleSmall else RhineTextStyles.feeAmount,
            color = when {
                pending -> colors.accentText
                row.line.effect == FeeEffect.SUBTRACT -> colors.success
                else -> colors.textPrimary
            },
        )
    }
    HorizontalDivider(thickness = 1.dp, color = colors.borderSubtle)
}

private fun number(text: String) = text.filter { it.isDigit() || it == '.' }.toFloatOrNull() ?: 0f

@Composable
private fun FeeShares(fees: List<FeeRowUi>, total: String) {
    val colors = RhineTheme.colors
    val added = fees.filter { it.line.effect == FeeEffect.ADD }
    val tax = added.filter { it.line.isImportTax || it.line.ruleId == "jp_shop/vat" || it.line.options["group"] == "tax" }
        .sumOf { number(it.amount).toDouble() }.toFloat()
    val charges = added.sumOf { number(it.amount).toDouble() }.toFloat() - tax
    val refund = fees.any { it.line.effect == FeeEffect.SUBTRACT }
    val goods = number(total) - tax - charges
    if (goods <= 0f || tax + charges <= 0f) return
    Composition(
        shares = listOfNotNull(
            Share(if (refund) "商品减退税" else "商品", goods, colors.textPrimary),
            Share("费用", charges, colors.slabNeutral).takeIf { charges > 0f },
            Share("税", tax, colors.accent).takeIf { tax > 0f },
        ),
        labelColor = colors.textSecondary,
        modifier = Modifier.padding(top = 14.dp),
    )
}

@Composable
private fun Hint(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = RhineTheme.colors.textSecondary,
        modifier = Modifier.padding(top = 8.dp),
    )
}

@Composable
private fun CustomPanel(code: String, customPresets: List<String>, onNew: (FeeLine) -> Unit) {
    Hint("选一个名称，再填金额或百分比。")
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(top = 8.dp),
    ) {
        for (name in customPresets) {
            ActionButton(name, icon = RhineIcons.Add) {
                onNew(FeeLine(UUID.randomUUID().toString(), name, FeeAmount.Fixed(BigDecimal.ZERO, code), FeeBase.ORIGINAL))
            }
        }
    }
}

@Composable
private fun ShippingPanel(
    fees: List<FeeRowUi>,
    code: String,
    onApply: (String, Map<String, String>) -> Unit,
    onUpdate: (FeeLine) -> Unit,
    edit: (FeeLine) -> Unit,
) {
    val postage = fees.firstOrNull { it.line.ruleId == "shipping/fee" }?.line
    val legacy = fees.firstOrNull { it.line.isImportTax }?.line
    val options = postage?.options ?: legacy?.options.orEmpty()
    val country = options["country"] ?: legacy?.ruleId?.substringBefore('/')
    fun apply(next: Map<String, String>) = onApply("mail", next)
    Label("寄到哪里")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for ((key, label) in destinations) {
            Choice(label, country == key) {
                if (country != key || postage == null) apply(mapOf("country" to key))
            }
        }
    }
    Spacer(Modifier.height(10.dp))
    if (country != null) {
        if (postage != null) {
            val fixed = postage.amount as? FeeAmount.Fixed
            val unit = fixed?.currency ?: code
            var input by rememberSaveable(postage.id, unit) { mutableStateOf(fixed?.value?.toPlainString().orEmpty()) }
            InputField("邮费", input, { next ->
                if (next.matches(Regex("[0-9]{0,12}([.,][0-9]{0,8})?"))) {
                    input = next
                    val value = next.replace(',', '.').toBigDecimalOrNull()
                    onUpdate(postage.copy(amount = value?.let { FeeAmount.Fixed(it, unit) }))
                }
            }, suffix = unit, number = true)
            Hint("包邮填 0。点下方邮费明细可切换币种。")
        }
        val duty = fees.find { it.line.ruleId == "mail/duty" }
        if (duty != null && (duty.amount == "待填写" || duty.edited)) {
            val rate = (duty.line.amount as? FeeAmount.Percent)?.rate
            var input by rememberSaveable(duty.id) { mutableStateOf(rate?.let { percent(it).dropLast(1) }.orEmpty()) }
            Spacer(Modifier.height(10.dp))
            InputField("关税率（按商品查询）", input, { next ->
                if (next.matches(Regex("[0-9]{0,5}([.,][0-9]{0,8})?"))) {
                    input = next
                    val parsed = next.replace(',', '.').toBigDecimalOrNull()?.movePointLeft(2)
                    onUpdate(duty.line.copy(amount = parsed?.let { FeeAmount.Percent(it) }))
                }
            }, suffix = "%", number = true)
        }
        val paid = options["paid"] == "true"
        OptionRow("结账时已付进口税", paid) {
            apply(options + ("country" to country) + ("paid" to it.toString()))
        }
        if (!paid) {
            when (country) {
                "jp_import", "cn_mail" -> {
                    val template = if (country == "jp_import") Template.JAPAN else Template.CHINA
                    RulePanel(template, fees) { _, next -> apply(next + ("country" to country)) }
                }
                "eu" -> {
                    Label("目的地与标准增值税")
                    val regions = listOf("de" to "德国", "fr" to "法国", "nl" to "荷兰", "other" to "其他")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        for ((key, name) in regions) {
                            Choice(name, options["region"] == key) { apply(options + ("region" to key)) }
                        }
                    }
                    if (Rules.value("euDuty", LocalDate.now()) != null) {
                        var count by rememberSaveable { mutableStateOf(options["count"] ?: "1") }
                        Spacer(Modifier.height(10.dp))
                        InputField("商品类别数", count, {
                            if (it.length <= 5 && it.all(Char::isDigit)) {
                                count = it
                                apply(options + ("count" to it))
                            }
                        }, number = true)
                        Hint("商品不超过 150 欧元时，每类收 3 欧元，适用至 2028-06-30。超过后请填写关税率。")
                    } else Hint("请填写关税率。")
                    EuSources()
                }
                "other" -> Hint("关税率和进口消费税率请自己填，按商品金额估算。")
                else -> {
                    Hint(when (country) {
                        "gb" -> "商品不超过 135 英镑免关税，标准增值税 20%。"
                        "kr" -> "商品不超过 150 美元免税，超过后含国际邮费全额计税。"
                        "ca" -> "邮寄商品不超过 20 加元免税，超过后请按省份填写税率。"
                        "au" -> "商品不超过 1,000 澳元时通常不征入境税，超过后 GST 10%。"
                        else -> "美国关税请按商品和原产地填写。"
                    })
                    Source("目的地官方规则", country)
                }
            }
            Hint("酒、烟、礼物另有规定，不适用此估算。")
        }
    }
    if (country == null) ActionButton("自定义邮费", icon = RhineIcons.Add) {
        edit(FeeLine(UUID.randomUUID().toString(), "运费", FeeAmount.Fixed(BigDecimal.ZERO, code), FeeBase.ORIGINAL))
    }
}

@Composable
private fun CardPanel(fees: List<FeeRowUi>, onApply: (String, Map<String, String>) -> Unit) {
    if (fees.none { it.line.ruleId == "card/card" }) {
        ActionButton("外币刷卡", icon = RhineIcons.Add) { onApply(Template.CARD.id, emptyMap()) }
    }
    Hint("各银行收费不同，请按自己的发卡行填写。例如招商银行信用卡消费非美元外币收 1.5%，全币种卡免收。")
}

@Composable
private fun RulePanel(template: Template, fees: List<FeeRowUi>, onApply: (String, Map<String, String>) -> Unit) {
    val current = fees.firstOrNull { it.line.ruleId?.startsWith(template.id + "/") == true }?.line?.options
    // "Price includes tax" has no fee rows, so the chosen options are kept here as well.
    var chosen by rememberSaveable(template) { mutableStateOf(current.orEmpty().toList().flatMap { listOf(it.first, it.second) }) }
    val options = chosen.chunked(2).associate { it[0] to it[1] }
    fun set(key: String, value: String?, ready: (Map<String, String>) -> Boolean) {
        val next = if (value == null) options - key else options + (key to value)
        chosen = next.toList().flatMap { listOf(it.first, it.second) }
        if (ready(next)) onApply(template.id, next)
    }
    val today = LocalDate.now()

    @Composable
    fun rates(list: List<Pair<String, String>>, ready: (Map<String, String>) -> Boolean) = Segments(
        items = list.map { (rate, caption) -> Segment(percent(rate.toBigDecimal()), caption) },
        selected = list.indexOfFirst { (rate, _) -> options["rate"]?.toBigDecimalOrNull()?.compareTo(rate.toBigDecimal()) == 0 }
            .takeIf { it >= 0 },
    ) { set("rate", list[it].first, ready) }

    @Composable
    fun food(ready: (Map<String, String>) -> Boolean) = Rules.value("food", today)?.let { rate ->
        OptionRow("食品，不含酒（消费税 ${percent(rate.toBigDecimal())}）", options["food"] == "true") {
            set("food", if (it) "true" else null, ready)
        }
    }

    when (template) {
        Template.CHINA -> {
            val ready = { map: Map<String, String> -> "rate" in map }
            Label("商品类别与综合税率")
            rates(chinaRates, ready)
            OptionRow("超过 2,000 元，但只是一件不可分割的商品", options["single"] == "true") {
                set("single", if (it) "true" else null, ready)
            }
            Source("规则来自国务院关税税则委员会", "cn")
        }
        Template.JAPAN -> {
            val ready = { map: Map<String, String> -> "rate" in map || map["special"] == "true" }
            if (options["special"] != "true") {
                Label("商品类别与关税率")
                rates(dutyRates, ready)
            }
            OptionRow("皮包、鞋、针织衣物（关税率自己填）", options["special"] == "true") {
                set("special", if (it) "true" else null, ready)
            }
            food(ready)
            Hint("皮包、鞋和针织衣物不适用简易税率。")
            Source("规则来自日本海关和财务省", "duty", "ratio", "food".takeIf { options["food"] == "true" })
        }
        Template.SHOP -> {
            val ready = { map: Map<String, String> -> "mode" in map }
            Label("标价方式")
            Segments(
                items = shopModes.map { Segment(it.second) },
                selected = shopModes.indexOfFirst { it.first == options["mode"] }.takeIf { it >= 0 },
            ) { set("mode", shopModes[it].first, ready) }
            food(ready)
            when (options["mode"]) {
                "included" -> Hint("标价已含税，实付就是标价，不用加费用。")
                "refund" -> Hint("请输入含税价。店内先付全款，出境确认后退税。同一家店同一天要买满税前 5,000 日元，购买后 90 天内离境，资格以店铺核验为准。没有退税手续费就填 0。")
            }
            Source(
                if (options["mode"] == "refund") "规则来自日本观光厅和国税厅" else "规则来自日本国税厅",
                if (options["mode"] == "refund") "refund" else "standard",
                "food".takeIf { options["food"] == "true" },
            )
        }
        else -> Unit
    }
}

@Composable
private fun Label(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = RhineTheme.colors.textSecondary,
        modifier = Modifier.padding(bottom = 6.dp),
    )
}

/** Shows where a rule comes from, when it was checked, and any change that is already scheduled. */
@Composable
private fun EuSources() {
    val duty = Rules.periods.getValue("eu").first()
    val vat = Rules.periods.getValue("deVat").first()
    Hint("规则来自欧盟委员会，${vat.checkedOn} 核对。结果为估算。")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        SourceLink("关税来源", duty.source)
        SourceLink("增值税来源", vat.source)
    }
}

@Composable
private fun Source(origin: String, vararg keys: String?) {
    val today = LocalDate.now()
    val periods = keys.filterNotNull().mapNotNull { key ->
        val list = Rules.periods.getValue(key)
        val now = list.firstOrNull { it.covers(today) } ?: return@mapNotNull null
        Triple(key, now, list.getOrNull(list.indexOf(now) + 1))
    }
    val first = periods.firstOrNull()?.second ?: return Hint("当前日期没有可用的规则，请自己填写。")
    val changes = periods.mapNotNull { (key, now, next) ->
        if (now.effectiveTo == null || next == null) return@mapNotNull null
        when (key) {
            "ratio" -> "按零售价的 ${percent(now.value.toBigDecimal())} 计税，适用到 ${now.effectiveTo}。"
            "food" -> "食品税率 ${percent(now.value.toBigDecimal())} 适用到 ${now.effectiveTo}，之后为 ${percent(next.value.toBigDecimal())}。"
            else -> null
        }
    }
    Hint("$origin，${first.checkedOn} 核对。${changes.joinToString("")}结果为估算。")
    SourceLink("查看来源", first.source)
}

@Composable
private fun SourceLink(label: String, url: String) {
    val colors = RhineTheme.colors
    val uriHandler = LocalUriHandler.current
    Text(
        text = label,
        style = MaterialTheme.typography.bodySmall.copy(textDecoration = TextDecoration.Underline),
        color = colors.textSecondary,
        modifier = Modifier
            .clickable(role = Role.Button) { runCatching { uriHandler.openUri(url) } }
            .padding(vertical = 8.dp),
    )
}

private fun RulePeriod.covers(date: LocalDate) =
    date >= LocalDate.parse(effectiveFrom) && (effectiveTo == null || date <= LocalDate.parse(effectiveTo))

@Composable
private fun FeeEditor(
    line: FeeLine,
    code: String,
    currencies: List<String>,
    existing: Boolean,
    onSave: (FeeLine) -> Unit,
    onRemove: () -> Unit,
    onReset: () -> Unit,
) {
    val colors = RhineTheme.colors
    val amount = line.amount
    val custom = line.ruleId == null
    // Tax rules are percentages by definition; service and card fees may also be a fixed amount.
    val taxRule = !custom && line.ruleId !in userFilled
    var label by rememberSaveable(line.id) { mutableStateOf(line.label) }
    var fixed by rememberSaveable(line.id) {
        mutableStateOf(amount is FeeAmount.Fixed || (amount == null && line.ruleId in setOf("jp_shop/service", "shipping/fee")))
    }
    var value by rememberSaveable(line.id) {
        mutableStateOf(
            when (amount) {
                is FeeAmount.Percent -> percent(amount.rate).dropLast(1)
                is FeeAmount.IncludedTax -> percent(amount.rate).dropLast(1)
                is FeeAmount.Fixed -> if (amount.value.signum() == 0 && !existing) "" else amount.value.toPlainString()
                null -> ""
            },
        )
    }
    var currency by rememberSaveable(line.id) { mutableStateOf((amount as? FeeAmount.Fixed)?.currency ?: code) }
    var running by rememberSaveable(line.id) { mutableStateOf(line.base == FeeBase.RUNNING) }
    var refund by rememberSaveable(line.id) { mutableStateOf(line.effect == FeeEffect.SUBTRACT) }
    val parsed = value.replace(',', '.').trim().toBigDecimalOrNull()
        ?.takeIf { it.signum() >= 0 && it < BigDecimal("1000000000000") && it.scale() in -12..12 }

    Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        if (custom) {
            InputField("名称", label, { label = it.take(20) }, Modifier.padding(top = 4.dp, bottom = 12.dp))
        } else {
            Text(line.label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 4.dp, bottom = 12.dp))
        }
        if (!taxRule && line.ruleId != "shipping/fee" && line.options["group"] != "tax") {
            Segments(listOf(Segment("固定金额"), Segment("百分比")), if (fixed) 0 else 1, perRow = 2) { fixed = it == 0 }
            Spacer(Modifier.height(12.dp))
        }
        InputField(
            label = if (fixed) "金额" else "比例",
            value = value,
            onChange = { value = it.take(20) },
            suffix = if (fixed) currency else "%",
            number = true,
            autoFocus = value.isEmpty(),
        )
        if (fixed && currencies.size > 1) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 8.dp),
            ) {
                for (item in currencies) Choice(item, item == currency) { currency = item }
            }
        }
        if (!fixed && !taxRule) {
            Spacer(Modifier.height(12.dp))
            Segments(listOf(Segment("按原价算"), Segment("按累计金额算")), if (running) 1 else 0, perRow = 2) { running = it == 1 }
            Hint(if (running) "以原价加上排在前面的费用为基数。" else "只以商品原价为基数。")
        }
        if (custom) {
            Spacer(Modifier.height(12.dp))
            Segments(listOf(Segment("加到合计"), Segment("从合计减去")), if (refund) 1 else 0, perRow = 2) { refund = it == 1 }
        }
        FlowRow(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (existing) ActionButton("删除", danger = true, onClick = onRemove)
            if (line.hasEditedDefault()) ActionButton("恢复默认", onClick = onReset)
            ActionButton(
                label = "保存",
                modifier = Modifier.weight(1f),
                primary = true,
                enabled = parsed != null && label.isNotBlank(),
            ) {
                val rate = parsed!!.movePointLeft(2)
                onSave(
                    line.copy(
                        label = label.trim(),
                        amount = when {
                            fixed -> FeeAmount.Fixed(parsed, currency)
                            amount is FeeAmount.IncludedTax || line.ruleId == "jp_shop/refund" -> FeeAmount.IncludedTax(rate)
                            else -> FeeAmount.Percent(rate)
                        },
                        base = if (running && !fixed) FeeBase.RUNNING else FeeBase.ORIGINAL,
                        effect = if (custom) { if (refund) FeeEffect.SUBTRACT else FeeEffect.ADD } else line.effect,
                    ),
                )
            }
        }
        if (line.ruleId == "shipping/fee") Hint("删除邮费时会一并删除该目的地的进口税。")
        if (line.isImportTax && line.ruleId != "cn_mail/cn" && existing) Hint("删除时会同时去掉关税和进口消费税。")
        Spacer(Modifier.height(16.dp))
    }
}
