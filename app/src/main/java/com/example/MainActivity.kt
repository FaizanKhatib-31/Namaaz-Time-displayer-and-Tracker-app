package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.ui.MainPrayerScreen
import com.example.ui.PrayerViewModel
import com.example.ui.TasbihScreen
import com.example.ui.theme.MyApplicationTheme

private enum class AppSection {
    PRAYER_TIMES,
    TASBIH
}

class MainActivity : ComponentActivity() {
    private val viewModel: PrayerViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    var currentSection by rememberSaveable { mutableStateOf(AppSection.PRAYER_TIMES) }
                    val tasbihCount by viewModel.tasbihCount.collectAsState()

                    when (currentSection) {
                        AppSection.PRAYER_TIMES -> {
                            MainPrayerScreen(
                                viewModel = viewModel,
                                onOpenTasbih = { currentSection = AppSection.TASBIH }
                            )
                        }
                        AppSection.TASBIH -> {
                            TasbihScreen(
                                count = tasbihCount,
                                onIncrement = { viewModel.incrementTasbih() },
                                onDecrement = { viewModel.decrementTasbih() },
                                onReset = { viewModel.resetTasbih() },
                                onBack = { currentSection = AppSection.PRAYER_TIMES }
                            )
                        }
                    }
                }
            }
        }
    }
}
