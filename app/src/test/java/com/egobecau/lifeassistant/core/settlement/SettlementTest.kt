package com.egobecau.lifeassistant.core.settlement

import com.egobecau.lifeassistant.feature.currency.MoneyFormat
import org.junit.Assert.*
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

class SettlementTest {
    private val date = LocalDate.parse("2027-01-01")
    private val format = MoneyFormat()
    private val rates = mapOf("USD" to BigDecimal.ONE, "CAD" to BigDecimal("1.25"), "JPY" to BigDecimal("150"))
    private val sheet = Settlement("1", null, "USD", emptyList(), emptyMap(), "2027-01-01", 0, rates)
    private fun item(code: String, amount: String, fees: List<FeeLine> = emptyList()) =
        SettlementItem(code, "", code, amount, fees)
    private fun result(code: String, price: String, fees: List<FeeLine>) =
        sheet.copy(target = code).calculate(item(code, price, fees), date, format)
    private fun checkAmount(expected: String, actual: BigDecimal?) =
        assertEquals(expected.toBigDecimal().stripTrailingZeros(), actual?.stripTrailingZeros())

    @Test fun orderedFees() {
        val percent = FeeLine("1", "A", FeeAmount.Percent(BigDecimal(".1")), FeeBase.ORIGINAL)
        val fixed = percent.copy(id = "2", amount = FeeAmount.Fixed(BigDecimal("12.50"), "CAD"))
        val third = percent.copy(id = "3")
        checkAmount("130", result("USD", "100", listOf(percent, fixed, third)).total)
        checkAmount("132", result("USD", "100", listOf(percent, fixed, third.copy(base = FeeBase.RUNNING))).total)
    }

    @Test fun chinaTaxBoundary() {
        val fees = Rules.template("cn_mail", mapOf("rate" to "0.2"), date)
        checkAmount("0", result("CNY", "250", fees).fees)
        checkAmount("50.01", result("CNY", "250.05", fees).fees)
        assertNull(result("CNY", "2001", fees).total)
    }

    @Test fun japanExemptionAndRatio() {
        val before = LocalDate.parse("2028-03-31")
        val after = before.plusDays(1)
        val fees = Rules.template("jp_import", mapOf("rate" to ".1"), before)
        val request = sheet.copy(target = "JPY")
        checkAmount("0", request.calculate(item("JPY", "10000", fees), after, format).fees)
        checkAmount("0", request.calculate(item("JPY", "15000", fees), before, format).fees)
        checkAmount("3100", request.calculate(item("JPY", "15000", fees), after, format).fees)
    }

    @Test fun importTaxDetailsNameTheirRealBase() {
        fun details(day: String) = LocalDate.parse(day).let { on ->
            val fees = Rules.template("jp_import", mapOf("rate" to ".1"), on)
            sheet.copy(target = "JPY").calculate(item("JPY", "20000", fees), on, format).rows.map { it.detail }
        }
        assertEquals(listOf("10% · 按零售价的 60%", "10% · 按计税价格加关税"), details("2027-01-01"))
        assertEquals(listOf("10% · 按原价", "10% · 按计税价格加关税"), details("2028-04-01"))
    }

    @Test fun previewUsesTheItemsOwnCurrency() {
        val fee = FeeLine("1", "运费", FeeAmount.Fixed(BigDecimal("2"), "USD"), FeeBase.ORIGINAL)
        val ready = item("JPY", "1000+500", listOf(fee)).preview(emptyMap(), format, rates)
        assertEquals("JPY", ready.item.currency.code)
        assertEquals("1,500", ready.item.amount)
        assertEquals("+300", ready.item.fees.single().amount)
        assertEquals("1,800", ready.item.subtotal)
        assertNull(ready.issue)

        val open = item("JPY", "1500", listOf(fee.copy(amount = null))).preview(emptyMap(), format, rates)
        assertEquals("—", open.item.subtotal)
        assertEquals("请核对运费", open.issue)
    }

    @Test fun copiedTextNumbersEachItem() {
        val items = listOf(item("USD", "10").copy(id = "a", note = "相机"), item("JPY", "1500").copy(id = "b"))
        val lines = sheet.copy(items = items).render(emptyMap(), format).asText().lines()
        assertEquals(listOf("结算单", "1. 相机 10.00 USD → 10.00 USD", "2. 1,500 JPY → 10.00 USD", "合计 20.00 USD"), lines)
    }

    @Test fun customs1111() {
        fun duty(price: String) = importTaxes(BigDecimal(price), BigDecimal(".14"), BigDecimal(".1")).first
        checkAmount("74700", duty("534795"))
        checkAmount("17600", duty("126258"))
    }

