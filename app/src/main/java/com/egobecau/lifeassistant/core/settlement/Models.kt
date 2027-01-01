package com.egobecau.lifeassistant.core.settlement

import java.math.BigDecimal
import com.egobecau.lifeassistant.feature.currency.CurrencyItem

enum class FeeBase { ORIGINAL, RUNNING }          // 原价 / 累计金额
enum class FeeEffect { ADD, SUBTRACT }            // 加收 / 退回

sealed interface FeeAmount {
    data class Percent(val rate: BigDecimal) : FeeAmount            // 0.20 = 20%
    data class Fixed(val value: BigDecimal, val currency: String) : FeeAmount
    data class IncludedTax(val rate: BigDecimal) : FeeAmount        // 从含税价中拆出：x * r / (1 + r)
}

sealed interface Exemption {
    data class TaxAtMost(val value: BigDecimal, val currency: String) : Exemption      // 中国：税额 50 元以内
    data class TaxableAtMost(val value: BigDecimal, val currency: String) : Exemption  // 日本：计税价格 1 万日元以内
}

data class FeeLine(
    val id: String,
    val label: String,
    val amount: FeeAmount?,            // null = 等用户填写，不参与合计
    val base: FeeBase,
    val effect: FeeEffect = FeeEffect.ADD,
    val taxableRatio: BigDecimal = BigDecimal.ONE,   // 日本个人进口 0.6
    val exemption: Exemption? = null,
    val ruleId: String? = null,        // 来自内置规则时填写
    val userEdited: Boolean = false,
    val options: Map<String, String> = emptyMap(),
)

data class SettlementItem(
    val id: String,
    val note: String,
    val currency: String,
    val expression: String,            // 沿用现有算式输入
    val fees: List<FeeLine>,
)

data class Settlement(
    val id: String,
    val name: String?,                 // null = 当前草稿
    val target: String,                // 合计币种
    val items: List<SettlementItem>,
    val manualRates: Map<String, BigDecimal>,   // 币种 -> 1 单位该币种折合多少 target
    val rateDate: String,
    val updatedAt: Long,
    val reference: Map<String, BigDecimal> = emptyMap(),
    val ruleDate: String? = null,
    val anchor: String? = null,
)

data class FeeRowUi(
    val id: String,
    val label: String,
    val detail: String,        // 如「20% · 按原价」「税额 50 元以内，免税」
    val amount: String,        // 如「+2,560」「−1,000」「待填写」
    val edited: Boolean,
    val line: FeeLine,
)

data class SettlementItemUi(
    val id: String,
    val note: String,
    val currency: CurrencyItem,
    val amount: String,        // 原币种金额
    val fees: List<FeeRowUi>,
    val subtotal: String,      // 折合合计币种
    val rate: String,          // 如「1 USD = 161.76 JPY」
    val manualRate: Boolean,
    val share: Float,          // 占合计的比例，供构成条使用
)

data class SettlementUiState(
    val name: String?,
    val target: CurrencyItem,
    val items: List<SettlementItemUi>,
    val goodsTotal: String,
    val feeTotal: String,
    val refundTotal: String?,
    val total: String,
    val incomplete: String?,   // 缺什么，null = 完整
    val saved: List<SavedSettlementUi>,
    val selectedId: String? = null,
    val expression: String = "",
    val message: String? = null,
    val rateDate: String,
    val pending: PendingItemUi? = null,
)

/** An item from the currency page that waits for its note and fees. Amounts use its own currency. */
data class PendingItemUi(val item: SettlementItemUi, val issue: String?)

data class SavedSettlementUi(val id: String, val name: String, val total: String, val date: String)

interface SettlementActions {
    fun addItem(currency: String)
    fun startFromCurrencyPage()                     // 带上当前金额、币种和已加的费用，先不加入
    fun confirmPending(note: String)
    fun cancelPending()
    fun selectItem(id: String)
    fun key(value: String)                          // 编辑选中项的金额
    fun setNote(id: String, note: String)
    fun setItemCurrency(id: String, code: String)
    fun removeItem(id: String)
    fun applyTemplate(itemId: String, template: String, options: Map<String, String>)
    fun updateFee(itemId: String, fee: FeeLine)
    fun removeFee(itemId: String, feeId: String)
    fun resetFee(itemId: String, feeId: String)     // 恢复内置规则
    fun setTarget(code: String)
    fun setManualRate(code: String, rate: BigDecimal?)   // null = 恢复参考汇率
    fun save(name: String)
    fun open(id: String)
    fun deleteSaved(id: String)
    fun newSettlement()
    fun copyText(): String
}
