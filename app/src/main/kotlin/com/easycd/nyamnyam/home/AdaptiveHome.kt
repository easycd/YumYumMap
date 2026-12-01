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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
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
    pane: HomePane,
    onSettings: () -> Unit,
    onOverlay: (HomeOverlay?) -> Unit,
) {
    val entry by pane.nav.currentBackStackEntryAsState()
    val shownPlace = entry?.takeIf { it.destination.hasRoute<Route.Detail>() }?.toRoute<Route.Detail>()?.placeId
    Row(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).fillMaxHeight()) {
            ListRoute(
                highlight = LocalHomeHighlight.current.id,
                onHighlightUsed = LocalHomeHighlight.current.used,
                onOpenPlace = pane::openPlace,
                onShare = { onOverlay(HomeOverlay.Share) },
                onSettings = onSettings,
                onSearch = { onOverlay(HomeOverlay.Search) },
                onAdd = pane::add,
                selectedPlace = shownPlace?.let(::PlaceId),
            )
            HomeBottomBar(
                tab = HomeTab.List,
                onTab = {},
                onAdd = pane::add,
                showTabs = false,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
        Box(Modifier.width(1.dp).fillMaxHeight().background(NyamTheme.colors.line2))
        Box(Modifier.weight(1f).fillMaxHeight()) { pane.content() }
    }
}

/**
 * 펼친 폴드의 오른쪽 칸(지도, 상세, 추가·수정, 위치 정하기).
 * 접었다 펴도 보던 화면과 적던 내용이 남도록 홈 화면이 들고 있고, 그리는 자리만 옮긴다
 * (펼침: 오른쪽 칸, 접힘: 지도가 아닌 화면을 보고 있으면 화면 전체).
 */
class HomePane internal constructor(
    val nav: NavHostController,
    private val page: MutableState<Boolean>,
) {
    internal var content: @Composable () -> Unit = {}

    /**
     * 오른쪽 칸이 지도가 아닌 화면(상세, 추가 등)을 보이는 중인가.
     * 화면 이동 기록에서 바로 읽지 않고 따로 저장해 둔다. 접고 펴면 액티비티가 다시 만들어지는데,
     * 그때 화면 이동 기록은 이 칸을 다시 그려야 되살아나기 때문이다.
     */
    val showsPage: Boolean get() = page.value

    fun openPlace(id: PlaceId) = nav.navigate(Route.Detail(id.value)) { popUpTo<Route.PaneMap>() }

    fun add() = nav.navigate(Route.Edit())
}

@Composable
fun rememberHomePane(
    onHighlight: (PlaceId) -> Unit,
    onSearch: () -> Unit,
): HomePane {
    val nav = rememberNavController()
    val page = rememberSaveable { mutableStateOf(false) }
    val highlight by rememberUpdatedState(onHighlight)
    val search by rememberUpdatedState(onSearch)
    DisposableEffect(nav) {
        val listener =
            NavController.OnDestinationChangedListener { _, destination, _ ->
                page.value = !destination.hasRoute<Route.PaneMap>()
            }
        nav.addOnDestinationChangedListener(listener)
        onDispose { nav.removeOnDestinationChangedListener(listener) }
    }
    return remember(nav) {
        HomePane(nav, page).also { pane ->
            pane.content = movableContentOf { PaneNavHost(nav, pane::openPlace, { highlight(it) }, { search() }) }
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
