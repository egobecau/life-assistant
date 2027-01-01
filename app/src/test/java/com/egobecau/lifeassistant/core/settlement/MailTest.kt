package com.egobecau.lifeassistant.core.settlement

import com.egobecau.lifeassistant.feature.currency.MoneyFormat
import org.junit.Assert.*
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

class MailTest {
    private val date = LocalDate.parse("2027-01-01")
    private val format = MoneyFormat()
    private val currencies = mapOf("gb" to "GBP", "eu" to "EUR", "ca" to "CAD", "au" to "AUD",
        "jp_import" to "JPY", "cn_mail" to "CNY")

    private fun mail(country: String, shipping: String = "0", options: Map<String, String> = emptyMap()): List<FeeLine> {
        val rows = emptyList<FeeLine>().withTemplate("mail", options + ("country" to country))
        return rows.update(rows.first().copy(amount = FeeAmount.Fixed(BigDecimal(shipping), currencies[country] ?: "USD")))
    }

    private fun compute(country: String, price: String, rows: List<FeeLine>, day: LocalDate = date): Result {
        val code = currencies[country] ?: "USD"
        val item = SettlementItem("item", "", code, price, rows)
        return Settlement("id", null, code, listOf(item), emptyMap(), "", 0).calculate(item, day, format)
    }

    private fun List<FeeLine>.fill(key: String, rate: String): List<FeeLine> {
        val line = single { it.ruleId == "mail/$key" }
        return update(line.copy(amount = FeeAmount.Percent(BigDecimal(rate))))
    }

    private fun amount(expected: String, actual: BigDecimal?) =
        assertEquals(expected.toBigDecimal().stripTrailingZeros(), actual?.stripTrailingZeros())

    @Test fun koreaOnlyTaxesGoodsPostageAndDuty() {
        val extra = FeeLine("service", "代理费", FeeAmount.Fixed(BigDecimal.TEN, "USD"), FeeBase.ORIGINAL)
        val rows = mail("kr", "20").fill("duty", ".08")
        for (price in listOf("100", "150")) amount("20", compute("kr", price, rows).fees)
        val result = compute("kr", "200", rows)
        assertEquals(listOf("+20.00", "+17.60", "+23.76"), result.rows.map { it.amount })
        amount("271.36", compute("kr", "200", listOf(extra) + rows).total)
    }

    @Test fun euFlatDutyTakesPriorityWithoutDiscardingTheEnteredRate() {
        val rows = mail("eu", "20", mapOf("region" to "de")).fill("duty", ".12")
        fun duty(price: String) = compute("eu", price, rows).rows[1].amount
        assertEquals("+26.40", duty("200"))
        assertEquals("+3.00", duty("150"))
        assertEquals("+3.00", duty("100"))
        assertEquals("+26.40", duty("200"))
        val cleared = rows.update(rows[1].copy(amount = null))
        assertEquals("+3.00", compute("eu", "100", cleared).rows[1].amount)
        assertNull(compute("eu", "200", cleared).total)
        val after = LocalDate.parse("2028-07-01")
        assertEquals("+14.40", compute("eu", "100", rows, after).rows[1].amount)
    }

    @Test fun euExpiryAndRegions() {
        val rows = mail("eu", options = mapOf("region" to "de"))
        amount("22.57", compute("eu", "100", rows).fees)
        amount("32.07", compute("eu", "150", rows, LocalDate.parse("2028-06-30")).fees)
        assertNull(compute("eu", "150.01", rows).total)
        assertNull(compute("eu", "100", rows, LocalDate.parse("2028-07-01")).total)
        for ((region, expected) in mapOf("fr" to "39.2", "nl" to "40.36")) {
            val multi = mail("eu", "10", mapOf("region" to region, "count" to "2"))
            amount(expected, compute("eu", "100", multi).fees)
        }
    }

