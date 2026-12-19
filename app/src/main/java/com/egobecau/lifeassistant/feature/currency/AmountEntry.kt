package com.egobecau.lifeassistant.feature.currency

import com.egobecau.lifeassistant.core.calc.Calculator
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

private const val operators = "+-*/"

internal data class AmountEntry(
    val text: String = "100",
    val overwrite: Boolean = true,
) {
    val pending: Boolean get() = text.last() in operators
    val value: BigDecimal? = Calculator.evaluate(text)
    val error: String? get() = when {
        pending -> "请补全算式"
        value == null -> "除数不能为零"
        else -> null
    }

    // Keep all significant digits in text; only shorten the carried operand on screen.
    val display: String get() {
        val firstEnd = text.indexOfAny(operators.toCharArray(), startIndex = 1)
            .takeIf { it >= 0 } ?: text.length
        val first = text.substring(0, firstEnd)
        val shown = if (first.length > 18) {
            first.toBigDecimal().round(MathContext(12)).stripTrailingZeros().toPlainString()
        } else first
        return (shown + text.substring(firstEnd)).replace('*', '×').replace('/', '÷')
    }

    fun press(key: String): AmountEntry {
        val c = key.singleOrNull() ?: return this
        return when (c) {
            'C' -> AmountEntry("0")
            '⌫' -> {
                val shortened = (if (overwrite) display else text).dropLast(1)
                AmountEntry(shortened.takeUnless { it.isBlank() || it == "-" } ?: "0", false)
            }
            '=' -> value?.let(::fromValue) ?: this
            '×', '÷', '+', '-', '*', '/' -> {
                val operator = when (c) {
                    '×' -> '*'
                    '÷' -> '/'
                    else -> c
                }
                val left = if (pending) text.dropLast(1) else text
                if (left.length >= 120) this else AmountEntry(left + operator, false)
            }
            in '0'..'9', '.' -> appendDigit(c)
            else -> this
        }
    }

    private fun appendDigit(digit: Char): AmountEntry {
        val expression = if (overwrite) "" else text
        val start = expression.indexOfLast { it in operators } + 1
        val number = expression.substring(start)
        if (expression.length >= 128) return this
        if (digit == '.') {
            if ('.' in number) return this
            return AmountEntry(expression + if (number.isEmpty()) "0." else ".", false)
        }
        if (number.count { it.isDigit() } >= 15) return this
        val prefix = if (number == "0") expression.dropLast(1) else expression
        return AmountEntry(prefix + digit, false)
    }

    companion object {
        fun fromValue(value: BigDecimal) = AmountEntry(value.stripTrailingZeros().toPlainString())
    }
}

internal class MoneyFormat {
    private val symbols = DecimalFormatSymbols.getInstance(Locale.US)
    private val decimal = DecimalFormat("#,##0.00", symbols)
    private val whole = DecimalFormat("#,##0", symbols)

    fun amount(code: String, value: BigDecimal): String {
        val format = if (code == "JPY" || code == "KRW") whole else decimal
        val rounded = value.setScale(format.maximumFractionDigits, RoundingMode.HALF_EVEN)
        return format.format(rounded)
    }

    fun unit(value: BigDecimal): String =
        value.round(MathContext(6, RoundingMode.HALF_EVEN)).stripTrailingZeros().toPlainString()
}
