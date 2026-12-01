package com.easycd.nyamnyam.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.easycd.nyamnyam.core.ui.glass.LocalGlassBlur
import com.easycd.nyamnyam.core.ui.theme.NyamTheme
import com.easycd.nyamnyam.domain.model.PlaceId
import com.easycd.nyamnyam.feature.detail.DetailRoute
import com.easycd.nyamnyam.feature.edit.EditRoute
import com.easycd.nyamnyam.feature.edit.PickLocationViewModel
import com.easycd.nyamnyam.feature.list.ListRoute
import com.easycd.nyamnyam.feature.map.MapRoute
import com.easycd.nyamnyam.navigation.Route
import com.easycd.nyamnyam.navigation.pickLocationDestination
import com.easycd.nyamnyam.navigation.pickedLocation

/**
 * 폴드를 펼쳤을 때(폭 600dp 이상): 왼쪽 칸에 목록이 고정되고, 오른쪽 칸은 처음엔 지도,
 * 카드를 누르면 상세, 추가 버튼을 누르면 추가 화면으로 바뀐다(화면설계서 '접는 폰').
 * 하단 탭은 없어지고 추가 버튼만 남는다. 글자와 버튼이 접히는 선에 걸치지 않게 두 칸으로 나눈다.
 */
@Composable
fun WideHome(
    onSettings: () -> Unit,
    onHighlight: (PlaceId) -> Unit,
    onOverlay: (HomeOverlay?) -> Unit,
    onPaneReady: ((PlaceId) -> Unit) -> Unit,
) {
    val pane = rememberNavController()
    val entry by pane.currentBackStackEntryAsState()
    val shownPlace =
        entry
            ?.takeIf {
                it.destination.route?.contains(
                    "Detail",
                ) == true
            }?.toRoute<Route.Detail>()
            ?.placeId
    val openPlace: (PlaceId) -> Unit = { id ->
        pane.navigate(Route.Detail(id.value)) { popUpTo<Route.PaneMap>() }
    }
    LaunchedEffect(pane) { onPaneReady(openPlace) }
    Row(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).fillMaxHeight()) {
            ListRoute(
                highlight = LocalHomeHighlight.current.id,
                onHighlightUsed = LocalHomeHighlight.current.used,
                onOpenPlace = openPlace,
                onShare = { onOverlay(HomeOverlay.Share) },
                onSettings = onSettings,
                onSearch = { onOverlay(HomeOverlay.Search) },
                onAdd = { pane.navigate(Route.Edit()) },
                selectedPlace = shownPlace?.let(::PlaceId),
            )
            HomeBottomBar(
                tab = HomeTab.List,
                onTab = {},
                onAdd = { pane.navigate(Route.Edit()) },
                showTabs = false,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
        Box(Modifier.width(1.dp).fillMaxHeight().background(NyamTheme.colors.line2))
        Box(Modifier.weight(1f).fillMaxHeight()) {
            PaneNavHost(pane, openPlace, onHighlight, onSearch = { onOverlay(HomeOverlay.Search) })
        }
    }
}

/** 오른쪽 칸의 화면 이동. 지도에서 시작해 상세, 추가·수정, 위치 정하기로 바뀐다. */
@Composable
private fun PaneNavHost(
    pane: NavHostController,
    openPlace: (PlaceId) -> Unit,
    onHighlight: (PlaceId) -> Unit,
    onSearch: () -> Unit,
) {
    NavHost(pane, startDestination = Route.PaneMap) {
        composable<Route.PaneMap> {
            CompositionLocalProvider(LocalGlassBlur provides false) {
                MapRoute(onOpenPlace = openPlace, onSearch = onSearch)
            }
        }
        composable<Route.Detail> {
            DetailRoute(
                onBack = { pane.popBackStack() },
                onEdit = { id -> pane.navigate(Route.Edit(id.value)) },
                onDeleted = { pane.popBackStack<Route.PaneMap>(inclusive = false) },
            )
        }
        composable<Route.Edit> { editEntry ->
            val isNew = editEntry.toRoute<Route.Edit>().placeId == 0L
            val (picked, pickedUsed) = editEntry.pickedLocation()
            EditRoute(
                pickedLocation = picked,
                onPickedLocationUsed = pickedUsed,
                onClose = { pane.popBackStack() },
                onSaved = { id ->
                    if (isNew) {
                        onHighlight(id)
                        openPlace(id)
                    } else {
                        pane.popBackStack()
                    }
                },
                onPickLocation = { category, at ->
                    pane.navigate(Route.PickLocation(category.key, PickLocationViewModel.encodePoint(at)))
                },
            )
        }
        pickLocationDestination(pane)
    }
}

/**
 * 플립을 반쯤 접어 세웠을 때: 위쪽 반은 보는 곳(지도), 아래쪽 반은 누르는 곳(목록과 버튼).
 */
@Composable
fun TabletopHome(
    onOpenPlace: (PlaceId) -> Unit,
    onAdd: () -> Unit,
    onSettings: () -> Unit,
    onOverlay: (HomeOverlay?) -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            CompositionLocalProvider(LocalGlassBlur provides false) {
                MapRoute(onOpenPlace = onOpenPlace, onSearch = { onOverlay(HomeOverlay.Search) })
            }
        }
        Box(Modifier.fillMaxWidth().height(8.dp).background(NyamTheme.colors.line2))
        Box(Modifier.weight(1f).fillMaxWidth()) {
            ListRoute(
                highlight = LocalHomeHighlight.current.id,
                onHighlightUsed = LocalHomeHighlight.current.used,
                onOpenPlace = onOpenPlace,
                onShare = { onOverlay(HomeOverlay.Share) },
                onSettings = onSettings,
                onSearch = { onOverlay(HomeOverlay.Search) },
                onAdd = onAdd,
            )
            HomeBottomBar(HomeTab.List, onTab = {
            }, onAdd = onAdd, showTabs = false, modifier = Modifier.align(Alignment.BottomCenter))
        }
    }
}
