package com.egobecau.lifeassistant.core.settlement

import com.egobecau.lifeassistant.core.calc.Calculator
import com.egobecau.lifeassistant.feature.currency.CurrencyItem
import com.egobecau.lifeassistant.feature.currency.MoneyFormat
import java.math.BigDecimal
import java.math.BigDecimal.ONE
import java.math.BigDecimal.ZERO
import java.math.MathContext.DECIMAL128
import java.math.RoundingMode
import java.time.LocalDate

fun Settlement.rate(code: String): BigDecimal? {
    if (code == target) return ONE
    manualRates[code]?.let { return it }
    // When the target itself had a negotiated rate, keep other quotes relative
    // to the previous reference currency until its override is removed.
    if (anchor != null && anchor in manualRates) {
        return Calculator.convert(ONE, code, anchor, reference)?.times(manualRates.getValue(anchor))
    }
    return Calculator.convert(ONE, code, target, reference)
}

fun Settlement.rebase(code: String): Settlement {
    if (code == target) return this
    val divisor = rate(code)
    val previousAnchor = anchor?.takeIf { it in manualRates }
    val nextAnchor = if (code in manualRates && divisor != null) {
        (previousAnchor ?: target).takeUnless { it == code }
    } else null
    val overrides = if (divisor == null) emptyMap() else {
        val quotes = manualRates.toMutableMap()
        // Leaving a negotiated target restores its own quote. The old anchor
        // is only a bridge, not a user override on the reference currency.
        if (previousAnchor != null || nextAnchor != null) quotes[target] = ONE
        if (previousAnchor != null && nextAnchor == null) quotes.remove(previousAnchor)
        quotes.remove(code)
        quotes.mapValues { it.value.divide(divisor, DECIMAL128) }
    }
    return copy(target = code, manualRates = overrides, anchor = nextAnchor)
}

private fun BigDecimal.inTaxCurrency(rate: BigDecimal) = divide(rate, 6, RoundingMode.HALF_UP)

internal data class Result(
    val goods: BigDecimal?,
    val fees: BigDecimal,
    val refunds: BigDecimal,
    val rows: List<FeeRowUi>,
    val issues: Set<String>,
) {
    val total = if (issues.isEmpty()) goods?.plus(fees)?.minus(refunds) else null
}

internal fun Settlement.calculate(item: SettlementItem, date: LocalDate, format: MoneyFormat): Result {
    val errors = linkedSetOf<String>()
    val price = Calculator.evaluate(item.expression)
    if (price == null) errors.add("请补全算式")
    fun quote(code: String): BigDecimal? = rate(code) ?: run {
        errors.add("缺少 $code/$target 汇率")
        null
    }
    val goods = price?.let { quote(item.currency)?.multiply(it) }
    var charges = ZERO
    var refunds = ZERO
    var postage: BigDecimal? = ZERO
    var duty: BigDecimal? = null
    val taxDate = ruleDate?.let(LocalDate::parse) ?: date
    val lines = item.fees.map { if (ruleDate == null) Rules.resolve(it, date) else it }
    val rows = lines.map { line ->
        val base = if (line.base == FeeBase.ORIGINAL) goods else goods?.plus(charges)?.minus(refunds)
        val taxable = base?.times(line.taxableRatio)
        val amount = line.amount
        var detail = when (amount) {
            null -> "待填写"
            is FeeAmount.Fixed -> "${amount.value.toPlainString()} ${amount.currency}"
            is FeeAmount.IncludedTax -> "含税价拆税 ${amount.rate.movePointRight(2).stripTrailingZeros().toPlainString()}%"
            is FeeAmount.Percent -> "${amount.rate.movePointRight(2).stripTrailingZeros().toPlainString()}% · " + when {
                line.ruleId == "jp_import/vat" -> "按计税价格加关税"
                line.taxableRatio.compareTo(ONE) != 0 ->
                    "按零售价的 ${line.taxableRatio.movePointRight(2).stripTrailingZeros().toPlainString()}%"
                line.base == FeeBase.ORIGINAL -> "按原价"
                else -> "按累计"
            }
        }
        var value = when (amount) {
            null -> null
            is FeeAmount.Fixed -> quote(amount.currency)?.times(amount.value)
            is FeeAmount.Percent -> taxable?.times(amount.rate)
            is FeeAmount.IncludedTax -> taxable?.takeIf { amount.rate.signum() >= 0 }
                ?.times(amount.rate)?.divide(ONE + amount.rate, DECIMAL128)
        }
        if (line.ruleId == "shipping/fee") postage = value
        if (line.ruleId?.startsWith("mail/") == true) {
            val country = line.options.getValue("country")
            val unit = when (country) {
                "gb" -> "GBP"
                "eu" -> "EUR"
                "kr" -> "USD"
                "ca" -> "CAD"
                "au" -> "AUD"
                else -> null
            }
            val threshold = unit?.let { Rules.value(country, taxDate)?.toBigDecimal() }
            val localRate = if (threshold != null) quote(unit) else null
            val below = threshold != null && localRate != null && goods != null &&
                goods.inTaxCurrency(localRate) <= threshold
            val isDuty = line.ruleId == "mail/duty"
            val exemptImport = below && (country in setOf("kr", "ca", "au") || (country == "gb" && isDuty))
            val includesShipping = country in setOf("gb", "kr", "eu") || (country == "au" && !isDuty)
            val freight = if (includesShipping) postage else ZERO
            val priorDuty = if (isDuty) ZERO else duty
            value = when {
                exemptImport -> {
                    detail = "商品不超过 $threshold $unit，免征"
                    ZERO
                }
                below && country == "eu" && isDuty -> {
                    val count = (line.options["count"] ?: "1").toIntOrNull()?.takeIf { it > 0 }
                    val flat = Rules.value("euDuty", taxDate)?.toBigDecimal()
                    if (count == null) {
                        detail = "请填写商品类别数"
                        errors.add(detail)
                        null
                    } else {
                        detail = "$count 类 × $flat EUR"
                        flat?.times(count.toBigDecimal())?.times(localRate!!)
                    }
                }
                goods == null || freight == null || priorDuty == null || amount !is FeeAmount.Percent -> null
                else -> {
                    val basis = buildList {
                        add("商品")
                        if (includesShipping) add("邮费")
                        if (!isDuty) add("关税")
                    }
                    detail = detail.substringBefore(" · ") + " · " + basis.joinToString("＋")
                    (goods + freight + priorDuty) * amount.rate
                }
            }
            if (isDuty) duty = value
        }
        val limit = line.exemption
        val exempt = when (limit) {
            null -> false
            is Exemption.TaxAtMost -> quote(limit.currency)?.let { rate ->
                value?.inTaxCurrency(rate)?.let { it <= limit.value }
            } == true
            is Exemption.TaxableAtMost -> quote(limit.currency)?.let {
                taxable != null && taxable.inTaxCurrency(it) <= limit.value
            } == true
        }
        if (exempt) {
            value = ZERO
            detail = if (limit is Exemption.TaxAtMost) "税额不超过 ${limit.value} ${limit.currency}，免税"
                else "计税价格未超过免税限额，免税"
        } else if (line.ruleId?.startsWith("jp_import/") == true && taxable != null) {
            val yen = quote("JPY")
            val customsBase = yen?.let { taxable.inTaxCurrency(it) }
            val duty = lines.firstOrNull { it.ruleId == "jp_import/duty" }
            val dutyRate = (duty?.amount as? FeeAmount.Percent)?.rate
            val needsGeneral = customsBase != null && customsBase > BigDecimal("200000") && duty?.userEdited != true
            val currentRate = (amount as? FeeAmount.Percent)?.rate
            value = when {
                needsGeneral -> {
                    errors.add("超过20万日元，请填写一般关税率")
                    null
                }
                customsBase == null || dutyRate == null || currentRate == null -> null
                else -> {
                    val taxes = importTaxes(customsBase, dutyRate, currentRate)
                    yen * if (line.ruleId.endsWith("/duty")) taxes.first else taxes.second
                }
            }
        }
        if (line.ruleId == "cn_mail/cn" && line.options["single"] != "true") {
            quote("CNY")?.let {
                if (taxable != null && taxable.inTaxCurrency(it) > BigDecimal("2000")) {
                    errors.add("超出个人邮寄限值，请确认是否为不可分割单件")
                    value = null
                }
            }
        }
        val refund = line.effect == FeeEffect.SUBTRACT
        val text = value?.let {
            if (refund) refunds += it else charges += it
            (if (refund) "−" else "+") + format.amount(target, it)
        } ?: run {
            errors.add("请核对${line.label}")
            "待填写"
        }
        FeeRowUi(line.id, line.label, detail, text, line.userEdited, line)
    }
    return Result(goods, charges, refunds, rows, errors)
}

