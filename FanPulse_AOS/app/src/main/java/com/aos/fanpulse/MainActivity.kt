package com.aos.fanpulse

import android.os.Bundle
import android.content.res.Configuration
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import com.aos.fanpulse.domain.repository.DisplayPreferences
import com.aos.fanpulse.domain.repository.SettingRepository
import javax.inject.Inject
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.aos.fanpulse.presentation.MainScreen
import com.aos.fanpulse.presentation.ui.theme.FanPulseTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var settings: SettingRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val display by settings.display.collectAsState(initial = DisplayPreferences())
            val nightMode = LocalConfiguration.current.uiMode and Configuration.UI_MODE_NIGHT_MASK
            val dark = display.darkTheme ?: (nightMode == Configuration.UI_MODE_NIGHT_YES)
            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
            FanPulseTheme(darkTheme = dark, english = display.english) {
                MainScreen(
                    googleWebClientId = BuildConfig.GOOGLE_SERVER_CLIENT_ID.ifEmpty {
                        getString(R.string.default_web_client_id)
                    }
                )
            }
        }
    }
}
