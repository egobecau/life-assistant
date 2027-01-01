package com.egobecau.lifeassistant.feature.toolbox

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.egobecau.lifeassistant.feature.common.ActionButton
import com.egobecau.lifeassistant.feature.common.OptionRow
import com.egobecau.lifeassistant.feature.common.RhineDialog
import com.egobecau.lifeassistant.feature.common.Segment
import com.egobecau.lifeassistant.feature.common.Segments
import com.egobecau.lifeassistant.feature.currency.CurrencyActions
import com.egobecau.lifeassistant.feature.currency.CurrencyUiState
import com.egobecau.lifeassistant.feature.currency.EXCHANGE_RATE_API_URL
import com.egobecau.lifeassistant.feature.currency.ThemeMode
import com.egobecau.lifeassistant.ui.theme.RhineIcons
import com.egobecau.lifeassistant.ui.theme.RhineTextStyles
import com.egobecau.lifeassistant.ui.theme.RhineTheme

private val themes = listOf(ThemeMode.SYSTEM to "跟随系统", ThemeMode.LIGHT to "浅色", ThemeMode.DARK to "深色")

@Composable
internal fun ToolboxScreen(
    state: CurrencyUiState,
    actions: CurrencyActions,
    onOpenCurrency: () -> Unit,
    onOpenSettlement: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RhineTheme.colors
    val uriHandler = LocalUriHandler.current
    var showLicence by rememberSaveable { mutableStateOf(false) }

    Column(modifier.fillMaxSize().background(colors.canvas).statusBarsPadding()) {
        Text(
            text = "工具箱",
            style = MaterialTheme.typography.titleLarge,
            color = colors.textPrimary,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
        )
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Entry(RhineIcons.Exchange, "汇率换算", "多币种同屏换算，可叠加税费", onOpenCurrency)
            Entry(RhineIcons.Receipt, "结算", "把几种货币的花费合成一个总价", onOpenSettlement)

            Heading("外观")
            Segments(
                items = themes.map { Segment(it.second) },
                selected = themes.indexOfFirst { it.first == state.theme },
            ) { actions.setTheme(themes[it].first) }
            Spacer(Modifier.height(6.dp))
            OptionRow("在汇率页显示国旗", state.showFlags, actions::setShowFlags)

            Heading("汇率")
            Info("来源", state.source.ifBlank { "等待加载" })
            Info("日期", state.date.ifBlank { "—" })
            Text(
                text = "汇率仅供参考，实际价格以银行或商家为准。",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                modifier = Modifier.padding(vertical = 8.dp),
            )
            state.refreshMessage?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.warning,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ActionButton(
                    label = if (state.refreshing) "正在更新" else "刷新汇率",
                    icon = RhineIcons.Refresh,
                    enabled = !state.refreshing,
                    onClick = actions::refresh,
                )
                if (state.attribution) {
                    ActionButton("Rates By Exchange Rate API", icon = RhineIcons.ExternalLink) {
                        runCatching { uriHandler.openUri(EXCHANGE_RATE_API_URL) }
                    }
                }
            }

            Heading("字体")
            Text(
                text = "数字使用 Barlow，按 SIL 开放字体许可证 1.1 提供。",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                modifier = Modifier.padding(bottom = 8.dp),
            )
            ActionButton("查看许可证") { showLicence = true }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showLicence) {
        val context = LocalContext.current
        val text = remember {
            runCatching { context.assets.open("licenses/Barlow-OFL.txt").bufferedReader().use { it.readText() } }
                .getOrDefault("无法读取许可证文件。")
        }
        RhineDialog("Barlow 许可证", "完成", { showLicence = false }, { showLicence = false }, showCancel = false) {
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                Text(text, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
            }
        }
    }
}

@Composable
private fun Entry(icon: ImageVector, title: String, detail: String, onClick: () -> Unit) {
    val colors = RhineTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(16.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Text(detail, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
        }
    }
    HorizontalDivider(thickness = 1.dp, color = colors.border)
}

@Composable
private fun Heading(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = RhineTheme.colors.textPrimary,
        modifier = Modifier.padding(top = 26.dp, bottom = 10.dp).semantics { heading() },
    )
}

@Composable
private fun Info(label: String, value: String) {
    val colors = RhineTheme.colors
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = colors.textSecondary, modifier = Modifier.weight(1f))
        Text(value, style = RhineTextStyles.expression, color = colors.textPrimary)
    }
}
