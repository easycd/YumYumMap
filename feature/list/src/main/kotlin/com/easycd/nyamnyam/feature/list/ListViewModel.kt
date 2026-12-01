package com.easycd.nyamnyam.feature.list

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.easycd.nyamnyam.domain.model.Place
import com.easycd.nyamnyam.domain.model.PlaceFilter
import com.easycd.nyamnyam.domain.model.PlaceId
import com.easycd.nyamnyam.domain.model.PlaceSort
import com.easycd.nyamnyam.domain.model.RegionChip
import com.easycd.nyamnyam.domain.model.RegionFilter
import com.easycd.nyamnyam.domain.state.PlaceFilterHolder
import com.easycd.nyamnyam.domain.usecase.ObservePlaces
import com.easycd.nyamnyam.domain.usecase.ObserveRegionChips
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/**
 * S01 목록. 고른 지역과 음식 종류는 지도와 함께 쓰므로 [PlaceFilterHolder] 한 곳에 두고 구독한다.
 * 저장 직후에는 app이 [ListEvent.Highlighted]로 맛집 id를 알려 주고, 그 카드가 한 번 반짝인다.
 * 화면을 돌리거나 앱이 잠시 내려가도 반짝임이 남도록 id는 저장 상태에 둔다.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ListViewModel
    @Inject
    constructor(
        observePlaces: ObservePlaces,
        observeRegionChips: ObserveRegionChips,
        private val filter: PlaceFilterHolder,
        private val savedState: SavedStateHandle,
    ) : ViewModel() {
        private val shown = filter.flow.flatMapLatest { f -> observePlaces(f).map { f to it } }
        private val all = observePlaces(PlaceFilter())

        val state: StateFlow<ListUiState> =
            combine(
                shown,
                all,
                observeRegionChips(),
                savedState.getStateFlow(HIGHLIGHT_KEY, NO_HIGHLIGHT),
            ) { (f, places), everything, chips, highlight ->
                ListUiState(
                    loading = false,
                    places = places,
                    hasAnyPlace = everything.isNotEmpty(),
                    filter = f,
                    regionChips = chipsWithSelection(chips, f.region),
                    highlight = highlightOf(highlight, places, everything),
                )
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ListUiState())

        fun onEvent(event: ListEvent) {
            when (event) {
                is ListEvent.RegionPicked -> filter.setRegion(event.region)
                is ListEvent.CategoryPicked -> filter.setCategory(event.category)
                ListEvent.SortToggled -> filter.toggleSort()
                ListEvent.FilterCleared -> filter.clear()
                is ListEvent.Highlighted -> savedState[HIGHLIGHT_KEY] = event.id.value
                ListEvent.HighlightShown -> savedState[HIGHLIGHT_KEY] = NO_HIGHLIGHT
            }
        }

        /** 새로 저장한 맛집이 지금 조건에 걸려 안 보이면 조건을 풀고 최신순으로 바꿔 맨 위에 보이게 한다. */
        private fun highlightOf(
            id: Long,
            shownPlaces: List<Place>,
            everything: List<Place>,
        ): PlaceId? {
            if (id == NO_HIGHLIGHT) return null
            val target = PlaceId(id)
            if (everything.none { it.id == target }) return null
            if (shownPlaces.firstOrNull()?.id != target) {
                filter.clear()
                filter.setSort(PlaceSort.NEWEST)
            }
            return target
        }

        private fun chipsWithSelection(
            chips: List<RegionChip>,
            selected: RegionFilter,
        ): List<RegionFilter> {
            val top = chips.map { it.filter }
            return if (selected == RegionFilter.All || selected in top) top else listOf(selected) + top
        }

        companion object {
            /** 반짝일 맛집 id를 두는 저장 상태 이름. app도 화면 이동 기록에 같은 이름으로 넣어 넘긴다. */
            const val HIGHLIGHT_KEY = "highlight"
            private const val NO_HIGHLIGHT = 0L
        }
    }
