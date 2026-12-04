package com.dritimer.app

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.luminance
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dritimer.app.model.TimerState
import com.dritimer.app.ui.MainScreen
import com.dritimer.app.ui.SplashScreen
import com.dritimer.app.ui.TimerViewModel
import com.dritimer.app.ui.components.isBatteryOptimizationIgnored
import com.dritimer.app.ui.theme.DriTimerTheme
import com.dritimer.app.ui.theme.LightStatusBar
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    private val viewModel: TimerViewModel by viewModels {
        val app = application as DriTimerApp
        TimerViewModel.provideFactory(
            application = app,
            prefs = app.preferencesManager,
            repo = app.presetRepository,
            engine = app.timerEngine
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val timerState by viewModel.timerState.collectAsStateWithLifecycle()

            androidx.compose.runtime.DisposableEffect(timerState) {
                if (timerState == TimerState.RUNNING) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
                onDispose {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            DriTimerTheme(themePreference = uiState.themePreference) {
                val isLightTheme = MaterialTheme.colorScheme.background.luminance() > 0.5f

                SideEffect {
                    WindowCompat.getInsetsController(window, window.decorView)
                        .isAppearanceLightStatusBars = isLightTheme
                }

                var showSplash by rememberSaveable { mutableStateOf(true) }

                LaunchedEffect(Unit) {
                    delay(1500)
                    showSplash = false
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    MainScreen(viewModel = viewModel)

                    AnimatedVisibility(
                        visible = showSplash,
                        enter = fadeIn(),
                        exit = fadeOut(animationSpec = tween(durationMillis = 400))
                    ) {
                        SplashScreen(
                            themePreference = uiState.themePreference,
                            onDismiss = { showSplash = false }
                        )
                    }

                    if (isLightTheme) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .windowInsetsTopHeight(WindowInsets.statusBars)
                                .background(LightStatusBar)
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        (application as? DriTimerApp)?.timerEngine?.setInForeground(true)
        viewModel.updateBatteryStatus(isBatteryOptimizationIgnored(this))
    }

    override fun onStop() {
        super.onStop()
        viewModel.flushPendingPersist()
        (application as? DriTimerApp)?.timerEngine?.setInForeground(false)
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
}
