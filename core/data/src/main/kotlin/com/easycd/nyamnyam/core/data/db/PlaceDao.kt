package com.easycd.nyamnyam.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PlaceDao {
    @Transaction
    @Query("SELECT * FROM place ORDER BY created_at DESC, id DESC")
    fun observeAll(): Flow<List<PlaceWithPhotos>>

    @Transaction
    @Query("SELECT * FROM place WHERE id = :id")
    fun observe(id: Long): Flow<PlaceWithPhotos?>

    @Transaction
    @Query("SELECT * FROM place WHERE id = :id")
    suspend fun get(id: Long): PlaceWithPhotos?

    @Transaction
    @Query("SELECT * FROM place ORDER BY created_at DESC, id DESC")
    suspend fun getAll(): List<PlaceWithPhotos>

    @Query("SELECT file_name FROM photo")
    suspend fun allPhotoFileNames(): List<String>

    @Insert
    suspend fun insertPlace(place: PlaceEntity): Long

    @Update
    suspend fun updatePlace(place: PlaceEntity)

    @Insert
    suspend fun insertPhotos(photos: List<PhotoEntity>)

    @Query("DELETE FROM photo WHERE place_id = :placeId")
    suspend fun deletePhotosOf(placeId: Long)

    @Query("DELETE FROM place WHERE id = :id")
    suspend fun deletePlace(id: Long)

    @Query("DELETE FROM place")
    suspend fun deleteAllPlaces()

    /** 맛집과 사진 순서를 한 번에 바꾼다. 사진은 지우고 다시 넣어 순서를 맞춘다. */
    @Transaction
    suspend fun upsert(
        place: PlaceEntity,
        photoFileNames: List<String>,
    ): Long {
        val id =
            if (place.id == 0L) {
                insertPlace(place)
            } else {
                updatePlace(place)
                deletePhotosOf(place.id)
                place.id
            }
        insertPhotos(
            photoFileNames.mapIndexed {
                order,
                name,
                ->
                PhotoEntity(placeId = id, fileName = name, sortOrder = order)
            },
        )
        return id
    }

    @Transaction
    suspend fun insertAll(places: List<Pair<PlaceEntity, List<String>>>) {
        places.forEach { (place, photos) -> upsert(place.copy(id = 0), photos) }
    }

    @Transaction
    suspend fun replaceAll(places: List<Pair<PlaceEntity, List<String>>>) {
        deleteAllPlaces()
        insertAll(places)
    }
}
