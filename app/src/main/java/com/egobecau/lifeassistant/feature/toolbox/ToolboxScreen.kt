package com.egobecau.lifeassistant.feature.toolbox

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.egobecau.lifeassistant.feature.currency.CurrencyActions
import com.egobecau.lifeassistant.feature.currency.CurrencyUiState
import com.egobecau.lifeassistant.feature.currency.EXCHANGE_RATE_API_URL
import com.egobecau.lifeassistant.feature.currency.ThemeMode
import com.egobecau.lifeassistant.ui.theme.RhineIcons
import com.egobecau.lifeassistant.ui.theme.RhineTextStyles
import com.egobecau.lifeassistant.ui.theme.RhineTheme

@Composable
internal fun ToolboxScreen(
    state: CurrencyUiState,
    actions: CurrencyActions,
    onOpenCurrency: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RhineTheme.colors
    val uriHandler = LocalUriHandler.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas),
    ) {
        // Compact header matching CurrencyTopBar
        Column(modifier = Modifier.fillMaxWidth().background(colors.surface)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(colors.accent),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "工具箱",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                )
            }
            HorizontalDivider(thickness = 1.dp, color = colors.borderSubtle)
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Section 1: Theme mode selector
            RhineSectionCard(title = "外观主题") {
                val options = listOf(
                    ThemeMode.SYSTEM to "跟随系统",
                    ThemeMode.LIGHT to "浅色",
                    ThemeMode.DARK to "深色",
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    for ((mode, label) in options) {
                        val selected = state.theme == mode
                        val shape = RoundedCornerShape(4.dp)
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(shape)
                                .background(if (selected) colors.primaryAction else colors.canvas)
                                .border(
                                    width = 1.dp,
                                    color = if (selected) colors.primaryAction else colors.border,
                                    shape = shape,
                                )
                                .clickable(role = Role.RadioButton) { actions.setTheme(mode) },
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(colors.accent),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) colors.onPrimaryAction else colors.textPrimary,
                            )
                        }
                    }
                }
            }

            // Section 2: Active module launcher
            RhineSectionCard(title = "可用工具") {
                val rowShape = RoundedCornerShape(4.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(rowShape)
                        .background(colors.canvas)
                        .border(1.dp, colors.borderSubtle, rowShape)
                        .clickable(role = Role.Button, onClick = onOpenCurrency)
                        .padding(horizontal = 12.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = RhineIcons.Exchange,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "汇率换算",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary,
                        )
                        Text(
                            text = "多币种同屏换算与四则计算",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                    }
                    Text(
                        text = "打开",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.accent,
                    )
                }
            }

            // Section 3: Exchange rate source, freshness & attribution
            RhineSectionCard(title = "汇率数据与说明") {
                InfoPairRow(
                    label = "当前来源",
                    value = state.source.ifBlank { "等待加载" },
                )
                Spacer(modifier = Modifier.height(6.dp))
                InfoPairRow(
                    label = "汇率日期",
                    value = state.date.ifBlank { "—" },
                )
                Spacer(modifier = Modifier.height(6.dp))
                InfoPairRow(
                    label = "汇率性质",
                    value = "参考汇率",
                )

                if (!state.refreshMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = state.refreshMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.warning,
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(thickness = 1.dp, color = colors.borderSubtle)
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    val btnShape = RoundedCornerShape(4.dp)
                    Row(
                        modifier = Modifier
                            .clip(btnShape)
                            .background(colors.canvas)
                            .border(1.dp, colors.border, btnShape)
                            .clickable(enabled = !state.refreshing, role = Role.Button) {
                                actions.refresh()
                            }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = RhineIcons.Refresh,
                            contentDescription = null,
                            tint = if (state.refreshing) colors.accent else colors.textPrimary,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (state.refreshing) "正在刷新…" else "手动刷新汇率",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textPrimary,
                        )
                    }

                    if (state.attribution) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .clickable(role = Role.Button) {
                                    runCatching { uriHandler.openUri(EXCHANGE_RATE_API_URL) }
                                }
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Rates By Exchange Rate API",
                                style = RhineTextStyles.meta.copy(
                                    textDecoration = TextDecoration.Underline,
                                ),
                                color = colors.info,
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Icon(
                                imageVector = RhineIcons.ExternalLink,
                                contentDescription = "打开 Exchange Rate API",
                                tint = colors.info,
                                modifier = Modifier.size(12.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RhineSectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    val colors = RhineTheme.colors
    val shape = RoundedCornerShape(6.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.border, shape)
            .padding(14.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = colors.textSecondary,
        )
        Spacer(modifier = Modifier.height(10.dp))
        content()
    }
}

@Composable
private fun InfoPairRow(
    label: String,
    value: String,
) {
    val colors = RhineTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
        )
        Text(
            text = value,
            style = RhineTextStyles.meta,
            color = colors.textPrimary,
        )
    }
}
