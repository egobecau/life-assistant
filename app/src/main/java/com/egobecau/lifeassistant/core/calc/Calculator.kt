package com.egobecau.lifeassistant.core.calc

import java.math.BigDecimal
import java.math.MathContext
import java.util.Locale

private val MATH_CONTEXT: MathContext = MathContext.DECIMAL128

private fun Char.isAsciiWhitespace(): Boolean =
    this == ' ' || this == '\t' || this == '\n' || this == '\r'

/**
 * Pure-Kotlin arithmetic and currency conversion engine.
 *
 * All arithmetic is performed with [MathContext.DECIMAL128]; no conversion goes
 * through `Double`, so callers can keep full precision between UI actions and
 * only round at display time.
 */
object Calculator {

    /**
     * Evaluates a simple ASCII arithmetic expression made of non-negative decimal
     * number literals (digits and an optional ASCII `.`), the binary operators
     * `+`, `-`, `*`, `/`, and unary `+`/`-` signs.
     *
     * Multiplication and division bind tighter than addition and subtraction, so
     * `2 + 3 * 4` evaluates to `14`. Evaluation is left-associative.
     *
     * @return the result, or `null` for an empty expression, a trailing or
     *   malformed operator, invalid characters / number literals, or division by
     *   zero.
     */
    fun evaluate(expression: String): BigDecimal? = Parser(expression).parse()

    /**
     * Converts [amount] from [from] to [to] using a USD-based quote table where
     * `rates[code]` is the number of units of `code` per 1 USD.
     *
     * Currency codes are matched case-insensitively; the result is rounded only
     * by the [MathContext.DECIMAL128] arithmetic, never to display decimals.
     *
     * @return the converted amount, or `null` when either currency is blank,
     *   has no entry in [rates], or has a non-positive rate.
     */
    fun convert(
        amount: BigDecimal,
        from: String,
        to: String,
        rates: Map<String, BigDecimal>,
    ): BigDecimal? {
        val fromCode = normalizeCode(from) ?: return null
        val toCode = normalizeCode(to) ?: return null
        val fromRate = findRate(rates, fromCode) ?: return null
        val toRate = findRate(rates, toCode) ?: return null
        if (fromRate.signum() <= 0 || toRate.signum() <= 0) return null
        if (fromCode == toCode) return amount
        val amountInUsd = amount.divide(fromRate, MATH_CONTEXT)
        return amountInUsd.multiply(toRate, MATH_CONTEXT)
    }

    private fun normalizeCode(code: String): String? =
        code.trim().uppercase(Locale.ROOT).ifEmpty { null }

    private fun findRate(rates: Map<String, BigDecimal>, code: String): BigDecimal? {
        rates[code]?.let { return it }
        return rates.entries.firstOrNull {
            it.key.trim().uppercase(Locale.ROOT) == code
        }?.value
    }

    private class Parser(private val source: String) {
        private var position = 0

        fun parse(): BigDecimal? {
            skipWhitespace()
            if (position >= source.length) return null
            val value = parseExpression() ?: return null
            skipWhitespace()
            return if (position == source.length) value else null
        }

        // expression := term (('+' | '-') term)*
        private fun parseExpression(): BigDecimal? {
            var left = parseTerm() ?: return null
            while (true) {
                skipWhitespace()
                if (position >= source.length) return left
                val operator = source[position]
                if (operator != '+' && operator != '-') return left
                position++
                val right = parseTerm() ?: return null
                left = if (operator == '+') {
                    left.add(right, MATH_CONTEXT)
                } else {
                    left.subtract(right, MATH_CONTEXT)
                }
            }
        }

        // term := factor (('*' | '/') factor)*
        private fun parseTerm(): BigDecimal? {
            var left = parseFactor() ?: return null
            while (true) {
                skipWhitespace()
                if (position >= source.length) return left
                val operator = source[position]
                if (operator != '*' && operator != '/') return left
                position++
                val right = parseFactor() ?: return null
                left = if (operator == '*') {
                    left.multiply(right, MATH_CONTEXT)
                } else {
                    if (right.signum() == 0) return null
                    left.divide(right, MATH_CONTEXT)
                }
            }
        }

        // factor := ('+' | '-')* number
        private fun parseFactor(): BigDecimal? {
            skipWhitespace()
            var negative = false
            while (position < source.length) {
                when (source[position]) {
                    '-' -> {
                        negative = !negative
                        position++
                        skipWhitespace()
                    }
                    '+' -> {
                        position++
                        skipWhitespace()
                    }
                    else -> break
                }
            }

            val start = position
            var digitCount = 0
            var dotSeen = false
            while (position < source.length) {
                val current = source[position]
                when {
                    current in '0'..'9' -> {
                        digitCount++
                        position++
                    }
                    current == '.' -> {
                        if (dotSeen) return null
                        dotSeen = true
                        position++
                    }
                    else -> break
                }
            }
            if (digitCount == 0) return null

            val number = try {
                BigDecimal(source.substring(start, position))
            } catch (_: NumberFormatException) {
                return null
            }
            return if (negative) number.negate() else number
        }

        private fun skipWhitespace() {
            while (position < source.length && source[position].isAsciiWhitespace()) {
                position++
            }
        }
    }
}
