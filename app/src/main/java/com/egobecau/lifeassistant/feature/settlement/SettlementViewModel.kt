package com.egobecau.lifeassistant.feature.settlement

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.egobecau.lifeassistant.core.settlement.*
import com.egobecau.lifeassistant.feature.currency.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID

class SettlementViewModel(application: Application) : AndroidViewModel(application), SettlementActions {
    private val store = application.getSharedPreferences("settlements-v1", Context.MODE_PRIVATE)
    private val format = MoneyFormat()
    private var currencyPage: CurrencyViewModel? = null
    private var binding: Job? = null
    private var catalog = emptyMap<String, CurrencyItem>()
    private var latest = emptyMap<String, BigDecimal>()
    private var latestDate = ""
    private val records = store.all.mapNotNull { (key, value) ->
        runCatching { key to SettlementCodec.decode(value as String) }.getOrNull()
    }.toMap()
    private val saved = records.filterKeys { it != "draft" }.toMutableMap()
    private var sheet = records["draft"] ?: fresh()
    private var selected = sheet.items.firstOrNull()?.id
    private var overwrite = true
    private var pending: SettlementItem? = null
    private val mutableState = MutableStateFlow(sheet.render(catalog, format))
    val state = mutableState.asStateFlow()

    init { publish() }

    private fun fresh() = Settlement(UUID.randomUUID().toString(), null, "CNY", emptyList(),
        emptyMap(), latestDate, System.currentTimeMillis(), latest)

    fun bind(currency: CurrencyViewModel) {
        if (currencyPage === currency) return
        currencyPage = currency
        binding?.cancel()
        binding = viewModelScope.launch {
            currency.state.collect { ui ->
                if (ui.rows.isEmpty()) return@collect
                val rates = currency.currentRates
                if (latest === rates && latestDate == ui.date) return@collect
                catalog = ui.catalog.associateBy { it.code }
                latest = rates
                latestDate = ui.date
                if (sheet.ruleDate == null) refreshRates() else publish()
            }
        }
    }

    fun refreshRates() {
        if (latest.isNotEmpty()) change(sheet.copy(reference = latest, rateDate = latestDate))
    }

    private fun publish(message: String? = null) {
        val item = sheet.items.find { it.id == selected }
        val summaries = saved.values.sortedByDescending { it.updatedAt }.map {
            SavedSettlementUi(it.id, it.name.orEmpty(), it.render(catalog, format).total + " " + it.target, it.rateDate)
        }
        mutableState.value = sheet.render(catalog, format).copy(selectedId = selected,
            expression = item?.let { AmountEntry(it.expression).display }.orEmpty(),
            message = message, saved = summaries,
            pending = pending?.preview(catalog, format, latest))
    }

    private fun change(next: Settlement, message: String? = null, save: Boolean = false, delete: String? = null) {
        sheet = next.copy(updatedAt = System.currentTimeMillis())
        val encoded = SettlementCodec.encode(sheet)
        val editor = store.edit().putString("draft", encoded)
        if (save) {
            saved[sheet.id] = sheet
            editor.putString(sheet.id, encoded)
        }
        if (delete != null) {
            saved.remove(delete)
            editor.remove(delete)
        }
        editor.apply()
        publish(message)
    }

    private fun edit(id: String, transform: (SettlementItem) -> SettlementItem) {
        pending?.takeIf { it.id == id }?.let {
            pending = transform(it)
            return publish()
        }
        change(sheet.copy(items = sheet.items.map { if (it.id == id) transform(it) else it }))
    }

    private fun add(item: SettlementItem) {
        selected = item.id
        overwrite = true
        change(sheet.copy(items = sheet.items + item))
    }

    override fun addItem(currency: String) =
        add(SettlementItem(UUID.randomUUID().toString(), "", currency, "0", emptyList()))

    override fun startFromCurrencyPage() {
        pending = currencyPage?.currentItem()
        publish()
    }

    override fun confirmPending(note: String) {
        val item = pending ?: return
        pending = null
        add(item.copy(note = note.trim()))
    }

    override fun cancelPending() {
        pending = null
        publish()
    }

    override fun selectItem(id: String) {
        if (sheet.items.none { it.id == id }) return
        selected = id
        overwrite = true
        publish()
    }

    override fun key(value: String) {
        edit(selected ?: return) {
            val entry = AmountEntry(it.expression, overwrite).press(value)
            overwrite = entry.overwrite
            it.copy(expression = entry.text)
        }
    }

    override fun setNote(id: String, note: String) = edit(id) { it.copy(note = note) }
    override fun setItemCurrency(id: String, code: String) = edit(id) { it.copy(currency = code) }
    override fun removeItem(id: String) {
        val rest = sheet.items.filterNot { it.id == id }
        if (selected == id) {
            selected = rest.firstOrNull()?.id
            overwrite = true
        }
        change(sheet.copy(items = rest))
    }

    override fun applyTemplate(itemId: String, template: String, options: Map<String, String>) =
        edit(itemId) { it.copy(fees = it.fees.withTemplate(template, options)) }
    override fun updateFee(itemId: String, fee: FeeLine) = edit(itemId) { it.copy(fees = it.fees.update(fee)) }
    override fun removeFee(itemId: String, feeId: String) = edit(itemId) { it.copy(fees = it.fees.without(feeId)) }
    override fun resetFee(itemId: String, feeId: String) = edit(itemId) { item ->
        // A saved sheet keeps the rules of the day it was saved.
        val date = sheet.ruleDate?.let(LocalDate::parse) ?: LocalDate.now()
        item.copy(fees = item.fees.map { if (it.id == feeId) Rules.restore(it, date) else it })
    }

    override fun setTarget(code: String) {
        val lost = sheet.manualRates.isNotEmpty() && sheet.rate(code) == null
        change(sheet.rebase(code), if (lost) "缺少 $code 汇率，已清除无法换算的手动汇率" else null)
    }

    override fun setManualRate(code: String, rate: BigDecimal?) {
        if (code == sheet.target || (rate != null && rate.signum() <= 0)) return publish("请输入有效的正汇率")
        val updated = if (rate == null) sheet.manualRates - code else sheet.manualRates + (code to rate)
        change(sheet.copy(manualRates = updated, anchor = sheet.anchor?.takeIf { it in updated }))
    }

    override fun save(name: String) {
        if (name.isBlank()) return publish("请输入结算单名称")
        val id = if (sheet.name == name.trim()) sheet.id else UUID.randomUUID().toString()
        val date = LocalDate.now()
        val items = if (sheet.ruleDate != null) sheet.items else sheet.items.map { item ->
            item.copy(fees = item.fees.map { Rules.resolve(it, date) })
        }
        change(sheet.copy(id = id, name = name.trim(), items = items,
            ruleDate = sheet.ruleDate ?: date.toString()), save = true)
    }

    private fun load(next: Settlement) {
        selected = next.items.firstOrNull()?.id
        overwrite = true
        change(next)
    }

    override fun open(id: String) { saved[id]?.let(::load) }
    override fun newSettlement() = load(fresh())
    override fun deleteSaved(id: String) {
        val next = if (sheet.id == id) sheet.copy(name = null) else sheet
        change(next, delete = id)
    }

    override fun copyText() = state.value.asText()
}
