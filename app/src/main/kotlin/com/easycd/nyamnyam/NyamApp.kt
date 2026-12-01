package com.easycd.nyamnyam

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.compose.rememberNavController
import androidx.window.core.layout.WindowSizeClass
import com.easycd.nyamnyam.core.ui.component.LocalPhotoResolver
import com.easycd.nyamnyam.core.ui.component.LocalToastState
import com.easycd.nyamnyam.core.ui.component.ToastHost
import com.easycd.nyamnyam.core.ui.component.ToastState
import com.easycd.nyamnyam.core.ui.glass.AppBackground
import com.easycd.nyamnyam.core.ui.map.LocalMapAvailable
import com.easycd.nyamnyam.navigation.AppLaunch
import com.easycd.nyamnyam.navigation.NyamNavHost
import com.easycd.nyamnyam.navigation.Route

/** 앱의 뿌리: 배경, 화면 이동, 알림 자리. */
@Composable
fun NyamApp(
    launch: AppLaunch,
    onLaunchHandled: () -> Unit,
) {
    val navController = rememberNavController()
    val toast = remember { ToastState() }
    val photos: PhotoViewModel = hiltViewModel()
    // 위젯으로 처음 열었으면 시작 화면을 건너뛴다(화면설계서 S00).
    val start = remember { if (launch == AppLaunch.AddPlace) Route.Home else Route.Splash }
    LaunchedEffect(launch) {
        if (launch == AppLaunch.AddPlace) {
            navController.navigate(Route.Edit()) { launchSingleTop = true }
            onLaunchHandled()
        }
    }
    CompositionLocalProvider(
        LocalToastState provides toast,
        LocalPhotoResolver provides photos.resolver,
        LocalMapAvailable provides BuildConfig.HAS_MAP_KEY,
    ) {
        AppBackground {
            NyamNavHost(navController, start, Modifier.fillMaxSize())
            // 폴드를 펼쳤을 때는 알림이 접히는 선에 걸치지 않게 오른쪽 칸 가운데에 띄운다.
            val wide =
                currentWindowAdaptiveInfo().windowSizeClass.isWidthAtLeastBreakpoint(
                    WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND,
                )
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopEnd) {
                ToastHost(toast, Modifier.fillMaxWidth(if (wide) .5f else 1f))
            }
        }
    }
}
