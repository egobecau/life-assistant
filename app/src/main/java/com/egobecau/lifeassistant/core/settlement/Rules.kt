package com.egobecau.lifeassistant.core.settlement

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.util.UUID

data class RulePeriod(
    val source: String,
    val effectiveFrom: String,
    val effectiveTo: String?,
    val value: String,
    val checkedOn: String = "2027-01-01",
)

object Rules {
    private const val customs = "https://www.customs.go.jp/tetsuzuki/c-answer/"
    private const val food = "https://www.nta.go.jp/taxes/shiraberu/zeimokubetsu/shohi/keigenzeiritsu/pdf/0026008-127_qa.pdf"
    private const val reform = "https://www.mof.go.jp/about_mof/bills/221diet/kz20260220g.html"
    private const val china = "https://gss.mof.gov.cn/gzdt/zhengcefabu/202411/P020241129682518318359.pdf"
    val periods = mapOf(
        "food" to listOf(
            RulePeriod(food, "2019-10-01", "2027-03-31", ".08"),
            RulePeriod(food, "2027-04-01", "2029-03-31", ".01"),
            RulePeriod(food, "2029-04-01", null, ".08")
        ),
        "ratio" to listOf(
            RulePeriod(reform, "2027-01-01", "2028-03-31", ".6"),
            RulePeriod(reform, "2028-04-01", null, "1")
        ),
        "standard" to listOf(RulePeriod("https://www.nta.go.jp/taxes/shiraberu/taxanswer/shohi/6303.htm", "2019-10-01", null, ".10")),
        "duty" to listOf(RulePeriod(customs + "imtsukan/1001_jr.htm", "2027-01-01", null, "0,.03,.05,.10,.15,.20")),
        "jpLimit" to listOf(RulePeriod(customs + "imtsukan/1006_jr.htm", "2027-01-01", null, "10000")),
        "cn" to listOf(RulePeriod(china, "2024-12-01", null, ".13,.20,.50")),
        "cnLimit" to listOf(RulePeriod(china, "2024-12-01", null, "50")),
        "refund" to listOf(RulePeriod("https://www.mlit.go.jp/kankocho/tax-free/page01_000001_00019.html", "2026-11-01", null, "5000"))
    )

    fun value(key: String, date: LocalDate): String? = periods.getValue(key).firstOrNull {
        date >= LocalDate.parse(it.effectiveFrom) && (it.effectiveTo == null || date <= LocalDate.parse(it.effectiveTo))
    }?.value

    fun template(name: String, options: Map<String, String>, date: LocalDate = LocalDate.now()): List<FeeLine> {
        fun selected(key: String): FeeAmount.Percent? {
            val rate = options["rate"]?.toBigDecimalOrNull() ?: return null
            return value(key, date)?.split(",")?.firstOrNull { it.toBigDecimal().compareTo(rate) == 0 }
                ?.let { FeeAmount.Percent(rate) }
        }
        val vat = value(if (options["food"] == "true") "food" else "standard", date)?.toBigDecimal()
        fun line(key: String, label: String, amount: FeeAmount?, exemption: Exemption? = null) =
            FeeLine(UUID.randomUUID().toString(), label, amount, FeeBase.ORIGINAL,
                if (key == "refund") FeeEffect.SUBTRACT else FeeEffect.ADD,
                ruleId = "$name/$key", options = options, exemption = exemption)
        return when (name) {
            "cn_mail" -> listOf(line("cn", "个人邮寄税", selected("cn"),
                value("cnLimit", date)?.let { Exemption.TaxAtMost(it.toBigDecimal(), "CNY") }))
            "jp_import" -> {
                val special = options["special"] == "true"
                val limit = value("jpLimit", date)?.takeUnless { special }
                    ?.let { Exemption.TaxableAtMost(it.toBigDecimal(), "JPY") }
                val ratio = value("ratio", date)?.toBigDecimal() ?: return listOf(line("unknown", "计税比例", null))
                listOf(
                    line("duty", "关税", selected("duty").takeUnless { special }, limit),
                    line("vat", "进口消费税", vat?.let { FeeAmount.Percent(it) }, limit)
                ).map { it.copy(taxableRatio = ratio) }
            }
            "jp_shop" -> when (options["mode"]) {
                "included" -> emptyList()
                "refund" -> listOf(line("refund", "预计退税",
                    vat?.takeIf { value("refund", date) != null }?.let { FeeAmount.IncludedTax(it) }),
                    line("service", "退税手续费", null))
                else -> listOf(line("vat", "消费税", vat?.let { FeeAmount.Percent(it) }))
            }
            "card" -> listOf(line("card", "刷卡手续费", null))
            else -> emptyList()
        }
    }

    fun restore(line: FeeLine, date: LocalDate): FeeLine {
        val rule = line.ruleId ?: return line
        val current = template(rule.substringBefore('/'), line.options, date).find { it.ruleId == rule }
        return current?.copy(id = line.id) ?: line.copy(amount = null, userEdited = false)
    }

    fun resolve(line: FeeLine, date: LocalDate): FeeLine {
        val current = restore(line, date)
        return if (line.userEdited) line.copy(taxableRatio = current.taxableRatio) else current
    }
}

fun importTaxes(taxable: BigDecimal, dutyRate: BigDecimal, vatRate: BigDecimal): Pair<BigDecimal, BigDecimal> {
    fun tax(base: BigDecimal, rate: BigDecimal) =
        (base.setScale(-3, RoundingMode.DOWN) * rate).setScale(-2, RoundingMode.DOWN)
    val duty = tax(taxable, dutyRate)
    return duty to tax(taxable + duty, vatRate)
}

fun List<FeeLine>.update(line: FeeLine): List<FeeLine> {
    if (none { it.id == line.id }) return this + line
    return map {
        if (it.id != line.id) it else line.copy(ruleId = it.ruleId, options = it.options, userEdited = it.ruleId != null)
    }
}

fun List<FeeLine>.withTemplate(name: String, options: Map<String, String>): List<FeeLine> {
    val additions = Rules.template(name, options)
    return filterNot { it.ruleId?.startsWith("$name/") == true } + additions
}

fun List<FeeLine>.without(id: String): List<FeeLine> {
    val paired = find { it.id == id }?.ruleId?.startsWith("jp_import/") == true
    return filterNot { it.id == id || (paired && it.ruleId?.startsWith("jp_import/") == true) }
}
