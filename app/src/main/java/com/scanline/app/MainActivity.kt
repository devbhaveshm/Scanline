package com.scanline.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.scanline.app.capture.CaptureScreen
import com.scanline.app.capture.CaptureViewModel
import com.scanline.app.library.LibraryScreen
import com.scanline.app.onboarding.OnboardingPrefs
import com.scanline.app.onboarding.OnboardingScreen
import com.scanline.app.ui.theme.Ink
import com.scanline.app.ui.theme.ScanlineTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // App UI is always dark, so keep light system-bar icons on the now-transparent
        // Android 15 bars regardless of the device's light/dark setting.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent { ScanlineApp() }
    }
}

@Composable
private fun ScanlineApp() {
    ScanlineTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = Ink) {
            val context = LocalContext.current
            // One shared ViewModel across screens; simple state-based navigation.
            val vm: CaptureViewModel = viewModel()
            var route by rememberSaveable {
                mutableStateOf(if (OnboardingPrefs.isSeen(context)) "capture" else "onboarding")
            }
            when (route) {
                "onboarding" -> OnboardingScreen(onFinish = {
                    OnboardingPrefs.setSeen(context)
                    route = "capture"
                })
                "library" -> LibraryScreen(vm = vm, onBack = { route = "capture" })
                else -> CaptureScreen(
                    vm = vm,
                    onOpenLibrary = { route = "library" },
                    onOpenHelp = { route = "onboarding" }
                )
            }
        }
    }
}
