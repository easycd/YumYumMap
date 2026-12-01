package com.easycd.nyamnyam.feature.search

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.easycd.nyamnyam.domain.model.Category
import com.easycd.nyamnyam.domain.model.CategoryCount
import com.easycd.nyamnyam.domain.model.Place
import com.easycd.nyamnyam.domain.model.RegionFilter
import com.easycd.nyamnyam.domain.model.RegionNode
import com.easycd.nyamnyam.domain.state.PlaceFilterHolder
import com.easycd.nyamnyam.domain.usecase.ObserveCategoryCounts
import com.easycd.nyamnyam.domain.usecase.ObserveRegionTree
import com.easycd.nyamnyam.domain.usecase.SearchPlacesByName
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** 찾는 방법. 방법을 늘리려면 값을 추가하고 화면의 줄 그리기를 더한다. */
enum class SearchMode { REGION, NAME, CATEGORY }

@Immutable
data class SearchUiState(
    val mode: SearchMode = SearchMode.REGION,
    val query: String = "",
    /** 지역 목록에서 지금 보는 단계. 예: [서울, 마포구] */
    val path: List<String> = emptyList(),
    val tree: List<RegionNode> = emptyList(),
    val names: List<Place> = emptyList(),
    val categories: List<CategoryCount> = emptyList(),
) {
    val total: Int get() = tree.sumOf { it.count }

    /** 지금 단계의 지역. */
    val levelNodes: List<RegionNode>
        get() = path.fold(tree) { nodes, name -> nodes.firstOrNull { it.name == name }?.children.orEmpty() }

    /** 지금 단계 전체. 맨 위 단계이면 null('전체'). */
    val levelNode: RegionNode?
        get() =
            path
                .fold<String, Pair<List<RegionNode>, RegionNode?>>(tree to null) { (nodes, _), name ->
                    val node = nodes.firstOrNull { it.name == name }
                    node?.children.orEmpty() to node
                }.second

    /** '성수'처럼 일부만 적어도 이름에 들어간 지역을 모두. 예: 서울 성동구 성수동 */
    val regionMatches: List<RegionNode>
        get() {
            val q = query.trim()
            if (q.isEmpty()) return emptyList()
            return tree
                .flatMap { sido -> listOf(sido) + sido.children.flatMap { listOf(it) + it.children } }
                .filter { it.name.contains(q) }
        }
}

sealed interface SearchEvent {
    data class ModePicked(
        val mode: SearchMode,
    ) : SearchEvent

    data class QueryChanged(
        val query: String,
    ) : SearchEvent

    data class CrumbClicked(
        val level: Int,
    ) : SearchEvent

    /** 시·도나 시·군·구를 누르면 한 단계 들어간다. 동이면 고른 것으로 본다. 다 고르면 true. */
    data class NodeClicked(
        val node: RegionNode,
    ) : SearchEvent

    data class RegionChosen(
        val filter: RegionFilter,
    ) : SearchEvent

    data class CategoryChosen(
        val category: Category?,
    ) : SearchEvent
}

/**
 * S08 찾기. 지역, 가게 이름, 음식 종류 세 가지로 찾는다.
 * 고른 지역과 종류는 목록과 지도가 함께 쓰는 조건에 넣는다.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SearchViewModel
    @Inject
    constructor(
        observeRegionTree: ObserveRegionTree,
        searchPlacesByName: SearchPlacesByName,
        observeCategoryCounts: ObserveCategoryCounts,
        private val filter: PlaceFilterHolder,
    ) : ViewModel() {
        private val ui = MutableStateFlow(SearchUiState(path = pathOf(filter.flow.value.region)))
        private val names = ui.flatMapLatest { searchPlacesByName(it.query) }

        val state: StateFlow<SearchUiState> =
            combine(ui, observeRegionTree(), names, observeCategoryCounts()) { s, tree, found, counts ->
                s.copy(tree = tree, names = found, categories = counts)
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ui.value)

        /** 고르기를 마쳤으면 true. 화면은 찾기를 닫는다. */
        fun onEvent(event: SearchEvent): Boolean {
            when (event) {
                is SearchEvent.ModePicked -> ui.value = ui.value.copy(mode = event.mode, query = "")
                is SearchEvent.QueryChanged -> ui.value = ui.value.copy(query = event.query)
                is SearchEvent.CrumbClicked -> ui.value = ui.value.copy(path = ui.value.path.take(event.level))
                is SearchEvent.NodeClicked -> return drill(event.node)
                is SearchEvent.RegionChosen -> return choose(event.filter)
                is SearchEvent.CategoryChosen -> {
                    filter.setCategory(event.category)
                    return true
                }
            }
            return false
        }

        private fun drill(node: RegionNode): Boolean {
            if (node.children.isEmpty() || ui.value.path.size >= 2) return choose(node.filter)
            ui.value = ui.value.copy(path = ui.value.path + node.name)
            return false
        }

        private fun choose(region: RegionFilter): Boolean {
            filter.setRegion(region)
            return true
        }

        private companion object {
            fun pathOf(region: RegionFilter): List<String> =
                when (region) {
                    is RegionFilter.Dong -> listOf(region.sido, region.sigungu)
                    is RegionFilter.Sigungu -> listOf(region.sido, region.sigungu)
                    is RegionFilter.Sido -> listOf(region.sido)
                    RegionFilter.All -> emptyList()
                }
        }
    }
