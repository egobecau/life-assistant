package com.egobecau.lifeassistant.feature.settlement

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.egobecau.lifeassistant.core.settlement.PendingItemUi
import com.egobecau.lifeassistant.core.settlement.SettlementActions
import com.egobecau.lifeassistant.feature.common.InputField
import com.egobecau.lifeassistant.feature.common.NumberText
import com.egobecau.lifeassistant.feature.fees.FeeSheet
import com.egobecau.lifeassistant.ui.theme.RhineTextStyles
import com.egobecau.lifeassistant.ui.theme.RhineTheme

/** Asks for an optional note and fees. Changes here affect only this item, not the currency page. */
@Composable
internal fun AddToSettlementSheet(
    pending: PendingItemUi,
    currencies: List<String>,
    actions: SettlementActions,
    onAdded: () -> Unit,
) {
    val colors = RhineTheme.colors
    val item = pending.item
    var note by rememberSaveable(item.id) { mutableStateOf("") }
    FeeSheet(
        code = item.currency.code,
        currencies = currencies,
        fees = item.fees,
        total = item.subtotal.takeUnless { it == "—" },
        issue = pending.issue,
        onApply = { template, options -> actions.applyTemplate(item.id, template, options) },
        onUpdate = { actions.updateFee(item.id, it) },
        onRemove = { actions.removeFee(item.id, it) },
        onReset = { actions.resetFee(item.id, it) },
        onDismiss = actions::cancelPending,
        title = "加入结算",
        onConfirm = {
            actions.confirmPending(note)
            onAdded()
        },
    ) {
        Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("金额 ${item.currency.code}", style = RhineTextStyles.expression, modifier = Modifier.weight(1f))
            NumberText(item.amount, RhineTextStyles.rowAmount, colors.textPrimary)
        }
        InputField("备注（可不填）", note, { note = it.take(40) })
        Text(
            text = "额外费用（可不填）",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            modifier = Modifier.padding(top = 14.dp, bottom = 4.dp),
        )
    }
}
