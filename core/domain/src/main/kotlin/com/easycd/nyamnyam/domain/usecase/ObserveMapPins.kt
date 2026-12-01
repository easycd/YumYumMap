package com.easycd.nyamnyam.domain.usecase

import com.easycd.nyamnyam.domain.model.MapPin
import com.easycd.nyamnyam.domain.model.PlaceFilter
import com.easycd.nyamnyam.domain.model.PlaceSort
import com.easycd.nyamnyam.domain.port.PlaceRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** 조건에 맞고 좌표가 있는 맛집을 핀으로 만든다. 같은 자리의 맛집은 한 핀으로 묶는다. */
class ObserveMapPins
    @Inject
    constructor(
        private val places: PlaceRepository,
    ) {
        operator fun invoke(filter: PlaceFilter): Flow<List<MapPin>> =
            places.observeAll().map { all ->
                all
                    .filter { it.location != null && filter.matches(it) }
                    .sortedWith(PlaceSort.NEWEST.comparator)
                    .groupBy { it.location!! }
                    .map { (point, here) -> MapPin(point, here) }
            }
    }
