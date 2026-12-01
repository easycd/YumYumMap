package com.easycd.nyamnyam.feature.list

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.easycd.nyamnyam.core.ui.theme.Dimens
import com.easycd.nyamnyam.domain.model.PlaceId
import com.easycd.nyamnyam.feature.list.component.CategoryBar
import com.easycd.nyamnyam.feature.list.component.EmptyCard
import com.easycd.nyamnyam.feature.list.component.ListHeader
import com.easycd.nyamnyam.feature.list.component.NoResultCard
import com.easycd.nyamnyam.feature.list.component.PlaceCard
import com.easycd.nyamnyam.feature.list.component.RegionChipRow
import com.easycd.nyamnyam.feature.list.component.SortRow

/** 맛집 카드에서 별점 3개 줄을 숨기는 폭(화면설계서 '접는 폰'). */
private val COMPACT_WIDTH = 340.dp

/** S01 목록. 앱을 열면 처음 보이는 화면. */
@Composable
fun ListRoute(
    onOpenPlace: (PlaceId) -> Unit,
    onShare: () -> Unit,
    onSettings: () -> Unit,
    onSearch: () -> Unit,
    onAdd: () -> Unit,
    selectedPlace: PlaceId? = null,
    /** 방금 저장해 반짝일 맛집. 넘긴 뒤 [onHighlightUsed]로 비운다. */
    highlight: PlaceId? = null,
    onHighlightUsed: () -> Unit = {},
    viewModel: ListViewModel = hiltViewModel(),
) {
    LaunchedEffect(highlight) {
        highlight?.let {
            viewModel.onEvent(ListEvent.Highlighted(it))
            onHighlightUsed()
        }
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    ListScreen(
        state = state,
        onEvent = viewModel::onEvent,
        actions = ListActions(onOpenPlace, onShare, onSettings, onSearch, onAdd),
        selectedPlace = selectedPlace,
    )
}

/** 목록 화면에서 다른 화면으로 넘어가는 동작. 실제 이동은 app이 한다. */
data class ListActions(
    val openPlace: (PlaceId) -> Unit,
    val share: () -> Unit,
    val settings: () -> Unit,
    val search: () -> Unit,
    val add: () -> Unit,
)

@Composable
fun ListScreen(
    state: ListUiState,
    onEvent: (ListEvent) -> Unit,
    actions: ListActions,
    selectedPlace: PlaceId? = null,
) {
    val listState = rememberLazyListState()
    LaunchedEffect(state.highlight) { if (state.highlight != null) listState.animateScrollToItem(0) }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // 글자를 크게 키운 사람은 같은 폭에 글자가 덜 들어가므로, 글자 배율만큼 폭을 좁게 본다.
        val compact = maxWidth / LocalDensity.current.fontScale < COMPACT_WIDTH
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = listPadding(),
        ) {
            item(key = "header") { ListHeader(state.places.size, state.hasAnyPlace, actions.share, actions.settings) }
            if (state.showEmpty) {
                item(key = "empty") { EmptyCard(onAdd = actions.add, modifier = Modifier.padding(top = 40.dp)) }
                return@LazyColumn
            }
            if (!state.hasAnyPlace) return@LazyColumn
            item(key = "regions") { RegionChipRow(state.regionChips, state.filter.region, onEvent, actions.search) }
            item(key = "category") { CategoryBar(state.categoryOptions, state.filter.category, onEvent) }
            item(key = "sort") { SortRow(state.filter.sort, onEvent) }
            if (state.showNoResult) {
                item(key = "none") { NoResultCard(state.filter, onClear = { onEvent(ListEvent.FilterCleared) }) }
            }
            itemsIndexed(state.places, key = { _, place -> place.id.value }) { index, place ->
                PlaceCard(
                    place = place,
                    order = index,
                    compact = compact,
                    highlighted = place.id == state.highlight,
                    selected = place.id == selectedPlace,
                    onHighlightShown = { onEvent(ListEvent.HighlightShown) },
                    onClick = { actions.openPlace(place.id) },
                    modifier = Modifier.animateItem().padding(bottom = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun listPadding(): PaddingValues {
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return PaddingValues(
        start = Dimens.screenPadding,
        end = Dimens.screenPadding,
        top = top + 8.dp,
        bottom = bottom + Dimens.bottomBarSpace,
    )
}
