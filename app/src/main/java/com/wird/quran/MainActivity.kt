package com.wird.quran

import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.wird.quran.ui.navigation.WirdNavHost
import com.wird.quran.ui.screens.SplashOverlay
import com.wird.quran.ui.theme.WirdTheme
import com.wird.quran.viewmodel.WirdViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: WirdViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val initialRoute = intent?.getStringExtra("open_route")
        val initialTarget = intent?.getStringExtra("open_target")
        val initialPage = intent?.getIntExtra("open_page", -1)?.takeIf { it in 1..604 }

        setContent {
            val prefs by viewModel.prefsState.collectAsState()
            var showSplash by remember { mutableStateOf(true) }

            WirdTheme(readingTheme = prefs.readingTheme) {
                Box(modifier = Modifier.fillMaxSize()) {
                    WirdNavHost(
                        viewModel = viewModel,
                        initialRoute = initialRoute,
                        initialTarget = initialTarget,
                        initialPage = initialPage
                    )
                    if (showSplash) {
                        SplashOverlay(onFinished = { showSplash = false })
                    }
                }
            }
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN && viewModel.prefsState.value.volumeKeysTurnPage) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_VOLUME_DOWN -> {
                    viewModel.emitVolumePageTurn(1)
                    return true
                }
                KeyEvent.KEYCODE_VOLUME_UP -> {
                    viewModel.emitVolumePageTurn(-1)
                    return true
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }
}
