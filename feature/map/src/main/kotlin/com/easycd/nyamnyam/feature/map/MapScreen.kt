package com.easycd.nyamnyam.feature.map

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.easycd.nyamnyam.core.ui.component.GlassIconButton
import com.easycd.nyamnyam.core.ui.component.LocalToastState
import com.easycd.nyamnyam.core.ui.component.RegionChips
import com.easycd.nyamnyam.core.ui.glass.GlassLevel
import com.easycd.nyamnyam.core.ui.glass.GlassSurface
import com.easycd.nyamnyam.core.ui.icon.NyamIcons
import com.easycd.nyamnyam.core.ui.map.LocalMapAvailable
import com.easycd.nyamnyam.core.ui.notice.NoticeDialog
import com.easycd.nyamnyam.core.ui.permission.rememberPermissionRequester
import com.easycd.nyamnyam.core.ui.theme.Dimens
import com.easycd.nyamnyam.core.ui.theme.NyamTheme
import com.easycd.nyamnyam.domain.model.AppPermission
import com.easycd.nyamnyam.domain.model.GeoPoint
import com.easycd.nyamnyam.domain.model.PlaceId
import com.easycd.nyamnyam.feature.map.component.CategoryOnlyChip
import com.easycd.nyamnyam.feature.map.component.MapUnavailable
import com.easycd.nyamnyam.feature.map.component.PinsMap
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

/** S04 지도. 저장한 맛집을 네이버 지도 위 핀으로 본다. */
@Composable
fun MapRoute(
    onOpenPlace: (PlaceId) -> Unit,
    onSearch: () -> Unit,
    viewModel: MapViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val requester = rememberPermissionRequester()
    val toast = LocalToastState.current
    val moved = stringResource(R.string.toast_moved_to_me)
    val moves = remember { Channel<GeoPoint>(Channel.CONFLATED) }
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                MapEffect.RequestLocationPermission ->
                    requester.request(
                        AppPermission.LOCATION,
                    ) { viewModel.onEvent(MapEvent.LocationPermissionResult(it)) }
                is MapEffect.MoveTo -> {
                    moves.trySend(effect.point)
                    toast.show(moved)
                }
            }
        }
    }
    MapScreen(state, viewModel::onEvent, onOpenPlace, onSearch, moveRequests = { moves.receiveAsFlow() })
    state.notice?.let { NoticeDialog(it) { action -> viewModel.onEvent(MapEvent.NoticeAnswered(action)) } }
}

@Composable
fun MapScreen(
    state: MapUiState,
    onEvent: (MapEvent) -> Unit,
    onOpenPlace: (PlaceId) -> Unit,
    onSearch: () -> Unit,
    moveRequests: () -> Flow<GeoPoint>,
) {
    Box(Modifier.fillMaxSize()) {
        if (LocalMapAvailable.current) {
            PinsMap(state, onEvent, onOpenPlace, moveRequests, Modifier.fillMaxSize())
        } else {
            MapUnavailable(Modifier.fillMaxSize())
        }
        Column(
            Modifier.statusBarsPadding().padding(start = Dimens.screenPadding, end = Dimens.screenPadding, top = 10.dp),
        ) {
            RegionChips(state.regionChips, state.filter.region, { onEvent(MapEvent.RegionPicked(it)) }, onSearch)
            state.filter.category?.let { CategoryOnlyChip(it, onClear = { onEvent(MapEvent.CategoryCleared) }) }
        }
        // 걸어 둔 조건 때문에 핀이 하나도 없을 때만 알린다. 아직 저장한 곳이 없으면 빈 지도가 맞다.
        if (LocalMapAvailable.current && !state.loading && state.filter.isFiltering && state.pins.isEmpty()) {
            GlassSurface(
                Modifier.align(Alignment.Center),
                shape = Dimens.pill,
                level = GlassLevel.Strong,
                role = null,
            ) {
                Text(
                    stringResource(R.string.map_no_result),
                    style = NyamTheme.type.label,
                    color = NyamTheme.colors.ink,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                )
            }
        }
        GlassIconButton(
            NyamIcons.Gps,
            stringResource(R.string.map_my_location_cd),
            { onEvent(MapEvent.MyLocationClicked) },
            modifier =
                Modifier
                    .align(
                        Alignment.BottomEnd,
                    ).navigationBarsPadding()
                    .padding(end = 18.dp, bottom = 100.dp),
            iconSize = 20.dp,
        )
    }
}