    @Test fun ukDutyThresholdDoesNotExemptVat() {
        val rows = mail("gb", "10").fill("duty", ".10")
        amount("32", compute("gb", "100", rows).fees)
        amount("39", compute("gb", "135", rows).fees)
        amount("58", compute("gb", "140", rows).fees)
    }

    @Test fun canadaAndAustralia() {
        for ((country, limit) in mapOf("ca" to 20, "au" to 1000)) {
            val rows = mail(country, "10")
            for (price in listOf(limit - 1, limit)) amount("10", compute(country, price.toString(), rows).fees)
            assertNull(compute(country, (limit + 1).toString(), rows).total)
        }
        // Separately stated freight 10 + duty 10 + tax on 110 = 31.
        amount("31", compute("ca", "100", mail("ca", "10").fill("duty", ".1").fill("vat", ".1")).fees)
        amount("263", compute("au", "1200", mail("au", "10").fill("duty", ".1")).fees)
    }

    @Test fun noAssumedRateForUnitedStatesOrOther() {
        for (price in listOf("799", "800", "801")) {
            val rows = mail("us", "10")
            assertNull(compute("us", price, rows).total)
            val duty = price.toBigDecimal().movePointLeft(1)
            amount((duty + BigDecimal.TEN).toString(), compute("us", price, rows.fill("duty", ".1")).fees)
            val other = mail("other").fill("duty", ".1")
            assertNull(compute("other", price, other).total)
            amount(duty.toString(), compute("other", price, other.fill("vat", "0")).fees)
        }
    }

    @Test fun existingAsiaThresholdsExcludeFreight() {
        val china = mail("cn_mail", "20", mapOf("rate" to ".2"))
        for (price in listOf("249", "250")) amount("20", compute("cn_mail", price, china).fees)
        amount("70.01", compute("cn_mail", "250.05", china).fees)
        val japan = mail("jp_import", "20", mapOf("rate" to ".1"))
        val after = LocalDate.parse("2028-04-01")
        for (price in listOf("9999", "10000")) amount("20", compute("jp_import", price, japan, after).fees)
        amount("2120", compute("jp_import", "10001", japan, after).fees)
    }

    @Test fun switchingAndPrepaidRetainFreight() {
        val original = mail("eu", "10", mapOf("region" to "de")).fill("duty", ".08")
        val adjusted = original.withTemplate("mail", mapOf("country" to "eu", "region" to "de", "count" to "2"))
        assertEquals(original[1].amount, adjusted[1].amount)
        assertNull(compute("eu", "100", mail("eu", "0", mapOf("count" to "0", "region" to "de"))).total)
        val changed = mail("us", "20").fill("duty", ".08").withTemplate("mail", mapOf("country" to "kr"))
        assertEquals(3, changed.size)
        assertNull(changed[1].amount)
        for (country in currencies.keys + listOf("kr", "us", "other")) {
            val paid = changed.withTemplate("mail", mapOf("country" to country, "paid" to "true"))
            assertEquals("shipping/fee", paid.single().ruleId)
            amount("20", compute("us", "200", paid).fees)
        }
    }

    @Test fun legacySavedRowsStillDecode() {
        val raw = """{"id":"a","name":"旧单","target":"CNY","manual":{},"rates":{},"date":"2026-12-31",
            "updated":1,"ruleDate":"2026-12-31","items":[{"id":"i","note":"","currency":"CNY","expression":"300",
            "fees":[{"id":"p","label":"运费","base":"ORIGINAL","effect":"ADD","ratio":"1","edited":false,
            "options":{},"fixed":"15.01","currency":"CNY"},{"id":"t","label":"个人邮寄税","base":"ORIGINAL",
            "effect":"ADD","ratio":"1","edited":false,"rule":"cn_mail/cn","options":{"rate":".2"},
            "percent":".2","tax":"50","unit":"CNY"}]}]}"""
        val saved = SettlementCodec.decode(raw)
        assertEquals("375.01", saved.render(emptyMap(), format).total)
        assertTrue(saved.items.single().fees.first().isPostage)
    }
}
