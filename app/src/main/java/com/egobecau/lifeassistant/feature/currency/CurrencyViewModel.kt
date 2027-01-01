package com.egobecau.lifeassistant.feature.currency

import android.app.Application
import android.net.ConnectivityManager
import android.net.Network
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.egobecau.lifeassistant.core.calc.Calculator
import com.egobecau.lifeassistant.core.settlement.*
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import java.time.LocalDate
import java.util.UUID
import com.egobecau.lifeassistant.core.data.CurrencyRepository
import com.egobecau.lifeassistant.core.data.RateSnapshot
import com.egobecau.lifeassistant.core.data.RateSource
import com.egobecau.lifeassistant.core.data.UserSettings
import com.egobecau.lifeassistant.core.data.currencyCatalog
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.IOException
import java.math.BigDecimal
import java.util.concurrent.TimeUnit

class CurrencyViewModel(
    application: Application,
    private val savedState: SavedStateHandle,
) : AndroidViewModel(application), CurrencyActions {
    private val repository = CurrencyRepository(application)
    private val connectivity = application.getSystemService(ConnectivityManager::class.java)
    private val format = MoneyFormat()
    private val mutableState = MutableStateFlow(CurrencyUiState(refreshing = true))
    val state = mutableState.asStateFlow()

    private var settings = UserSettings()
    private var input = AmountEntry()
    private lateinit var snapshot: RateSnapshot
    private var catalog = emptyMap<String, CurrencyItem>()
    private var online = false
    private var refreshing = false
    private var message: String? = null
    private var retryAt = 0L
    private var fees = savedState.get<String>("fees")?.let {
        SettlementCodec.lines(Json.parseToJsonElement(it).jsonArray)
    }.orEmpty()

    internal val currentRates get() = snapshot.table.rates
    internal fun currentItem() = SettlementItem(UUID.randomUUID().toString(), "", settings.base, input.text, fees)

    private fun changeFees(updated: List<FeeLine>) {
        fees = updated
        savedState["fees"] = SettlementCodec.fees(updated).toString()
        if (::snapshot.isInitialized) publish()
    }

    override fun applyTemplate(template: String, options: Map<String, String>) =
        changeFees(fees.withTemplate(template, options))

    override fun updateFee(fee: FeeLine) = changeFees(fees.update(fee))
    override fun removeFee(feeId: String) = changeFees(fees.without(feeId))
    override fun resetFee(feeId: String) = changeFees(fees.map {
        if (it.id == feeId) Rules.restore(it, LocalDate.now()) else it
    })

    init {
        viewModelScope.launch {
            val (stored, rates) = repository.load()
            settings = stored
            if (savedState.get<String>("base") == stored.base) {
                savedState.get<String>("expression")?.let { text ->
                    input = AmountEntry(text, savedState["overwrite"] ?: false)
                }
            }
            applySnapshot(rates)
            publish()
        }
    }

    private fun applySnapshot(rates: RateSnapshot) {
        snapshot = rates
        catalog = currencyCatalog.mapValues { (code, info) ->
            CurrencyItem(code, info.name, info.flag, info.symbol, code in rates.table.rates)
        }
    }

    /** The activity starts this collection only while the app is visible. */
    suspend fun monitorRates() {
        state.first { it.rows.isNotEmpty() }
        callbackFlow {
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    trySend(true)
                }

                override fun onLost(network: Network) {
                    trySend(connectivity.activeNetwork != null)
                }
            }
            connectivity.registerDefaultNetworkCallback(callback)
            trySend(connectivity.activeNetwork != null)
            awaitClose { connectivity.unregisterNetworkCallback(callback) }
        }.distinctUntilChanged().collectLatest { connected ->
            online = connected
            if (!connected) {
                message = "网络不可用，当前使用离线汇率"
                publish()
                return@collectLatest
            }
            message = null
            publish()
            retryAt = 0L
            while (true) {
                val now = System.currentTimeMillis()
                if (now >= retryAt && snapshot.needsRefresh(now)) refresh()
                delay(TimeUnit.MINUTES.toMillis(1))
            }
        }
    }

    override fun refresh() {
        if (!::snapshot.isInitialized || refreshing) return
        if (!online) {
            message = "网络不可用，当前使用离线汇率"
            publish()
            return
        }
        refreshing = true
        message = null
        publish()
        viewModelScope.launch {
            try {
                val updated = repository.refresh(snapshot) { settings.base }
                if (updated != null && updated.canReplace(snapshot, settings.base)) {
                    applySnapshot(updated)
                    retryAt = 0L
                } else {
                    message = "暂时无法更新，已保留原汇率"
                    retryAt = System.currentTimeMillis() + TimeUnit.MINUTES.toMillis(10)
                }
            } catch (_: IOException) {
                message = "汇率保存失败，已保留原汇率"
                retryAt = System.currentTimeMillis() + TimeUnit.MINUTES.toMillis(10)
            } finally {
                refreshing = false
                publish()
            }
        }
    }

    override fun key(value: String) {
        if (!::snapshot.isInitialized) return
        input = input.press(value)
        publish(if (value == "=") input.error else null)
    }

    override fun selectBase(code: String) {
        if (code == settings.base || code !in settings.codes || catalog[code]?.available != true) return
        if (!changeBase(code)) return
        persist(settings.copy(base = code))
    }

    private fun changeBase(code: String): Boolean {
        val amount = input.value
        if (amount == null) {
            publish(input.error)
            return false
        }
        val rates = snapshot.table.rates
        if (settings.base !in rates) {
            // The previous unit has no quote. Explicitly selecting a new unit starts fresh.
            input = AmountEntry("0")
        } else {
            val converted = Calculator.convert(amount, settings.base, code, rates) ?: return false
            input = AmountEntry.fromValue(converted)
        }
        return true
    }

    override fun add(code: String) {
        if (code in settings.codes || catalog[code]?.available != true) return
        persist(settings.copy(codes = settings.codes + code))
    }

    override fun remove(code: String) {
        if (code !in settings.codes || settings.codes.size == 1) return
        val remaining = settings.codes - code
        val firstAvailable = remaining.firstOrNull { catalog[it]?.available == true } ?: return
        if (code == settings.base) {
            if (!changeBase(firstAvailable)) return
            persist(settings.copy(codes = remaining, base = firstAvailable))
        } else {
            persist(settings.copy(codes = remaining))
        }
    }

    override fun move(code: String, delta: Int) {
        val index = settings.codes.indexOf(code)
        val destination = index + delta
        if (index < 0 || destination !in settings.codes.indices) return
        val codes = settings.codes.toMutableList()
        codes.add(destination, codes.removeAt(index))
        persist(settings.copy(codes = codes))
    }

    override fun setTheme(theme: ThemeMode) {
        if (::snapshot.isInitialized) persist(settings.copy(theme = theme.name))
    }

    override fun setShowFlags(show: Boolean) {
        if (::snapshot.isInitialized) persist(settings.copy(showFlags = show))
    }

    private fun persist(updated: UserSettings) {
        settings = updated
        publish()
        viewModelScope.launch {
            try {
                repository.saveSettings(updated)
            } catch (_: IOException) {
                message = "设置保存失败，请检查存储空间"
                publish()
            }
        }
    }

    private fun publish(validation: String? = null) {
        val base = settings.base
        val rates = snapshot.table.rates
        val error = when {
            base !in rates -> "暂无 $base 汇率，请刷新或选择其他基准重新输入"
            validation != null -> validation
            input.pending -> null
            else -> input.error
        }
        val preview = if (input.pending) Calculator.evaluate(input.text.dropLast(1)) else input.value
        val rows = settings.codes.map { code ->
            val amount = preview?.let { Calculator.convert(it, base, code, rates) }
            val rate = Calculator.convert(BigDecimal.ONE, base, code, rates)
            val hint = when {
                code == base -> "基准币种"
                rate == null -> "暂无汇率"
                else -> "1 $base = ${format.unit(rate)} $code"
            }
            CurrencyRow(
                currency = catalog.getValue(code),
                amount = amount?.let { format.amount(code, it) } ?: "—",
                unitRate = hint,
            )
        }
        val sourceLabel = when {
            snapshot.source == RateSource.BUNDLED -> snapshot.source.label
            !online || snapshot.cached -> "缓存 · ${snapshot.source.label}"
            else -> snapshot.source.label
        }
        val result = if (fees.isEmpty()) null else {
            val sheet = Settlement("", null, base, emptyList(), emptyMap(), snapshot.table.date, 0L, rates)
            sheet.calculate(currentItem(), LocalDate.now(), format)
        }
        mutableState.value = CurrencyUiState(
            fees = result?.rows.orEmpty(),
            feeIssue = result?.issues?.takeIf { it.isNotEmpty() }?.joinToString("；"),
            totalWithFees = result?.total?.let { format.amount(base, it) },
            rows = rows,
            catalog = catalog.values.toList(),
            base = base,
            expression = input.display,
            overwrite = input.overwrite,
            error = error,
            theme = ThemeMode.entries.firstOrNull { it.name == settings.theme } ?: ThemeMode.SYSTEM,
            showFlags = settings.showFlags,
            source = sourceLabel,
            date = snapshot.table.date,
            cached = snapshot.cached || !online,
            attribution = snapshot.source == RateSource.PRIMARY,
            refreshing = refreshing,
            refreshMessage = message,
        )
        savedState["expression"] = input.text
        savedState["overwrite"] = input.overwrite
        savedState["base"] = base
    }
}
