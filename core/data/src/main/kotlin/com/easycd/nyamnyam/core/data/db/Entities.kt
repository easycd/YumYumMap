package com.easycd.nyamnyam.core.data.db

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

/** 맛집 표(기술서 5장). 도메인의 Place와 따로 두고 매퍼로 바꾼다. */
@Entity(
    tableName = "place",
    indices = [
        Index(value = ["sido", "sigungu", "dong"]),
        Index(value = ["category"]),
        Index(value = ["name"]),
        Index(value = ["created_at"]),
    ],
)
data class PlaceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    @ColumnInfo(defaultValue = "etc") val category: String,
    val address: String,
    val sido: String,
    val sigungu: String,
    val dong: String,
    val lat: Double?,
    val lng: Double?,
    val taste: Int,
    val clean: Int,
    val mood: Int,
    val parking: String,
    @ColumnInfo(defaultValue = "") val hours: String = "",
    val memo: String,
    @ColumnInfo(name = "created_at") val createdAt: Long,
)

/** 사진 표. 맛집을 지우면 같이 지워진다. sort_order 0이 대표 사진. */
@Entity(
    tableName = "photo",
    foreignKeys = [
        ForeignKey(
            entity = PlaceEntity::class,
            parentColumns = ["id"],
            childColumns = ["place_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["place_id"])],
)
data class PhotoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "place_id") val placeId: Long,
    @ColumnInfo(name = "file_name") val fileName: String,
    @ColumnInfo(name = "sort_order") val sortOrder: Int,
)

/** 맛집 한 곳과 그 사진들. */
data class PlaceWithPhotos(
    @Embedded val place: PlaceEntity,
    @Relation(parentColumn = "id", entityColumn = "place_id")
    val photos: List<PhotoEntity>,
)
