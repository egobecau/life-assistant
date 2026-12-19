package com.egobecau.lifeassistant.core.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

class RateParserTest {

    private val validPrimary = """
        {
          "result": "success",
          "provider": "https://www.exchangerate-api.com",
          "time_last_update_unix": 1700000000,
          "time_last_update_utc": "Tue, 14 Nov 2023 22:13:20 +0000",
          "time_next_update_unix": 1700086400,
          "time_next_update_utc": "Wed, 15 Nov 2023 22:13:20 +0000",
          "base_code": "USD",
          "rates": {
            "USD": 1,
            "CNY": 7.2,
            "JPY": 160,
            "EUR": 0.92,
            "HKD": 7.8
          }
        }
    """.trimIndent()

    private fun buildPrimary(
        result: String? = "\"success\"",
        baseCode: String? = "\"USD\"",
        timeLastUnix: String? = "1700000000",
        timeLastUtc: String? = null,
        timeNextUnix: String? = "1700086400",
        date: String? = null,
        rates: String? = """{"USD": 1, "CNY": 7.2, "JPY": 160}""",
    ): String {
        val fields = mutableListOf<String>()
        result?.let { fields.add("\"result\": $it") }
        baseCode?.let { fields.add("\"base_code\": $it") }
        timeLastUnix?.let { fields.add("\"time_last_update_unix\": $it") }
        timeLastUtc?.let { fields.add("\"time_last_update_utc\": $it") }
        timeNextUnix?.let { fields.add("\"time_next_update_unix\": $it") }
        date?.let { fields.add("\"date\": $it") }
        rates?.let { fields.add("\"rates\": $it") }
        return fields.joinToString(separator = ",", prefix = "{", postfix = "}")
    }

    private fun buildBackup(
        date: String? = "\"2026-12-14\"",
        usd: String? = """{"usd": 1, "cny": 7.2, "jpy": 160}""",
        extra: String? = null,
    ): String {
        val fields = mutableListOf<String>()
        extra?.let { fields.add(it) }
        date?.let { fields.add("\"date\": $it") }
        usd?.let { fields.add("\"usd\": $it") }
        return fields.joinToString(separator = ",", prefix = "{", postfix = "}")
    }

    private fun requireParsed(parsed: ParsedRates?): ParsedRates =
        parsed ?: throw AssertionError("expected parsed rates but was null")

    private fun assertBigDecimalEquals(expected: String, actual: BigDecimal?, label: String = "") {
        val value = actual ?: throw AssertionError("$label expected $expected but was null")
        assertEquals("$label expected $expected but was $value", 0, expected.toBigDecimal().compareTo(value))
    }

    // --- primary (open.er-api) ---

    @Test
    fun primaryParsesValidOpenErApiPayload() {
        val parsed = requireParsed(RateParser.primary(validPrimary))
        assertEquals("2023-11-14", parsed.date)
        assertEquals(1700086400L, parsed.nextUpdateSeconds)
        assertEquals(setOf("USD", "CNY", "JPY", "EUR", "HKD"), parsed.rates.keys)
        assertBigDecimalEquals("1", parsed.rates["USD"])
        assertBigDecimalEquals("7.2", parsed.rates["CNY"])
        assertBigDecimalEquals("160", parsed.rates["JPY"])
        assertBigDecimalEquals("0.92", parsed.rates["EUR"])
        assertBigDecimalEquals("7.8", parsed.rates["HKD"])
    }

    @Test
    fun primaryNormalizesCodesCaseInsensitivelyAndKeepsPrecision() {
        val json = buildPrimary(
            rates = """{"usd": 1, "cny": 7.2, "eUr": 0.92, "JPY": 160.12345678901234567890123456789}"""
        )
        val parsed = requireParsed(RateParser.primary(json))
        assertEquals(setOf("USD", "CNY", "EUR", "JPY"), parsed.rates.keys)
        assertEquals(BigDecimal("160.12345678901234567890123456789"), parsed.rates["JPY"])
        assertBigDecimalEquals("7.2", parsed.rates["CNY"])
    }

    @Test
    fun primaryFiltersInvalidRateEntries() {
        val json = buildPrimary(
            rates = """{
                "USD": 1, "CNY": 7.2,
                "ZERO": 0, "NEG": -3.5, "TXT": "7.5", "BOOL": true,
                "NOTHING": null, "ARR": [1], "OBJ": {"rate": 1}
            }"""
        )
        val parsed = requireParsed(RateParser.primary(json))
        assertEquals(setOf("USD", "CNY"), parsed.rates.keys)
    }

