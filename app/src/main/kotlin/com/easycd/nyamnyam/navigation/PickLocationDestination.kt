package com.easycd.nyamnyam.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import com.easycd.nyamnyam.feature.edit.PickLocationRoute
import com.easycd.nyamnyam.feature.edit.PickedLocation

/** S09 위치 정하기. 고른 주소는 추가 화면의 저장 상태에 넣어 주고 돌아간다. */
internal fun NavGraphBuilder.pickLocationDestination(navController: NavHostController) {
    composable<Route.PickLocation> {
        PickLocationRoute(
            onBack = { navController.popBackStack() },
            onPicked = { picked ->
                navController.previousBackStackEntry?.savedStateHandle?.let { PickedLocation.deliver(it, picked) }
                navController.popBackStack()
            },
        )
    }
}
