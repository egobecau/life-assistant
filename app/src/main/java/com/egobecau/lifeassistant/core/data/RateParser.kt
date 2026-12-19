package com.egobecau.lifeassistant.core.data

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.math.BigDecimal
import java.time.DateTimeException
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale

/**
 * Exchange-rate table parsed from one remote or bundled payload.
 *
 * @property rates positive rates keyed by upper-case currency code, quoted as
 *   units of currency per 1 USD. `USD` is always present with value `1`.
 * @property date UTC calendar date (`yyyy-MM-dd`) the rates were published for.
 * @property nextUpdateSeconds optional Unix epoch seconds at which the source
 *   says its data will next change.
 */
data class ParsedRates(
    val rates: Map<String, BigDecimal>,
    val date: String,
    val nextUpdateSeconds: Long?,
)

/**
 * Parsers for the two free exchange-rate payload formats used by the app.
 *
 * Both parsers are defensive: malformed JSON, non-success payloads, missing or
 * non-`1` USD rates, and unusable dates produce `null`; individual entries with
 * missing/zero/negative/non-numeric values are dropped. Values are read from
 * the JSON token text with [BigDecimal] so they never pass through `Double`.
 * Fiat/ISO filtering is deliberately left to the caller.
 */
object RateParser {

    private val ISO_DATE_PATTERN = Regex("""\d{4}-\d{2}-\d{2}""")

    private val RFC_1123_WITH_NUMERIC_OFFSET: DateTimeFormatter =
        DateTimeFormatter.ofPattern("EEE, dd MMM yyyy HH:mm:ss xx", Locale.ENGLISH)

    /**
     * Parses an open.er-api USD payload
     * (`https://open.er-api.com/v6/latest/USD`).
     *
     * Requires `result == "success"`, `base_code == "USD"` (case-insensitive),
     * a `rates` object with a positive `USD` entry equal to `1`, and an update
     * date derived from `time_last_update_unix` (preferred), then
     * `time_last_update_utc`, then a `date` field.
     */
    fun primary(json: String): ParsedRates? {
        val root = parseObject(json) ?: return null
        if (root.stringOrNull("result") != "success") return null
        if (root.stringOrNull("base_code")?.trim()?.uppercase(Locale.ROOT) != "USD") return null
        val ratesObject = root["rates"] as? JsonObject ?: return null
        val rates = parseRates(ratesObject) ?: return null
        val date = root.longOrNull("time_last_update_unix")?.let { utcDateFromEpochSeconds(it) }
            ?: parseRfc1123UtcDate(root.stringOrNull("time_last_update_utc"))
            ?: normalizeIsoDateOrNull(root.stringOrNull("date"))
            ?: return null
        val nextUpdateSeconds = root.longOrNull("time_next_update_unix")?.takeIf { it > 0 }
        return ParsedRates(rates = rates, date = date, nextUpdateSeconds = nextUpdateSeconds)
    }

    /**
     * Parses a currency-api `usd` payload
     * (`.../@fawazahmed0/currency-api@latest/v1/currencies/usd.json`) or a
     * bundled snapshot using the same shape:
     * `{ "date": "yyyy-MM-dd", "usd": { "cny": 7.2, ... } }`.
     *
     * The `usd` map is matched case-insensitively; its keys are normalised to
     * upper case. Requires a valid strict ISO `date` and a positive `USD` entry
     * equal to `1`. Crypto/metals entries are kept for the caller to filter.
     */
    fun backup(json: String): ParsedRates? {
        val root = parseObject(json) ?: return null
        val usdObject = root.entries
            .firstOrNull { it.key.trim().equals("usd", ignoreCase = true) }
            ?.value as? JsonObject
            ?: return null
        val rates = parseRates(usdObject) ?: return null
        val date = normalizeIsoDateOrNull(root.stringOrNull("date")) ?: return null
        val nextUpdateSeconds = (root.longOrNull("time_next_update_unix")
            ?: root.longOrNull("next_update_unix"))
            ?.takeIf { it > 0 }
        return ParsedRates(rates = rates, date = date, nextUpdateSeconds = nextUpdateSeconds)
    }

    private fun parseObject(json: String): JsonObject? {
        if (json.isBlank()) return null
        return try {
            Json.parseToJsonElement(json) as? JsonObject
        } catch (_: SerializationException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    /**
     * Returns upper-case code to positive rate, or `null` when the USD entry is
     * missing, invalid or not equal to `1`.
     */
    private fun parseRates(source: JsonObject): Map<String, BigDecimal>? {
        val rates = LinkedHashMap<String, BigDecimal>()
        for ((rawCode, element) in source) {
            val code = rawCode.trim().uppercase(Locale.ROOT)
            if (code.isEmpty()) continue
            val rate = parsePositiveRate(element) ?: continue
            rates[code] = rate
        }
        val usd = rates["USD"] ?: return null
        if (usd.compareTo(BigDecimal.ONE) != 0) return null
        return rates
    }

    private fun parsePositiveRate(element: JsonElement): BigDecimal? {
        val primitive = element as? JsonPrimitive ?: return null
        if (primitive.isString) return null
        val value = primitive.content.toBigDecimalOrNull() ?: return null
        return value.takeIf { it.signum() > 0 }
    }

    private fun JsonObject.stringOrNull(key: String): String? {
        val primitive = this[key] as? JsonPrimitive ?: return null
        return primitive.takeIf { it.isString }?.content
    }

    private fun JsonObject.longOrNull(key: String): Long? {
        val primitive = this[key] as? JsonPrimitive ?: return null
        if (primitive.isString) return null
        return primitive.content.toLongOrNull()
    }

    private fun utcDateFromEpochSeconds(seconds: Long): String? {
        if (seconds <= 0) return null
        return try {
            Instant.ofEpochSecond(seconds).atOffset(ZoneOffset.UTC).toLocalDate().toString()
        } catch (_: DateTimeException) {
            null
        }
    }

    private fun parseRfc1123UtcDate(text: String?): String? {
        if (text.isNullOrBlank()) return null
        val trimmed = text.trim()
        val date: LocalDate = try {
            OffsetDateTime.parse(trimmed, RFC_1123_WITH_NUMERIC_OFFSET)
                .withOffsetSameInstant(ZoneOffset.UTC)
                .toLocalDate()
        } catch (_: DateTimeParseException) {
            try {
                ZonedDateTime.parse(trimmed, DateTimeFormatter.RFC_1123_DATE_TIME)
                    .withZoneSameInstant(ZoneOffset.UTC)
                    .toLocalDate()
            } catch (_: DateTimeParseException) {
                return null
            }
        }
        return date.toString()
    }

    private fun normalizeIsoDateOrNull(text: String?): String? {
        if (text.isNullOrBlank()) return null
        val trimmed = text.trim()
        if (!ISO_DATE_PATTERN.matches(trimmed)) return null
        return try {
            LocalDate.parse(trimmed, DateTimeFormatter.ISO_LOCAL_DATE).toString()
        } catch (_: DateTimeParseException) {
            null
        }
    }
}
