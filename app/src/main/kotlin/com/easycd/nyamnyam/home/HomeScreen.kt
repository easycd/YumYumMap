package com.easycd.nyamnyam.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.easycd.nyamnyam.core.ui.glass.AppBackground
import com.easycd.nyamnyam.core.ui.glass.LocalGlassBlur
import com.easycd.nyamnyam.core.ui.theme.NyamTheme
import com.easycd.nyamnyam.domain.model.PlaceId
import com.easycd.nyamnyam.feature.list.ListRoute
import com.easycd.nyamnyam.feature.map.MapRoute
import com.easycd.nyamnyam.feature.search.SearchPanel
import com.easycd.nyamnyam.feature.share.ShareSheet

enum class HomeTab { List, Map }

/** 목록 위에 겹쳐 뜨는 것. 유리 흐림이 이어지도록 창을 따로 만들지 않고 같은 화면에 겹친다. */
enum class HomeOverlay { Share, Search }

/**
 * S01 목록과 S04 지도. 하단 탭으로 둘을 바꾸고, 추가 버튼은 두 탭 어디서든 보인다.
 * 보내기(S05)는 아래에서, 찾기(S08)는 위에서 겹쳐 뜬다.
 * 화면 배치는 기기 이름이 아니라 창 크기와 접힌 상태로 정한다(기술서 10장).
 * - 폭 600dp 이상(폴드 펼침): 왼쪽 목록, 오른쪽 지도·상세·추가 ([WideHome])
 * - 플립 반 접힘: 위에 지도, 아래에 목록과 버튼 ([TabletopHome])
 */
@Composable
fun HomeScreen(
    onOpenPlace: (PlaceId) -> Unit,
    onAdd: () -> Unit,
    onSettings: () -> Unit,
    onHighlight: (PlaceId) -> Unit,
) {
    var overlay by rememberSaveable { mutableStateOf<HomeOverlay?>(null) }
    BackHandler(enabled = overlay != null) { overlay = null }
    val layout = HomeLayout.of(currentWindowAdaptiveInfo())
    val wide = layout == HomeLayout.Wide
    val pane = rememberHomePane(onHighlight, onSearch = { overlay = HomeOverlay.Search })
    Box(Modifier.fillMaxSize()) {
        when (layout) {
            HomeLayout.Wide -> WideHome(pane, onSettings, onOverlay = { overlay = it })
            HomeLayout.Tabletop -> TabletopHome(onOpenPlace, onAdd, onSettings, onOverlay = { overlay = it })
            HomeLayout.Phone -> PhoneHome(onOpenPlace, onAdd, onSettings, onOverlay = { overlay = it })
        }
        // 펼친 채 오른쪽 칸에서 상세나 추가를 보다가 접으면, 그 화면을 그대로 화면 전체에 이어서 보여 준다.
        if (!wide && pane.showsPage) AppBackground { pane.content() }
        HomeOverlays(overlay, onOverlay = { overlay = it }, onOpenPlace = if (wide) pane::openPlace else onOpenPlace)
    }
}

/** 일반 폰, 폴드 접힘, 플립 펼침: 한 칸. */
@Composable
private fun PhoneHome(
    onOpenPlace: (PlaceId) -> Unit,
    onAdd: () -> Unit,
    onSettings: () -> Unit,
    onOverlay: (HomeOverlay?) -> Unit,
) {
    var tab by rememberSaveable { mutableStateOf(HomeTab.List) }
    BackHandler(enabled = tab == HomeTab.Map) { tab = HomeTab.List }
    // 지도 탭에서 추가했어도 저장한 뒤에는 목록으로 돌아가 새 카드가 반짝이는 것을 보여 준다.
    val justSaved = LocalHomeHighlight.current.id
    LaunchedEffect(justSaved) { if (justSaved != null) tab = HomeTab.List }
    // 지도는 화면 그림을 흐림 효과가 읽을 수 없어서, 지도 위 유리는 흐림 없이 진한 유리색으로 그린다.
    CompositionLocalProvider(LocalGlassBlur provides (tab == HomeTab.List)) {
        HomeContent(tab, onTab = { tab = it }, onOverlay, onOpenPlace, onAdd, onSettings)
    }
}

/** 보내기 시트와 찾기 판. 어느 배치에서든 화면 위에 겹친다. */
@Composable
private fun HomeOverlays(
    overlay: HomeOverlay?,
    onOverlay: (HomeOverlay?) -> Unit,
    onOpenPlace: (PlaceId) -> Unit,
) {
    when (overlay) {
        HomeOverlay.Share -> ShareSheet(onDismiss = { onOverlay(null) })
        HomeOverlay.Search ->
            SearchPanel(
                onDismiss = { onOverlay(null) },
                onOpenPlace = {
                    onOverlay(null)
                    onOpenPlace(it)
                },
            )
        null -> Unit
    }
}

@Composable
private fun HomeContent(
    tab: HomeTab,
    onTab: (HomeTab) -> Unit,
    onOverlay: (HomeOverlay?) -> Unit,
    onOpenPlace: (PlaceId) -> Unit,
    onAdd: () -> Unit,
    onSettings: () -> Unit,
) {
    val motion = NyamTheme.motion
    Box(Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = tab,
            transitionSpec = {
                (fadeIn(tween(motion.ms(340))) + scaleIn(tween(motion.ms(340)), initialScale = .97f))
                    .togetherWith(fadeOut(tween(motion.ms(200))))
            },
            label = "tab",
        ) { current ->
            when (current) {
                HomeTab.List ->
                    ListRoute(
                        highlight = LocalHomeHighlight.current.id,
                        onHighlightUsed = LocalHomeHighlight.current.used,
                        onOpenPlace = onOpenPlace,
                        onShare = { onOverlay(HomeOverlay.Share) },
                        onSettings = onSettings,
                        onSearch = { onOverlay(HomeOverlay.Search) },
                        onAdd = onAdd,
                    )
                HomeTab.Map -> MapRoute(onOpenPlace = onOpenPlace, onSearch = { onOverlay(HomeOverlay.Search) })
            }
        }
        HomeBottomBar(
            tab = tab,
            onTab = onTab,
            onAdd = onAdd,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}