/** Shows an item in its own currency before it joins a settlement. */
internal fun SettlementItem.preview(
    catalog: Map<String, CurrencyItem>,
    format: MoneyFormat,
    rates: Map<String, BigDecimal>,
): PendingItemUi {
    val sheet = Settlement("", null, currency, listOf(this), emptyMap(), "", 0L, rates).render(catalog, format)
    return PendingItemUi(sheet.items.single(), sheet.incomplete)
}

internal fun SettlementUiState.asText() = buildString {
    appendLine(name ?: "结算单")
    items.forEachIndexed { index, item ->
        val note = if (item.note.isBlank()) "" else "${item.note} "
        appendLine("${index + 1}. $note${item.amount} ${item.currency.code} → ${item.subtotal} ${target.code}")
        item.fees.forEach { appendLine("   ${it.label} ${it.amount} ${target.code}") }
    }
    append(incomplete ?: "合计 $total ${target.code}")
}

internal fun Settlement.render(catalog: Map<String, CurrencyItem>, format: MoneyFormat): SettlementUiState {
    val date = ruleDate?.let(LocalDate::parse) ?: LocalDate.now()
    val results = items.map { calculate(it, date, format) }
    val errors = results.flatMap { it.issues }.distinct()
    val total = results.sumOf { it.total ?: ZERO }
    fun display(value: BigDecimal) = if (errors.isEmpty()) format.amount(target, value) else "—"
    fun currency(code: String) = catalog[code] ?: CurrencyItem(code, code, "", code, false)
    val rows = items.zip(results).map { (item, result) ->
        val code = item.currency
        val share = if (total.signum() <= 0 || errors.isNotEmpty()) 0f
            else result.total!!.divide(total, DECIMAL128).toFloat().coerceIn(0f, 1f)
        SettlementItemUi(item.id, item.note, currency(code),
            Calculator.evaluate(item.expression)?.let { format.amount(code, it) } ?: "—",
            result.rows, result.total?.let { format.amount(target, it) } ?: "—",
            rate(code)?.let { "1 $code = ${format.unit(it)} $target" } ?: "缺少 $code 汇率",
            code in manualRates, share)
    }
    return SettlementUiState(name, currency(target), rows,
        display(results.sumOf { it.goods ?: ZERO }), display(results.sumOf { it.fees }),
        results.sumOf { it.refunds }.takeIf { it.signum() != 0 }?.let(::display),
        display(total), errors.takeIf { it.isNotEmpty() }?.joinToString("；"), emptyList(), rateDate = rateDate)
}
