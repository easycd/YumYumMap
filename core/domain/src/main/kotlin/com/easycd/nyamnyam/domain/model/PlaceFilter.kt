package com.easycd.nyamnyam.domain.model

/** 목록과 지도가 함께 쓰는 조건. */
data class PlaceFilter(
    val region: RegionFilter = RegionFilter.All,
    /** null이면 전체 종류. */
    val category: Category? = null,
    val sort: PlaceSort = PlaceSort.NEWEST,
) {
    val isFiltering: Boolean get() = region != RegionFilter.All || category != null

    fun matches(place: Place): Boolean =
        region.matches(place.region) && (category == null || place.category == category)
}

/** 정렬 기준. 기준을 늘리려면 값을 추가하고 [comparator]를 채운다. */
enum class PlaceSort(
    val comparator: Comparator<Place>,
) {
    NEWEST(compareByDescending<Place> { it.createdAt }.thenByDescending { it.id.value }),
    TOP_RATED(
        compareByDescending<Place> { it.rating.average ?: -1.0 }
            .thenByDescending { it.createdAt },
    ),
    ;

    fun next(): PlaceSort = entries[(ordinal + 1) % entries.size]
}
