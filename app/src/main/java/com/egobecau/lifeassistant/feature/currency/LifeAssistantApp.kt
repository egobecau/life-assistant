package com.egobecau.lifeassistant.feature.currency

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.egobecau.lifeassistant.core.settlement.FeeLine
import com.egobecau.lifeassistant.core.settlement.SettlementActions
import com.egobecau.lifeassistant.core.settlement.SettlementUiState
import com.egobecau.lifeassistant.feature.settlement.AddToSettlementSheet
import com.egobecau.lifeassistant.feature.settlement.SettlementScreen
import com.egobecau.lifeassistant.feature.toolbox.ToolboxScreen
import com.egobecau.lifeassistant.ui.theme.LifeAssistantTheme
import com.egobecau.lifeassistant.ui.theme.RhineIcons
import com.egobecau.lifeassistant.ui.theme.RhineTheme
import kotlinx.coroutines.delay

private enum class AppTab(val label: String) { CURRENCY("汇率"), SETTLEMENT("结算"), TOOLBOX("工具箱") }

@Composable
fun LifeAssistantApp(
    state: CurrencyUiState,
    actions: CurrencyActions,
    settlement: SettlementUiState,
    settlementActions: SettlementActions,
    onRefreshSettlementRates: () -> Unit,
) {
    val darkTheme = when (state.theme) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    var activeTab by rememberSaveable { mutableStateOf(AppTab.CURRENCY) }

    // The currency page starts with a dark slab under the status bar in both themes.
    LifeAssistantTheme(darkTheme, lightStatusIcons = darkTheme || activeTab == AppTab.CURRENCY) {
        val colors = RhineTheme.colors
        var editMode by rememberSaveable { mutableStateOf(false) }
        var keypadOpen by rememberSaveable { mutableStateOf(true) }
        var addingCurrency by rememberSaveable { mutableStateOf(false) }
        var notice by remember { mutableStateOf<String?>(null) }

        LaunchedEffect(notice) {
            if (notice != null) {
                delay(2200)
                notice = null
            }
        }
        BackHandler(enabled = editMode || activeTab != AppTab.CURRENCY) {
            editMode = false
            activeTab = AppTab.CURRENCY
        }

        Scaffold(
            containerColor = colors.canvas,
            contentWindowInsets = WindowInsets(0),
            bottomBar = {
                BottomBar(activeTab) {
                    editMode = false
                    notice = null
                    activeTab = it
                }
            },
        ) { padding ->
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
            ) {
                when (activeTab) {
                    AppTab.CURRENCY -> CurrencyScreen(
                        state = state,
                        actions = actions,
                        editMode = editMode,
                        keypadOpen = keypadOpen,
                        notice = notice,
                        onEditMode = { editMode = it },
                        onAddCurrency = { addingCurrency = true },
                        onKeypadOpen = { keypadOpen = it },
                        onAddToSettlement = settlementActions::startFromCurrencyPage,
                        onNotice = { notice = it },
                    )
                    AppTab.SETTLEMENT -> SettlementScreen(
                        state = settlement,
                        actions = settlementActions,
                        catalog = state.catalog,
                        currencies = state.rows.filter { it.currency.available }.map { it.currency.code },
                        notice = notice,
                        onNotice = { notice = it },
                        onRefreshRates = onRefreshSettlementRates,
                    )
                    AppTab.TOOLBOX -> ToolboxScreen(
                        state = state,
                        actions = actions,
                        onOpenCurrency = { activeTab = AppTab.CURRENCY },
                        onOpenSettlement = { activeTab = AppTab.SETTLEMENT },
                    )
                }
            }
        }

        settlement.pending?.let { pending ->
            AddToSettlementSheet(
                pending = pending,
                currencies = state.rows.filter { it.currency.available }.map { it.currency.code },
                actions = settlementActions,
                onAdded = { notice = "已加入结算，这是第 ${settlement.items.size + 1} 笔" },
            )
        }
        if (addingCurrency) {
            AddCurrencyDialog(
                catalog = state.catalog,
                existingCodes = state.rows.mapTo(mutableSetOf()) { it.currency.code },
                onAdd = actions::add,
                onDismiss = { addingCurrency = false },
            )
        }
    }
}

