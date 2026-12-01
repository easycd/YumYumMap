package com.easycd.nyamnyam.core.data.repository

import com.easycd.nyamnyam.core.data.db.PlaceDao
import com.easycd.nyamnyam.core.data.db.PlaceMapper
import com.easycd.nyamnyam.domain.model.Place
import com.easycd.nyamnyam.domain.model.PlaceId
import com.easycd.nyamnyam.domain.port.PlaceRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** 맛집 저장소의 Room 구현. 기록이 바뀌는 일은 DAO의 트랜잭션 하나로 묶는다. */
class RoomPlaceRepository
    @Inject
    constructor(
        private val dao: PlaceDao,
    ) : PlaceRepository {
        override fun observeAll(): Flow<List<Place>> =
            dao
                .observeAll()
                .map { rows -> rows.map(PlaceMapper::toDomain) }
                .distinctUntilChanged()

        override fun observe(id: PlaceId): Flow<Place?> =
            dao
                .observe(id.value)
                .map { row -> row?.let(PlaceMapper::toDomain) }
                .distinctUntilChanged()

        override suspend fun get(id: PlaceId): Place? = dao.get(id.value)?.let(PlaceMapper::toDomain)

        override suspend fun getAll(): List<Place> = dao.getAll().map(PlaceMapper::toDomain)

        override suspend fun save(place: Place): PlaceId =
            PlaceId(dao.upsert(PlaceMapper.toEntity(place), PlaceMapper.photoNames(place)))

        override suspend fun delete(id: PlaceId) = dao.deletePlace(id.value)

        override suspend fun addAll(places: List<Place>) = dao.insertAll(places.map(::row))

        override suspend fun replaceAll(places: List<Place>) = dao.replaceAll(places.map(::row))

        private fun row(place: Place) = PlaceMapper.toEntity(place) to PlaceMapper.photoNames(place)
    }
