package com.egobecau.lifeassistant

import android.os.Bundle
import androidx.activity.ComponentActivity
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
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val model by viewModels<CurrencyViewModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                model.monitorRates()
            }
        }
        setContent {
            val state by model.state.collectAsStateWithLifecycle()
            LifeAssistantApp(state, model)
        }
    }
}
