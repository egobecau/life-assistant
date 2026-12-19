package com.egobecau.lifeassistant.feature.currency

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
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
import com.egobecau.lifeassistant.feature.toolbox.ToolboxScreen
import com.egobecau.lifeassistant.ui.theme.LifeAssistantTheme
import com.egobecau.lifeassistant.ui.theme.RhineIcons
import com.egobecau.lifeassistant.ui.theme.RhineTheme
import kotlinx.coroutines.delay

private enum class AppTab { CURRENCY, TOOLBOX }

@Composable
fun LifeAssistantApp(
    state: CurrencyUiState,
    actions: CurrencyActions,
) {
    val darkTheme = when (state.theme) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    LifeAssistantTheme(darkTheme = darkTheme) {
        val colors = RhineTheme.colors
        var activeTab by rememberSaveable { mutableStateOf(AppTab.CURRENCY) }
        var editMode by rememberSaveable { mutableStateOf(false) }
        var keyboardExpanded by rememberSaveable { mutableStateOf(true) }
        var showAddDialog by rememberSaveable { mutableStateOf(false) }
        var copyNotice by remember { mutableStateOf<String?>(null) }

        LaunchedEffect(copyNotice) {
            if (copyNotice != null) {
                delay(1800)
                copyNotice = null
            }
        }

        BackHandler(enabled = editMode || activeTab == AppTab.TOOLBOX) {
            editMode = false
            activeTab = AppTab.CURRENCY
        }

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = colors.canvas,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                RhineBottomNavBar(
                    activeTab = activeTab,
                    onSelectTab = { next ->
                        if (next != AppTab.CURRENCY) editMode = false
                        activeTab = next
                    },
                )
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.surface)
                    .statusBarsPadding()
                    .background(colors.canvas)
                    .padding(innerPadding),
            ) {
                when (activeTab) {
                    AppTab.CURRENCY -> CurrencyScreen(
                        state = state,
                        actions = actions,
                        editMode = editMode,
                        keyboardExpanded = keyboardExpanded,
                        copyNotice = copyNotice,
                        onToggleEditMode = { editMode = !editMode },
                        onOpenAddDialog = { showAddDialog = true },
                        onSetKeyboardExpanded = { keyboardExpanded = it },
                        onCopied = { copyNotice = it },
                    )
                    AppTab.TOOLBOX -> ToolboxScreen(
                        state = state,
                        actions = actions,
                        onOpenCurrency = { activeTab = AppTab.CURRENCY },
                    )
                }
            }
        }

        if (showAddDialog) {
            val existingCodes = remember(state.rows) {
                state.rows.mapTo(mutableSetOf()) { it.currency.code }
            }
            AddCurrencyDialog(
                catalog = state.catalog,
                existingCodes = existingCodes,
                onAdd = actions::add,
                onDismiss = { showAddDialog = false },
            )
        }
    }
}

@Composable
private fun RhineBottomNavBar(
    activeTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
) {
    val colors = RhineTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface)
            .navigationBarsPadding(),
    ) {
        HorizontalDivider(thickness = 1.dp, color = colors.border)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BottomNavTabItem(
                label = "汇率",
                icon = RhineIcons.Exchange,
                selected = activeTab == AppTab.CURRENCY,
                onClick = { onSelectTab(AppTab.CURRENCY) },
                modifier = Modifier.weight(1f),
            )
            BottomNavTabItem(
                label = "工具箱",
                icon = RhineIcons.Toolbox,
                selected = activeTab == AppTab.TOOLBOX,
                onClick = { onSelectTab(AppTab.TOOLBOX) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun BottomNavTabItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RhineTheme.colors
    val tint = if (selected) colors.accent else colors.textSecondary
    Column(
        modifier = modifier
            .height(52.dp)
            .clickable(role = Role.Tab, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.45f)
                .height(2.dp)
                .background(if (selected) colors.accent else Color.Transparent),
        )
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(19.dp),
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = tint,
            )
        }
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

@Preview(showBackground = true, widthDp = 411, heightDp = 860)
@Composable
private fun PreviewLifeAssistantLight() {
    LifeAssistantApp(state = samplePreviewState(ThemeMode.LIGHT), actions = previewActions)
}

@Preview(showBackground = true, widthDp = 411, heightDp = 860)
@Composable
private fun PreviewLifeAssistantDark() {
    LifeAssistantApp(state = samplePreviewState(ThemeMode.DARK), actions = previewActions)
}
