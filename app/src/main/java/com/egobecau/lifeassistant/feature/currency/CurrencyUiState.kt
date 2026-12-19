package com.egobecau.lifeassistant.feature.currency

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class CurrencyItem(
    val code: String,
    val name: String,
    val flag: String,
    val symbol: String,
    val available: Boolean,
)

data class CurrencyRow(
    val currency: CurrencyItem,
    val amount: String, // Formatted for display, or "—".
    val unitRate: String, // e.g. "1 CNY = 20.38 JPY"
)

data class CurrencyUiState(
    val rows: List<CurrencyRow> = emptyList(),
    val catalog: List<CurrencyItem> = emptyList(),
    val base: String = "CNY",
    val expression: String = "100",
    val overwrite: Boolean = true,
    val error: String? = null,
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val source: String = "",
    val date: String = "",
    val cached: Boolean = false,
    val attribution: Boolean = false,
    val refreshing: Boolean = false,
    val refreshMessage: String? = null,
)

interface CurrencyActions {
    /** Single digit or one of . + - × ÷ = C ⌫ */
    fun key(value: String)
    fun selectBase(code: String)
    fun add(code: String)
    fun remove(code: String)
    fun move(code: String, delta: Int)
    fun refresh()
    fun setTheme(theme: ThemeMode)
}
