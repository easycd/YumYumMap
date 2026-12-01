package com.easycd.nyamnyam.domain.port

import com.easycd.nyamnyam.domain.model.Place
import com.easycd.nyamnyam.domain.model.PlaceId
import kotlinx.coroutines.flow.Flow

/** 맛집 저장소. 기록이 바뀌면 [observeAll]이 새 목록을 흘려보낸다. */
interface PlaceRepository {
    fun observeAll(): Flow<List<Place>>

    fun observe(id: PlaceId): Flow<Place?>

    suspend fun get(id: PlaceId): Place?

    suspend fun getAll(): List<Place>

    /** 새 맛집이면 추가, 있던 맛집이면 수정. 저장된 id를 돌려준다. */
    suspend fun save(place: Place): PlaceId

    suspend fun delete(id: PlaceId)

    /** 한 트랜잭션으로 여러 곳을 추가한다. */
    suspend fun addAll(places: List<Place>)

    /** 한 트랜잭션으로 지금 목록을 지우고 [places]로 바꾼다. */
    suspend fun replaceAll(places: List<Place>)
}
