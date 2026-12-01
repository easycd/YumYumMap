package com.easycd.nyamnyam.feature.list

import androidx.compose.runtime.Immutable
import com.easycd.nyamnyam.domain.model.Category
import com.easycd.nyamnyam.domain.model.Place
import com.easycd.nyamnyam.domain.model.PlaceFilter
import com.easycd.nyamnyam.domain.model.PlaceId
import com.easycd.nyamnyam.domain.model.RegionFilter

/** S01 목록 화면에 필요한 값 전부. 화면은 이것을 그리기만 한다. */
@Immutable
data class ListUiState(
    val loading: Boolean = true,
    /** 조건에 맞는 맛집. 정렬된 상태 */
    val places: List<Place> = emptyList(),
    /** 저장한 맛집이 하나라도 있는가. 없으면 '첫 맛집 추가' 안내를 보여 준다. */
    val hasAnyPlace: Boolean = false,
    val filter: PlaceFilter = PlaceFilter(),
    /** 지역 칩. 맛집이 많은 시·군·구 5개. 찾기에서 고른 지역은 맨 앞에 붙는다. */
    val regionChips: List<RegionFilter> = emptyList(),
    /** 방금 저장해서 한 번 반짝일 맛집 */
    val highlight: PlaceId? = null,
) {
    val showEmpty: Boolean get() = !loading && !hasAnyPlace
    val showNoResult: Boolean get() = !loading && hasAnyPlace && places.isEmpty()

    /** 음식 종류 막대의 칸. null은 전체. */
    val categoryOptions: List<Category?> get() = listOf(null) + Category.entries
}

sealed interface ListEvent {
    data class RegionPicked(
        val region: RegionFilter,
    ) : ListEvent

    data class CategoryPicked(
        val category: Category?,
    ) : ListEvent

    data object SortToggled : ListEvent

    data object FilterCleared : ListEvent

    /** 방금 저장한 맛집. 그 카드가 한 번 반짝인다. */
    data class Highlighted(
        val id: PlaceId,
    ) : ListEvent

    /** 반짝임을 다 보여 줬다. */
    data object HighlightShown : ListEvent
}
