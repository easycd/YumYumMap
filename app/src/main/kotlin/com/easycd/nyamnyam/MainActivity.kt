package com.easycd.nyamnyam

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.easycd.nyamnyam.core.ui.theme.NyamTheme
import com.easycd.nyamnyam.core.ui.theme.isDark
import com.easycd.nyamnyam.navigation.AppLaunch
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    /** 위젯에서 열었는지. 위젯으로 열면 시작 화면을 건너뛰고 바로 추가 화면을 연다. */
    private var launch by mutableStateOf(AppLaunch.Normal)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) launch = AppLaunch.from(intent)
        setContent {
            val app: AppViewModel = hiltViewModel()
            val themeMode by app.themeMode.collectAsStateWithLifecycle()
            val dark = themeMode.isDark()
            LaunchedEffect(dark) {
                val bars =
                    if (dark) {
                        SystemBarStyle.dark(
                            TRANSPARENT,
                        )
                    } else {
                        SystemBarStyle.light(TRANSPARENT, TRANSPARENT)
                    }
                enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
            }
            NyamTheme(themeMode) {
                NyamApp(launch = launch, onLaunchHandled = { launch = AppLaunch.Normal })
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        launch = AppLaunch.from(intent)
    }

    private companion object {
        const val TRANSPARENT = 0x00000000
    }
}
