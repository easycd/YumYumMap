package com.easycd.nyamnyam.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.easycd.nyamnyam.core.ui.theme.Motion
import com.easycd.nyamnyam.core.ui.theme.NyamTheme
import com.easycd.nyamnyam.domain.model.PlaceId
import com.easycd.nyamnyam.feature.detail.DetailRoute
import com.easycd.nyamnyam.feature.edit.EditRoute
import com.easycd.nyamnyam.feature.edit.PickLocationViewModel
import com.easycd.nyamnyam.feature.list.ListViewModel
import com.easycd.nyamnyam.feature.onboarding.PermissionGuideRoute
import com.easycd.nyamnyam.feature.onboarding.SplashNext
import com.easycd.nyamnyam.feature.onboarding.SplashRoute
import com.easycd.nyamnyam.feature.settings.PrivacyRoute
import com.easycd.nyamnyam.feature.settings.SettingsRoute
import com.easycd.nyamnyam.home.HomeLayout
import com.easycd.nyamnyam.home.HomeScreen
import com.easycd.nyamnyam.home.LocalHomeHighlight
import com.easycd.nyamnyam.home.homeHighlight

/**
 * 화면 이동은 여기 한 곳에서 한다. feature는 "상세를 열어 달라" 같은 콜백만 올린다(기술서 3장).
 * 새 화면은 오른쪽에서 밀려 들어오고 뒤로 가면 왼쪽에서 돌아온다. 추가 화면은 아래에서 올라온다.
 */
@Composable
fun NyamNavHost(
    navController: NavHostController,
    start: Any,
    modifier: Modifier = Modifier,
) {
    val motion = NyamTheme.motion
    NavHost(
        navController = navController,
        startDestination = start,
        modifier = modifier,
        enterTransition = { push(motion) },
        exitTransition = { fadeOut(tween(motion.ms(motion.screenPush))) },
        popEnterTransition = { pop(motion) },
        popExitTransition = {
            slideOutHorizontally(tween(motion.ms(motion.screenPop))) { it / 3 } +
                fadeOut(tween(motion.ms(200)))
        },
    ) {
        startDestinations(navController, motion)
        placeDestinations(navController, motion)
        settingsDestinations(navController)
        pickLocationDestination(navController)
    }
}

/** S00 시작, S10 권한 안내, S01·S04 홈. */
private fun NavGraphBuilder.startDestinations(
    navController: NavHostController,
    motion: Motion,
) {
    composable<Route.Splash>(enterTransition = { fadeIn() }, exitTransition = { fadeOut(tween(motion.ms(340))) }) {
        SplashRoute(onFinished = { next ->
            val target: Any = if (next == SplashNext.Home) Route.Home else Route.PermissionGuide
            navController.navigate(target) { popUpTo<Route.Splash> { inclusive = true } }
        })
    }
    composable<Route.PermissionGuide>(enterTransition = { fadeIn(tween(motion.ms(340))) }) {
        PermissionGuideRoute(onDone = {
            navController.navigate(Route.Home) { popUpTo<Route.PermissionGuide> { inclusive = true } }
        })
    }
    composable<Route.Home>(enterTransition = { fadeIn(tween(motion.ms(340))) }) { entry ->
        CompositionLocalProvider(LocalHomeHighlight provides entry.homeHighlight()) {
            HomeScreen(
                onOpenPlace = { navController.navigate(Route.Detail(it.value)) },
                onAdd = { navController.navigate(Route.Edit()) },
                onSettings = { navController.navigate(Route.Settings) },
                onHighlight = { id ->
                    navController.getBackStackEntry<Route.Home>().savedStateHandle[ListViewModel.HIGHLIGHT_KEY] =
                        id.value
                },
            )
        }
    }
}

/** S02 추가·수정, S03 상세. */
private fun NavGraphBuilder.placeDestinations(
    navController: NavHostController,
    motion: Motion,
) {
    composable<Route.Edit>(
        enterTransition = { rise(motion) },
        popExitTransition = { sink(motion) },
    ) { entry ->
        val (picked, pickedUsed) = entry.pickedLocation()
        EditRoute(
            tabletop = HomeLayout.of(currentWindowAdaptiveInfo()) == HomeLayout.Tabletop,
            pickedLocation = picked,
            onPickedLocationUsed = pickedUsed,
            onClose = { navController.popBackStack() },
            onSaved = { id -> afterSave(navController, entry, id) },
            onPickLocation = { category, at ->
                navController.navigate(Route.PickLocation(category.key, PickLocationViewModel.encodePoint(at)))
            },
        )
    }
    composable<Route.Detail> {
        DetailRoute(
            onBack = { navController.popBackStack() },
            onEdit = { id -> navController.navigate(Route.Edit(id.value)) },
            onDeleted = { navController.popBackStack() },
        )
    }
}

/** S06 설정, S11 개인정보 처리방침. */
private fun NavGraphBuilder.settingsDestinations(navController: NavHostController) {
    composable<Route.Settings> {
        SettingsRoute(
            onBack = { navController.popBackStack() },
            onPrivacy = { navController.navigate(Route.Privacy) },
        )
    }
    composable<Route.Privacy> {
        PrivacyRoute(onBack = { navController.popBackStack() })
    }
}

/** 새로 추가했으면 목록으로 돌아가 새 카드를 반짝이고, 수정했으면 보던 상세로 돌아간다. */
private fun afterSave(
    navController: NavHostController,
    entry: NavBackStackEntry,
    id: PlaceId,
) {
    val isNew = entry.toRoute<Route.Edit>().placeId == 0L
    if (isNew) {
        navController.getBackStackEntry<Route.Home>().savedStateHandle[ListViewModel.HIGHLIGHT_KEY] = id.value
        navController.popBackStack<Route.Home>(inclusive = false)
    } else {
        navController.popBackStack()
    }
}

private fun AnimatedContentTransitionScope<NavBackStackEntry>.push(motion: Motion): EnterTransition =
    slideInHorizontally(tween(motion.ms(motion.screenPush), easing = motion.ease)) { (it * .15f).toInt() } +
        fadeIn(tween(motion.ms(motion.screenPush)))

private fun AnimatedContentTransitionScope<NavBackStackEntry>.pop(motion: Motion): EnterTransition =
    slideInHorizontally(tween(motion.ms(motion.screenPop), easing = motion.ease)) { -(it * .1f).toInt() } +
        fadeIn(tween(motion.ms(motion.screenPop)))

private fun rise(motion: Motion): EnterTransition =
    slideInVertically(tween(motion.ms(motion.sheetRise), easing = motion.spring)) { it / 6 } +
        fadeIn(tween(motion.ms(300)))

private fun sink(motion: Motion): ExitTransition =
    slideOutVertically(tween(motion.ms(300))) { it / 5 } + fadeOut(tween(motion.ms(220)))
