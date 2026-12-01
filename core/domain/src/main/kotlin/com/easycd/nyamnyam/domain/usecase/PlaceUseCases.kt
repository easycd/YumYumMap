package com.easycd.nyamnyam.domain.usecase

import com.easycd.nyamnyam.domain.model.Place
import com.easycd.nyamnyam.domain.model.PlaceFilter
import com.easycd.nyamnyam.domain.model.PlaceId
import com.easycd.nyamnyam.domain.port.PhotoStore
import com.easycd.nyamnyam.domain.port.PlaceRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** 조건에 맞는 맛집을 정렬해서 흘려보낸다. */
class ObservePlaces
    @Inject
    constructor(
        private val places: PlaceRepository,
    ) {
        operator fun invoke(filter: PlaceFilter): Flow<List<Place>> =
            places.observeAll().map { all -> all.filter(filter::matches).sortedWith(filter.sort.comparator) }
    }

class ObservePlace
    @Inject
    constructor(
        private val places: PlaceRepository,
    ) {
        operator fun invoke(id: PlaceId): Flow<Place?> = places.observe(id)
    }

class GetPlace
    @Inject
    constructor(
        private val places: PlaceRepository,
    ) {
        suspend operator fun invoke(id: PlaceId): Place? = places.get(id)
    }

/** 맛집을 지우고 사진 파일도 함께 지운다. */
class DeletePlace
    @Inject
    constructor(
        private val places: PlaceRepository,
        private val photos: PhotoStore,
    ) {
        suspend operator fun invoke(id: PlaceId) {
            val place = places.get(id) ?: return
            places.delete(id)
            photos.delete(place.photos)
        }
    }