@Composable
private fun BottomBar(activeTab: AppTab, onSelect: (AppTab) -> Unit) {
    val colors = RhineTheme.colors
    Column(Modifier.fillMaxWidth().background(colors.surface).navigationBarsPadding()) {
        HorizontalDivider(thickness = 1.dp, color = colors.border)
        Row(Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))) {
            for (tab in AppTab.entries) {
                val icon = when (tab) {
                    AppTab.CURRENCY -> RhineIcons.Exchange
                    AppTab.SETTLEMENT -> RhineIcons.Receipt
                    AppTab.TOOLBOX -> RhineIcons.Toolbox
                }
                TabItem(tab.label, icon, tab == activeTab, Modifier.weight(1f)) { onSelect(tab) }
            }
        }
    }
}

@Composable
private fun TabItem(label: String, icon: ImageVector, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = RhineTheme.colors
    val tint = if (selected) colors.accentText else colors.textSecondary
    Column(
        modifier = modifier.heightIn(min = 54.dp).selectable(selected, role = Role.Tab, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.width(36.dp).height(3.dp).background(if (selected) colors.accent else Color.Transparent))
        Spacer(Modifier.height(6.dp))
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = tint,
            modifier = Modifier.padding(top = 2.dp, bottom = 6.dp),
        )
    }
}

private val previewActions = object : CurrencyActions {
    override fun key(value: String) {}
    override fun selectBase(code: String) {}
    override fun add(code: String) {}
    override fun remove(code: String) {}
    override fun move(code: String, delta: Int) {}
    override fun refresh() {}
    override fun setTheme(theme: ThemeMode) {}
    override fun setShowFlags(show: Boolean) {}
    override fun applyTemplate(template: String, options: Map<String, String>) {}
    override fun updateFee(fee: FeeLine) {}
    override fun removeFee(feeId: String) {}
    override fun resetFee(feeId: String) {}
}

private fun samplePreviewState(theme: ThemeMode) = CurrencyUiState(
    rows = listOf(
        CurrencyRow(CurrencyItem("CNY", "人民币", "🇨🇳", "¥", true), "100.00", "基准币种"),
        CurrencyRow(CurrencyItem("USD", "美元", "🇺🇸", "$", true), "13.82", "1 CNY = 0.1382 USD"),
        CurrencyRow(CurrencyItem("JPY", "日元", "🇯🇵", "¥", true), "2,138", "1 CNY = 21.38 JPY"),
        CurrencyRow(CurrencyItem("EUR", "欧元", "🇪🇺", "€", true), "12.74", "1 CNY = 0.1274 EUR"),
        CurrencyRow(CurrencyItem("HKD", "港元", "🇭🇰", "HK$", true), "107.61", "1 CNY = 1.0761 HKD"),
    ),
    base = "CNY",
    expression = "100",
    overwrite = true,
    theme = theme,
    source = "ExchangeRate-API",
    date = "2026-12-15",
    attribution = true,
)

@Composable
private fun CurrencyPreview(theme: ThemeMode) = LifeAssistantTheme(theme == ThemeMode.DARK) {
    CurrencyScreen(samplePreviewState(theme), previewActions, false, true, null, {}, {}, {}, {}, {})
}

@Preview(showBackground = true, widthDp = 411, heightDp = 860)
@Composable
private fun PreviewCurrencyLight() = CurrencyPreview(ThemeMode.LIGHT)

@Preview(showBackground = true, widthDp = 411, heightDp = 860)
@Composable
private fun PreviewCurrencyDark() = CurrencyPreview(ThemeMode.DARK)