    @Test
    fun primaryRequiresSuccessStatus() {
        assertNull(RateParser.primary("""{"result":"error","error-type":"unsupported-code"}"""))
        assertNull(RateParser.primary(buildPrimary(result = null)))
        assertNull(RateParser.primary(buildPrimary(result = "\"error\"")))
        assertNull(RateParser.primary(buildPrimary(result = "1")))
    }

    @Test
    fun primaryRequiresUsdBase() {
        assertNull(RateParser.primary(buildPrimary(baseCode = null)))
        assertNull(RateParser.primary(buildPrimary(baseCode = "\"EUR\"")))
        assertNull(RateParser.primary(buildPrimary(baseCode = "null")))

        val parsed = requireParsed(RateParser.primary(buildPrimary(baseCode = "\"usd\"")))
        assertEquals("2023-11-14", parsed.date)
    }

    @Test
    fun primaryRequiresUsdRateEqualToOne() {
        assertNull(RateParser.primary(buildPrimary(rates = """{"CNY": 7.2, "JPY": 160}""")))
        assertNull(RateParser.primary(buildPrimary(rates = """{"USD": 0, "CNY": 7.2}""")))
        assertNull(RateParser.primary(buildPrimary(rates = """{"USD": -1, "CNY": 7.2}""")))
        assertNull(RateParser.primary(buildPrimary(rates = """{"USD": 2, "CNY": 7.2}""")))
        assertNull(RateParser.primary(buildPrimary(rates = """{"USD": "1", "CNY": 7.2}""")))
        assertNull(RateParser.primary(buildPrimary(rates = "[1, 2]")))
        assertNull(RateParser.primary(buildPrimary(rates = null)))
    }

    @Test
    fun primaryDerivesUtcDateWithFallbacks() {
        assertEquals("2023-11-14", requireParsed(RateParser.primary(buildPrimary())).date)

        val fromUtcString = buildPrimary(
            timeLastUnix = null,
            timeLastUtc = "\"Fri, 27 Mar 2020 00:00:01 +0000\"",
        )
        assertEquals("2020-03-27", requireParsed(RateParser.primary(fromUtcString)).date)

        val fromGmtString = buildPrimary(
            timeLastUnix = null,
            timeLastUtc = "\"Tue, 14 Nov 2023 22:13:20 GMT\"",
        )
        assertEquals("2023-11-14", requireParsed(RateParser.primary(fromGmtString)).date)

        val fromIsoDate = buildPrimary(timeLastUnix = null, date = "\"2023-11-13\"")
        assertEquals("2023-11-13", requireParsed(RateParser.primary(fromIsoDate)).date)

        assertNull(RateParser.primary(buildPrimary(timeLastUnix = null)))
        assertNull(RateParser.primary(buildPrimary(timeLastUnix = "0")))
        assertNull(RateParser.primary(buildPrimary(timeLastUnix = null, date = "\"2023-2-3\"")))
        assertNull(RateParser.primary(buildPrimary(timeLastUnix = null, date = "\"2023-02-30\"")))
        assertNull(RateParser.primary(buildPrimary(timeLastUnix = null, date = "\"2023-11-14T00:00:00Z\"")))
    }

    @Test
    fun primaryHandlesNextUpdateField() {
        assertNull(requireParsed(RateParser.primary(buildPrimary(timeNextUnix = null))).nextUpdateSeconds)
        assertNull(requireParsed(RateParser.primary(buildPrimary(timeNextUnix = "0"))).nextUpdateSeconds)
        assertNull(requireParsed(RateParser.primary(buildPrimary(timeNextUnix = "-5"))).nextUpdateSeconds)
        assertNull(requireParsed(RateParser.primary(buildPrimary(timeNextUnix = "\"soon\""))).nextUpdateSeconds)
        assertEquals(1700086400L, requireParsed(RateParser.primary(buildPrimary())).nextUpdateSeconds)
    }

    @Test
    fun primaryRejectsMalformedJsonAndWrongShapes() {
        assertNull(RateParser.primary(""))
        assertNull(RateParser.primary("   "))
        assertNull(RateParser.primary("not json"))
        assertNull(RateParser.primary("{"))
        assertNull(RateParser.primary("[]"))
        assertNull(RateParser.primary("\"text\""))
        assertNull(RateParser.primary("123"))
        assertNull(RateParser.primary("null"))
        assertNull(RateParser.primary(validPrimary.dropLast(1)))
        assertNull(RateParser.backup(validPrimary))
    }

