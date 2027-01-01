package com.egobecau.lifeassistant.core.data

import android.content.Context
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.concurrent.TimeUnit

private val Context.currencyStore by preferencesDataStore(
    name = "currency",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

internal data class UserSettings(
    val codes: List<String> = defaultCodes,
    val base: String = "CNY",
    val theme: String = "SYSTEM",
    val showFlags: Boolean = false,
)

internal enum class RateSource(val label: String) {
    PRIMARY("ExchangeRate-API"),
    BACKUP("Currency API"),
    BUNDLED("内置 · Currency API"),
}

internal data class RateSnapshot(
    val table: ParsedRates,
    val source: RateSource,
    val fetchedAt: Long = 0L,
    val cached: Boolean = false,
) {
    fun needsRefresh(now: Long): Boolean =
        fetchedAt == 0L || now < fetchedAt || now - fetchedAt >= TimeUnit.HOURS.toMillis(1)

    fun canReplace(previous: RateSnapshot, base: String): Boolean =
        base in table.rates && (base !in previous.table.rates || table.date >= previous.table.date)
}

private object Keys {
    val codes = stringPreferencesKey("codes")
    val base = stringPreferencesKey("base")
    val theme = stringPreferencesKey("theme")
    val showFlags = booleanPreferencesKey("show_flags")
    val payload = stringPreferencesKey("rates")
    val provider = stringPreferencesKey("provider")
    val fetched = longPreferencesKey("fetched")
    val retryPrimaryAt = longPreferencesKey("retry_primary_at")
}

internal class CurrencyRepository(private val context: Context) {
    private val store = context.currencyStore
    private var primaryRetryAt = 0L
    private val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(4, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .callTimeout(8, TimeUnit.SECONDS)
            .build()
    }

    suspend fun load(): Pair<UserSettings, RateSnapshot> = withContext(Dispatchers.IO) {
        val preferences = try {
            store.data.first()
        } catch (_: IOException) {
            emptyPreferences()
        }
        primaryRetryAt = preferences[Keys.retryPrimaryAt] ?: 0L
        val codes = preferences[Keys.codes].orEmpty().split(',')
            .filter { it in currencyCatalog }.distinct().ifEmpty { defaultCodes }
        val settings = UserSettings(
            codes = codes,
            base = preferences[Keys.base]?.takeIf { it in codes } ?: codes.first(),
            theme = preferences[Keys.theme] ?: "SYSTEM",
            showFlags = preferences[Keys.showFlags] ?: false,
        )
        val snapshot = cachedSnapshot(preferences) ?: run {
            val bundled = context.assets.open("fallback.json").bufferedReader().use { it.readText() }
            RateSnapshot(checkNotNull(decode(bundled, RateSource.BUNDLED)), RateSource.BUNDLED)
        }
        settings to snapshot
    }

    private fun cachedSnapshot(preferences: Preferences): RateSnapshot? {
        val source = when (preferences[Keys.provider]) {
            RateSource.PRIMARY.name -> RateSource.PRIMARY
            RateSource.BACKUP.name -> RateSource.BACKUP
            else -> return null
        }
        val payload = preferences[Keys.payload] ?: return null
        val fetched = preferences[Keys.fetched] ?: return null
        val rates = decode(payload, source) ?: return null
        return RateSnapshot(rates, source, fetched, cached = true)
    }

    suspend fun saveSettings(settings: UserSettings) {
        store.edit { prefs ->
            prefs[Keys.codes] = settings.codes.joinToString(",")
            prefs[Keys.base] = settings.base
            prefs[Keys.theme] = settings.theme
            prefs[Keys.showFlags] = settings.showFlags
        }
    }

    // Keep each response intact so a restart restores rates and provenance together.
    suspend fun refresh(previous: RateSnapshot, currentBase: () -> String): RateSnapshot? {
        val endpoints = listOf(
            RateSource.PRIMARY to "https://open.er-api.com/v6/latest/USD",
            RateSource.BACKUP to "https://cdn.jsdelivr.net/npm/@fawazahmed0/currency-api@latest/v1/currencies/usd.json",
        )
        for ((source, url) in endpoints) {
            if (source == RateSource.PRIMARY && System.currentTimeMillis() < primaryRetryAt) continue
            val result = withContext(Dispatchers.IO) { download(source, url) }
            if (result == null) {
                if (source == RateSource.PRIMARY && primaryRetryAt > System.currentTimeMillis()) {
                    store.edit { it[Keys.retryPrimaryAt] = primaryRetryAt }
                }
                continue
            }
            val (response, payload) = result
            if (!response.canReplace(previous, currentBase())) continue
            store.edit { prefs ->
                prefs[Keys.provider] = source.name
                prefs[Keys.payload] = payload
                prefs[Keys.fetched] = response.fetchedAt
            }
            return response
        }
        return null
    }

    private fun download(source: RateSource, url: String): Pair<RateSnapshot, String>? {
        val request = Request.Builder().url(url).build()
        try {
            client.newCall(request).execute().use { response ->
                if (response.code == 429 && source == RateSource.PRIMARY) {
                    primaryRetryAt = System.currentTimeMillis() + TimeUnit.MINUTES.toMillis(20)
                }
                if (!response.isSuccessful) return null
                val payload = response.body?.string() ?: return null
                val table = decode(payload, source) ?: return null
                if (table.date > LocalDate.now(ZoneOffset.UTC).plusDays(1).toString()) return null
                return RateSnapshot(table, source, System.currentTimeMillis()) to payload
            }
        } catch (_: IOException) {
            return null
        }
    }

    private fun decode(payload: String, source: RateSource): ParsedRates? {
        val parsed = when (source) {
            RateSource.PRIMARY -> RateParser.primary(payload)
            RateSource.BACKUP, RateSource.BUNDLED -> RateParser.backup(payload)
        } ?: return null
        val quotes = parsed.rates.filter { (code, value) ->
            code in currencyCatalog && value.scale() in -20..32 && value.precision() <= 40
        }
        if ("USD" !in quotes || quotes.size < 2) return null
        return parsed.copy(rates = quotes)
    }
}
