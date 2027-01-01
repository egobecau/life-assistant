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
    private const val euRates = "https://europa.eu/youreurope/business/finance-and-tax/vat/vat-rules-rates/"
    private const val euDuty = "https://taxation-customs.ec.europa.eu/news/guidance-and-legal-text-temporary-flat-fee-low-value-imports-which-will-apply-until-1-july-2028-2026-06-08_en"
    private const val korea = "https://www.customs.go.kr/kcs/ad/tax/BuyTaxCalculation.do"
    // For rules without a published start date, support starts on the verification date.
    private fun verified(url: String, value: String) = listOf(RulePeriod(url, "2027-01-01", null, value))
    private const val customs = "https://www.customs.go.jp/tetsuzuki/c-answer/"
    private const val food = "https://www.nta.go.jp/taxes/shiraberu/zeimokubetsu/shohi/keigenzeiritsu/pdf/0026008-127_qa.pdf"
    private const val reform = "https://www.mof.go.jp/about_mof/bills/221diet/kz20260220g.html"
    private const val china = "https://gss.mof.gov.cn/gzdt/zhengcefabu/202411/P020241129682518318359.pdf"
    val periods = mapOf(
        "us" to listOf(RulePeriod("https://www.federalregister.gov/d/2026-12669", "2026-07-24", null, "0")),
        "gb" to verified("https://www.gov.uk/goods-sent-from-abroad/tax-and-duty", "135"),
        "gbVat" to listOf(RulePeriod("https://www.gov.uk/vat-rates", "2011-01-04", null, ".20")),
        "eu" to listOf(RulePeriod(euDuty, "2026-07-01", "2028-06-30", "150")),
        "euDuty" to listOf(RulePeriod(euDuty, "2026-07-01", "2028-06-30", "3")),
        "deVat" to verified(euRates, ".19"),
        "frVat" to verified(euRates, ".20"),
        "nlVat" to verified(euRates, ".21"),
        "kr" to verified(korea, "150"),
        "krVat" to verified(korea, ".10"),
        "ca" to verified("https://www.cbsa-asfc.gc.ca/import/courier/", "20"),
        "au" to verified("https://www.abf.gov.au/buying-online/buying-online/", "1000"),
        "auVat" to verified("https://www.abf.gov.au/importing-exporting-and-manufacturing/importing/cost-of-importing-goods/GST-and-other-taxes", ".10"),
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
            "mail" -> {
                val country = options["country"] ?: return emptyList()
                if (country == "jp_import" || country == "cn_mail") return template(country, options, date)
                val vatKey = if (country == "eu") options["region"] else country
                val vatRate = periods["${vatKey}Vat"]?.let { value("${vatKey}Vat", date) }
                buildList {
                    add(line("duty", "关税", null))
                    if (country != "us") add(line("vat", "进口消费税",
                        vatRate?.let { FeeAmount.Percent(it.toBigDecimal()) }))
                }
            }
            "card" -> listOf(line("card", "外币刷卡手续费", null))
            else -> emptyList()
        }
    }

    fun restore(line: FeeLine, date: LocalDate): FeeLine {
        if (line.ruleId == "shipping/fee") return line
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
    if (name == "mail") {
        val existing = firstOrNull { it.isPostage && it.amount is FeeAmount.Fixed }
        val postage = FeeLine(existing?.id ?: UUID.randomUUID().toString(), "邮费",
            existing?.amount, FeeBase.ORIGINAL, ruleId = "shipping/fee", options = options)
        val taxes = if (options["paid"] == "true") emptyList() else Rules.template(name, options).map { next ->
            val previous = find { it.ruleId == next.ruleId && it.options["country"] == options["country"] }
            val sameRate = previous != null && listOf("rate", "special", "food", "region").all {
                previous.options[it] == options[it]
            }
            if (previous?.userEdited == true && sameRate) next.copy(amount = previous.amount, userEdited = true)
            else next
        }
        return filterNot { it === existing || it.isImportTax || it.ruleId == "shipping/fee" } + postage + taxes
    }
    val additions = Rules.template(name, options)
    return filterNot { it.ruleId?.startsWith("$name/") == true } + additions
}

fun List<FeeLine>.without(id: String): List<FeeLine> {
    val removed = find { it.id == id }
    if (removed?.ruleId == "shipping/fee") return filterNot { it.id == id || it.isImportTax }
    if (removed?.ruleId?.startsWith("mail/") == true) return filterNot { it.isImportTax }
    val paired = find { it.id == id }?.ruleId?.startsWith("jp_import/") == true
    return filterNot { it.id == id || (paired && it.ruleId?.startsWith("jp_import/") == true) }
}

val FeeLine.isImportTax: Boolean
    get() = ruleId?.substringBefore('/') in setOf("cn_mail", "jp_import", "mail")

val FeeLine.isPostage: Boolean
    get() = ruleId == "shipping/fee" || (ruleId == null && label in setOf("运费", "邮费"))
