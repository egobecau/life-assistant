package com.egobecau.lifeassistant.core.calc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.math.MathContext

class CalculatorTest {

    private val mc = MathContext.DECIMAL128

    private val rates = mapOf(
        "USD" to BigDecimal("1"),
        "CNY" to BigDecimal("7.2"),
        "JPY" to BigDecimal("160"),
        "EUR" to BigDecimal("0.92"),
        "HKD" to BigDecimal("7.8"),
    )

    private fun assertDecimal(expected: String, actual: BigDecimal?, label: String = "") {
        val value = actual ?: throw AssertionError("$label expected $expected but was null")
        assertEquals("$label expected $expected but was $value", 0, expected.toBigDecimal().compareTo(value))
    }

    private fun assertEvaluates(expected: String, expression: String) {
        assertDecimal(expected, Calculator.evaluate(expression), "expression '$expression'")
    }

    private fun assertInvalid(expression: String) {
        assertNull("expected null for '$expression'", Calculator.evaluate(expression))
    }

    // --- evaluate: basics & precedence ---

    @Test
    fun evaluateBasicOperators() {
        assertEvaluates("3", "1+2")
        assertEvaluates("6", "10-4")
        assertEvaluates("42", "6*7")
        assertEvaluates("2.5", "10/4")
        assertEvaluates("0", "0+0")
        assertEvaluates("-5", "0-5")
    }

    @Test
    fun evaluateUsesStandardPrecedence() {
        assertEvaluates("14", "2 + 3 * 4")
        assertEvaluates("14", "2+3*4")
        assertEvaluates("10", "2 * 3 + 4")
        assertEvaluates("7", "10 - 6 / 2")
        assertEvaluates("7", "2 + 3 * 4 - 7")
        assertEvaluates("5", "1 + 2 * 3 - 4 / 2")
        assertEvaluates("24", "2 * 3 * 4")
    }

    @Test
    fun evaluateIsLeftAssociativeWithinSamePrecedence() {
        assertEvaluates("5", "10 - 3 - 2")
        assertEvaluates("1", "8 / 4 / 2")
        assertEvaluates("1", "20 / 5 / 4")
        assertEvaluates("-4", "2 - 3 - 3")
    }

    @Test
    fun evaluateDecimalAndLeadingDotLiterals() {
        assertEvaluates("0.3", "0.1 + 0.2")
        assertEvaluates("0.75", ".5 + .25")
        assertEvaluates("10", "5. * 2")
        assertEvaluates("3.0", "1.5 * 2.0")
        assertEvaluates("1", "0.001 * 1000")
        assertEvaluates("0.5", "1 / 2")
        assertEvaluates("0.25", ".5 / 2")
        assertEvaluates("5", "5.")
    }

    @Test
    fun evaluateNegativeNumbers() {
        assertEvaluates("-5", "-5")
        assertEvaluates("-2", "-5 + 3")
        assertEvaluates("-10", "5 * -2")
        assertEvaluates("-2.5", "5 / -2")
        assertEvaluates("5", "2 - -3")
        assertEvaluates("-1", "2 + -3")
        assertEvaluates("6", "-2 * -3")
        assertEvaluates("7", "+7")
        assertEvaluates("-2", "-.5 * 4")
        assertEvaluates("5", "--5")
        assertEvaluates("5", "2++3")
        assertEvaluates("-1", "2+-3")
    }

    @Test
    fun evaluateIgnoresAsciiWhitespace() {
        assertEvaluates("7", " 1 + 2 * 3 ")
        assertEvaluates("8", "\t4 * 2\n")
        assertEvaluates("-2", "  -10 / 5  ")
    }

    @Test
    fun evaluateLargeValuesWithoutDoubleRounding() {
        assertEvaluates("199999999999999999998", "99999999999999999999 * 2")
        assertEvaluates("12345678901234567891", "12345678901234567890 + 1")
        assertEvaluates("0.1234567890123456789012345678901234", "0.1234567890123456789012345678901234")
    }

    // --- evaluate: precision ---

    @Test
    fun evaluateDivisionUsesDecimal128() {
        val oneThird = BigDecimal.ONE.divide(BigDecimal(3), mc)
        assertDecimal(oneThird.toPlainString(), Calculator.evaluate("1 / 3"), "1/3")
        val expected = oneThird.multiply(BigDecimal(3), mc)
        val chained = Calculator.evaluate("1 / 3 * 3")
        assertDecimal(expected.toPlainString(), chained, "1/3*3")
        assertTrue(chained != null && chained.compareTo(BigDecimal.ONE) != 0)
    }

    // --- evaluate: null cases ---

