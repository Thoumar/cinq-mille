package com.thoumar.cinqmille

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.viewmodel.compose.viewModel
import com.thoumar.cinqmille.ui.CinqMilleTheme
import com.thoumar.cinqmille.ui.FirstPlayerDrawScreen
import com.thoumar.cinqmille.ui.GameScreen
import com.thoumar.cinqmille.ui.SetupScreen
import com.thoumar.cinqmille.ui.VictoryScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            CinqMilleTheme { CinqMilleApp() }
        }
    }
}

@Composable
private fun CinqMilleApp(model: GameViewModel = viewModel()) {
    if (model.phase == Phase.PLAYING) KeepScreenOn()

    Crossfade(targetState = model.phase, label = "phase") { phase ->
        when (phase) {
            Phase.SETUP -> SetupScreen(model)
            Phase.DRAWING -> FirstPlayerDrawScreen(model)
            Phase.PLAYING -> GameScreen(model)
            Phase.FINISHED -> VictoryScreen(model)
        }
    }
}

@Composable
private fun KeepScreenOn() {
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
}
