package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.MainPrayerScreen
import com.example.ui.PrayerViewModel
import com.example.ui.QiblaScreen
import com.example.ui.TasbihScreen
import com.example.ui.components.AppTab
import com.example.ui.components.FloatingBottomNavBar
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.ObsidianBackground

class MainActivity : ComponentActivity() {
    private val viewModel: PrayerViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            MyApplicationTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = ObsidianBackground
                ) {
                    // Always opens to Salat tab by default
                    var selectedTab by rememberSaveable { mutableStateOf(AppTab.SALAT) }
                    val tasbihCount by viewModel.tasbihCount.collectAsStateWithLifecycle()
                    val tasbihHapticEnabled by viewModel.tasbihHapticEnabled.collectAsStateWithLifecycle()
                    val qiblaLocation by viewModel.qiblaLocation.collectAsStateWithLifecycle()

                    val navClearance = PaddingValues(bottom = 114.dp)

                    Box(modifier = Modifier.fillMaxSize()) {
                        Crossfade(
                            targetState = selectedTab,
                            animationSpec = tween(220),
                            label = "mainTabCrossfade"
                        ) { tab ->
                            when (tab) {
                                AppTab.SALAT -> {
                                    MainPrayerScreen(
                                        viewModel = viewModel,
                                        bottomBarInsetPadding = navClearance
                                    )
                                }
                                AppTab.TASBIH -> {
                                    TasbihScreen(
                                        count = tasbihCount,
                                        hapticEnabled = tasbihHapticEnabled,
                                        onIncrement = { viewModel.incrementTasbih() },
                                        onDecrement = { viewModel.decrementTasbih() },
                                        onReset = { viewModel.resetTasbih() },
                                        onToggleHaptic = { viewModel.toggleTasbihHaptic(it) },
                                        onBack = { selectedTab = AppTab.SALAT },
                                        bottomBarInsetPadding = navClearance
                                    )
                                }
                                AppTab.QIBLA -> {
                                    QiblaScreen(
                                        qiblaLocation = qiblaLocation,
                                        onGpsCoordinatesReceived = { lat, lon ->
                                            viewModel.updateGpsLocation(lat, lon)
                                        },
                                        onBack = { selectedTab = AppTab.SALAT },
                                        bottomBarInsetPadding = navClearance
                                    )
                                }
                            }
                        }

                        FloatingBottomNavBar(
                            selectedTab = selectedTab,
                            onSelectTab = { selectedTab = it },
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }
                }
            }
        }
    }
}