    @Test
    fun evaluateReturnsNullOnDivisionByZero() {
        assertInvalid("1/0")
        assertInvalid("1 / 0.0")
        assertInvalid("0/0")
        assertInvalid("5 / 0 + 2")
        assertInvalid("1 / -0")
        assertInvalid("1 / (2 - 2)")
    }

    @Test
    fun evaluateReturnsNullForEmptyInput() {
        assertInvalid("")
        assertInvalid("   ")
        assertInvalid("\t\n")
    }

    @Test
    fun evaluateReturnsNullForIncompleteExpressions() {
        assertInvalid("2+")
        assertInvalid("2-")
        assertInvalid("2*")
        assertInvalid("2/")
        assertInvalid("2 + ")
        assertInvalid("-")
        assertInvalid("+")
        assertInvalid(".")
        assertInvalid("-.")
        assertInvalid("1/3+")
    }

    @Test
    fun evaluateReturnsNullForMalformedExpressions() {
        assertInvalid("1..2")
        assertInvalid("1.2.3")
        assertInvalid("2**3")
        assertInvalid("2//3")
        assertInvalid("2+*3")
        assertInvalid("1 2")
        assertInvalid("abc")
        assertInvalid("1e3")
        assertInvalid("2^3")
        assertInvalid("(2+3)")
        assertInvalid("2,5")
        assertInvalid("2.5%")
        assertInvalid("１２＋３")
        assertInvalid("1+2;")
        assertInvalid("NaN")
    }

    // --- convert ---

    @Test
    fun convertViaUsdBase() {
        assertDecimal("720", Calculator.convert(BigDecimal("100"), "USD", "CNY", rates), "100 USD->CNY")
        assertDecimal("0.00625", Calculator.convert(BigDecimal.ONE, "JPY", "USD", rates), "1 JPY->USD")
        assertDecimal("45", Calculator.convert(BigDecimal("1000"), "JPY", "CNY", rates), "1000 JPY->CNY")
        assertDecimal("100", Calculator.convert(BigDecimal("100"), "CNY", "CNY", rates), "100 CNY->CNY")
        assertDecimal("0", Calculator.convert(BigDecimal.ZERO, "USD", "JPY", rates), "0 USD->JPY")
        assertDecimal("-72", Calculator.convert(BigDecimal("-10"), "USD", "CNY", rates), "-10 USD->CNY")
    }

    @Test
    fun convertIsCaseInsensitive() {
        assertDecimal("720", Calculator.convert(BigDecimal("100"), "usd", "cny", rates), "lower case codes")
        val lowerCaseMap = mapOf("usd" to BigDecimal("1"), "cny" to BigDecimal("7.2"))
        assertDecimal("72", Calculator.convert(BigDecimal("10"), "USD", "CNY", lowerCaseMap), "lower case map keys")
    }

    @Test
    fun convertKeepsPrecisionBetweenRoundTrips() {
        val usd = Calculator.convert(BigDecimal.ONE, "JPY", "USD", rates)
        val back = Calculator.convert(usd ?: BigDecimal.ZERO, "USD", "JPY", rates)
        assertDecimal("1", back, "1 JPY -> USD -> JPY")
    }

    @Test
    fun convertUsesDecimal128ForRepeatingCrossRates() {
        val expected = BigDecimal("100").divide(BigDecimal("7.2"), mc).multiply(BigDecimal("160"), mc)
        val actual = Calculator.convert(BigDecimal("100"), "CNY", "JPY", rates)
        assertDecimal(expected.toPlainString(), actual, "100 CNY->JPY")
    }

    @Test
    fun convertReturnsNullForMissingRates() {
        assertNull(Calculator.convert(BigDecimal("100"), "USD", "GBP", rates))
        assertNull(Calculator.convert(BigDecimal("100"), "GBP", "USD", rates))
        assertNull(Calculator.convert(BigDecimal("100"), "USD", "USD", emptyMap()))
        assertNull(Calculator.convert(BigDecimal("100"), "  ", "USD", rates))
        assertNull(Calculator.convert(BigDecimal("100"), "USD", "", rates))
    }

    @Test
    fun convertReturnsNullForNonPositiveRates() {
        val zeroCny = mapOf("USD" to BigDecimal("1"), "CNY" to BigDecimal.ZERO)
        assertNull(Calculator.convert(BigDecimal("100"), "USD", "CNY", zeroCny))
        assertNull(Calculator.convert(BigDecimal("100"), "CNY", "USD", zeroCny))

        val negativeJpy = mapOf("USD" to BigDecimal("1"), "JPY" to BigDecimal("-160"))
        assertNull(Calculator.convert(BigDecimal("100"), "USD", "JPY", negativeJpy))
        assertNull(Calculator.convert(BigDecimal("100"), "JPY", "USD", negativeJpy))
    }
}
