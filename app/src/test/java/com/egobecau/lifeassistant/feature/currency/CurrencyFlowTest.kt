package com.egobecau.lifeassistant.feature.currency

import com.egobecau.lifeassistant.core.calc.Calculator
import com.egobecau.lifeassistant.core.data.RateParser
import com.egobecau.lifeassistant.core.data.RateSnapshot
import com.egobecau.lifeassistant.core.data.RateSource
import com.egobecau.lifeassistant.core.data.currencyCatalog
import com.egobecau.lifeassistant.core.data.defaultCodes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.math.BigDecimal

class CurrencyFlowTest {
    @Test
    fun switchedAmountOnlyRoundsForDisplay() {
        val quotes = mapOf("USD" to BigDecimal.ONE, "JPY" to BigDecimal("160"))
        val usd = AmountEntry.fromValue(Calculator.convert(BigDecimal.ONE, "JPY", "USD", quotes)!!)
        assertEquals("0.01", MoneyFormat().amount("USD", usd.value!!))
        val jpy = Calculator.convert(usd.value, "USD", "JPY", quotes)!!
        assertEquals("1", MoneyFormat().amount("JPY", jpy))
        assertEquals("7", usd.press("7").text)
        assertEquals("0.01250", usd.press("×").press("2").value?.toPlainString())
        assertEquals("0.0062", usd.press("⌫").text)
        assertEquals("0.00625", MoneyFormat().unit(usd.value))
    }

    @Test
    fun keypadReplacesAnOperatorAndRecoversFromDivisionByZero() {
        val result = listOf("2", "+", "3", "-", "×", "4", "=")
            .fold(AmountEntry()) { entry, key -> entry.press(key) }
        assertEquals("14", result.text)
        assertTrue(result.overwrite)
        val division = result.press("÷")
        assertTrue(division.pending)
        val invalid = division.press("0")
        assertNull(invalid.value)
        assertEquals("除数不能为零", invalid.error)
        assertEquals("7", invalid.press("⌫").press("2").press("=").text)
        assertEquals("0.3", invalid.press("C").press(".").press(".").press("3").text)
    }

    @Test
    fun bundledSnapshotHasDefaultCurrenciesAndCanBeReplacedSafely() {
        val json = File("src/main/assets/fallback.json").readText()
        val rates = requireNotNull(RateParser.backup(json))
        assertTrue(rates.rates.keys.containsAll(defaultCodes))
        assertTrue(rates.rates.keys.intersect(currencyCatalog.keys).size >= 150)
        val bundled = RateSnapshot(rates, RateSource.BUNDLED)
        val current = RateSnapshot(rates, RateSource.PRIMARY, fetchedAt = 10_000L)
        val missing = current.copy(table = rates.copy(rates = rates.rates - "JPY"))
        assertFalse(missing.canReplace(bundled, "JPY"))
        assertTrue(missing.canReplace(bundled, "CNY"))
        assertFalse(current.copy(table = rates.copy(date = "2000-01-01")).canReplace(current, "CNY"))
        assertTrue(bundled.needsRefresh(1L))
        assertFalse(current.needsRefresh(3_609_999L))
        assertTrue(current.needsRefresh(3_610_000L))
    }
}