    // --- backup (currency-api / bundled snapshot) ---

    @Test
    fun backupParsesValidCurrencyApiPayload() {
        val json = """
            {
              "date": "2026-12-14",
              "usd": {
                "usd": 1,
                "cny": 7.2,
                "jpy": 160,
                "eur": 0.92,
                "hkd": 7.8,
                "1inch": 0.29,
                "xau": 0.0005
              }
            }
        """.trimIndent()
        val parsed = requireParsed(RateParser.backup(json))
        assertEquals("2026-12-14", parsed.date)
        assertNull(parsed.nextUpdateSeconds)
        assertEquals(setOf("USD", "CNY", "JPY", "EUR", "HKD", "1INCH", "XAU"), parsed.rates.keys)
        assertEquals(BigDecimal("0.29"), parsed.rates["1INCH"])
        assertBigDecimalEquals("1", parsed.rates["USD"])
        assertBigDecimalEquals("160", parsed.rates["JPY"])
        assertBigDecimalEquals("0.0005", parsed.rates["XAU"])
    }

    @Test
    fun backupAcceptsBundledSnapshotWithExtraFieldsAndUppercaseKeys() {
        val json = buildBackup(
            usd = """{"USD": 1, "CNY": 7.2, "JPY": 160}""",
            extra = "\"source\": \"bundled\", \"generated_at\": \"2026-12-14T00:00:00Z\"",
        )
        val parsed = requireParsed(RateParser.backup(json))
        assertEquals("2026-12-14", parsed.date)
        assertNull(parsed.nextUpdateSeconds)
        assertEquals(setOf("USD", "CNY", "JPY"), parsed.rates.keys)
    }

    @Test
    fun backupFiltersInvalidEntriesAndKeepsPrecision() {
        val json = buildBackup(
            usd = """{
                "usd": 1,
                "cny": 7.2,
                "jpy": 160.12345678901234567890123456789,
                "zero": 0,
                "neg": -1,
                "txt": "7.5",
                "bool": true,
                "nothing": null,
                "arr": [1],
                "obj": {"rate": 1}
            }"""
        )
        val parsed = requireParsed(RateParser.backup(json))
        assertEquals(setOf("USD", "CNY", "JPY"), parsed.rates.keys)
        assertEquals(BigDecimal("160.12345678901234567890123456789"), parsed.rates["JPY"])
    }

    @Test
    fun backupRequiresValidDate() {
        assertNull(RateParser.backup(buildBackup(date = null)))
        assertNull(RateParser.backup(buildBackup(date = "\"\"")))
        assertNull(RateParser.backup(buildBackup(date = "\"2026-2-3\"")))
        assertNull(RateParser.backup(buildBackup(date = "\"2026-13-01\"")))
        assertNull(RateParser.backup(buildBackup(date = "\"2026-02-30\"")))
        assertNull(RateParser.backup(buildBackup(date = "\"14/12/2026\"")))
        assertNull(RateParser.backup(buildBackup(date = "\"2026-12-14T00:00:00Z\"")))
        assertNull(RateParser.backup(buildBackup(date = "20261214")))
    }

    @Test
    fun backupRequiresUsdObjectAndUsdEqualToOne() {
        assertNull(RateParser.backup(buildBackup(usd = null)))
        assertNull(RateParser.backup(buildBackup(usd = "[]")))
        assertNull(RateParser.backup(buildBackup(usd = "\"usd\"")))
        assertNull(RateParser.backup(buildBackup(usd = """{"cny": 7.2}""")))
        assertNull(RateParser.backup(buildBackup(usd = """{"usd": 0, "cny": 7.2}""")))
        assertNull(RateParser.backup(buildBackup(usd = """{"usd": 2, "cny": 7.2}""")))
        assertNull(RateParser.backup(buildBackup(usd = """{"usd": "1", "cny": 7.2}""")))
    }

    @Test
    fun backupRejectsMalformedJsonAndPrimaryShape() {
        assertNull(RateParser.backup(""))
        assertNull(RateParser.backup("{"))
        assertNull(RateParser.backup("[]"))
        assertNull(RateParser.backup(validPrimary))
    }
}
