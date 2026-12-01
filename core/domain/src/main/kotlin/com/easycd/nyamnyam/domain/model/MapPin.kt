package com.easycd.nyamnyam.domain.model

/** 지도 위 핀 하나. 같은 자리의 맛집은 한 핀으로 묶인다. */
data class MapPin(
    val location: GeoPoint,
    /** 이 자리의 맛집. 최신순. 비어 있지 않다. */
    val places: List<Place>,
) {
    init {
        require(places.isNotEmpty()) { "핀에는 맛집이 하나 이상 있어야 한다" }
    }

    val isStacked: Boolean get() = places.size > 1

    /** 핀 모양과 이름에 쓰는 대표 맛집. */
    val lead: Place get() = places.first()
}

data class CategoryCount(
    val category: Category,
    val count: Int,
)