    @Test fun foodDatesAndUserOverride() {
        val original = Rules.template("jp_shop", mapOf("food" to "true"), date).single()
        val changed = listOf(original).update(original.copy(amount = FeeAmount.Percent(BigDecimal(".05")))).single()
        for ((day, expected) in mapOf("2027-03-31" to ".08", "2027-04-01" to ".01",
            "2029-03-31" to ".01", "2029-04-01" to ".08")) {
            val on = LocalDate.parse(day)
            assertEquals(original.amount, Rules.resolve(original, date).amount)
            assertEquals(FeeAmount.Percent(BigDecimal(expected)), Rules.restore(changed, on).amount)
            assertEquals(changed.amount, Rules.resolve(changed, on).amount)
        }
    }

    @Test fun refundAndPendingFee() {
        val fees = Rules.template("jp_shop", mapOf("mode" to "refund"), date)
        val pending = result("JPY", "11000", fees)
        checkAmount("1000", pending.refunds)
        assertNull(pending.total)
        checkAmount("10000", result("JPY", "11000", fees.take(1)).total)
    }

    @Test fun mixedRatesAndRestore() {
        val mixed = sheet.copy(items = listOf(item("USD", "1"), item("JPY", "150"), item("CAD", "1.25")))
        fun total(value: Settlement) = value.render(emptyMap(), format).total
        assertEquals("3.00", total(mixed))
        val missing = mixed.copy(reference = rates - "CAD")
        assertEquals("—", total(missing))
        val manual = mixed.copy(manualRates = mapOf("CAD" to BigDecimal("2")))
        assertEquals("4.50", total(manual))
        assertEquals("3.00", total(manual.copy(manualRates = emptyMap())))
        assertEquals("2.25", total(manual.rebase("CAD")))
        val reopened = SettlementCodec.decode(SettlementCodec.encode(manual.rebase("CAD")))
        assertEquals("2.25", total(reopened))
        assertEquals("4.50", total(reopened.rebase("USD")))
        assertTrue(manual.rebase("EUR").manualRates.isEmpty())
    }

    @Test fun switchingThroughNegotiatedAndReferenceTargetsPreservesManualQuote() {
        val manual = sheet.copy(items = listOf(item("USD", "1"), item("JPY", "150"), item("CAD", "1.25")),
            manualRates = mapOf("CAD" to BigDecimal("2")))
        val direct = manual.rebase("JPY")
        val via = manual.rebase("CAD").rebase("JPY").rebase("USD").rebase("CAD").rebase("JPY")
        assertEquals("675", direct.render(emptyMap(), format).total)
        assertEquals("675", via.render(emptyMap(), format).total)
        assertEquals(setOf("CAD"), via.manualRates.keys)
        checkAmount("300", via.rate("CAD"))
        assertNull(via.anchor)
        assertEquals("450", via.copy(manualRates = via.manualRates - "CAD").render(emptyMap(), format).total)
    }

    @Test fun thresholdsAndThousandTruncationUseLocalTaxCurrency() {
        val after = LocalDate.parse("2028-04-01")
        val jp = Rules.template("jp_import", mapOf("rate" to ".1"), after)
        val cn = Rules.template("cn_mail", mapOf("rate" to ".2"), after)
        for (target in listOf("USD", "JPY", "CNY")) {
            val current = sheet.copy(target = target, reference = rates + ("CNY" to BigDecimal("7")))
            fun compute(price: String, fees: List<FeeLine>) =
                current.calculate(item("CNY", price, fees), after, format)
            checkAmount("0", compute("1400/3", jp).fees)
            val yen = compute("1540/3", jp).fees.divide(current.rate("JPY")!!, 6, java.math.RoundingMode.HALF_UP)
            checkAmount("2300", yen)
            checkAmount("0", compute("250", cn).fees)
            assertTrue(compute("2000", cn).issues.isEmpty())
            assertNull(compute("2000.01", cn).total)
        }
    }

    @Test fun draftAndFrozenSheetRoundTrip() {
        val lines = Rules.template("jp_import", mapOf("rate" to ".1"), date) +
            FeeLine("extra", "运费", FeeAmount.Fixed(BigDecimal("1.23"), "USD"), FeeBase.RUNNING)
        val draft = sheet.copy(items = listOf(item("JPY", "11000+9000", lines)),
            manualRates = mapOf("JPY" to BigDecimal("0.006789123456789")))
        val frozen = draft.copy(name = "旅行", ruleDate = date.toString())
        for (record in listOf(draft, frozen)) {
            val restored = SettlementCodec.decode(SettlementCodec.encode(record))
            assertEquals(record, restored)
            assertEquals(record.render(emptyMap(), format), restored.render(emptyMap(), format))
        }
    }
}
