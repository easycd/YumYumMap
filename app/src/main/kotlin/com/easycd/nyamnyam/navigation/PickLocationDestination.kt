package com.easycd.nyamnyam.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import com.easycd.nyamnyam.domain.model.ResolvedAddress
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

/** 추가 화면으로 돌아왔을 때 위치 정하기에서 넘어온 자리와, 다 쓰면 지우는 함수. */
@Composable
internal fun NavBackStackEntry.pickedLocation(): Pair<ResolvedAddress?, () -> Unit> {
    val address by PickedLocation.addressFlow(savedStateHandle).collectAsStateWithLifecycle()
    val picked = remember(address) { address?.let { PickedLocation.peek(savedStateHandle) } }
    return picked to { PickedLocation.clear(savedStateHandle) }
}
