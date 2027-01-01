package com.egobecau.lifeassistant

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.egobecau.lifeassistant.feature.currency.CurrencyViewModel
import com.egobecau.lifeassistant.feature.currency.LifeAssistantApp
import com.egobecau.lifeassistant.feature.settlement.SettlementViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val model by viewModels<CurrencyViewModel>()
    private val settlement by viewModels<SettlementViewModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Both bars stay transparent; LifeAssistantTheme sets the icon colours for the chosen theme.
        val transparent = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(transparent, transparent)
        settlement.bind(model)
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                model.monitorRates()
            }
        }
        setContent {
            val state by model.state.collectAsStateWithLifecycle()
            val sheet by settlement.state.collectAsStateWithLifecycle()
            LifeAssistantApp(state, model, sheet, settlement, settlement::refreshRates)
        }
    }
}
