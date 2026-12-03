package com.easycd.nyamnyam.core.data.backup

import com.easycd.nyamnyam.core.data.db.PlaceMapper
import com.easycd.nyamnyam.domain.model.Category
import com.easycd.nyamnyam.domain.model.GeoPoint
import com.easycd.nyamnyam.domain.model.OpeningHours
import com.easycd.nyamnyam.domain.model.Photo
import com.easycd.nyamnyam.domain.model.Place
import com.easycd.nyamnyam.domain.model.PlaceId
import com.easycd.nyamnyam.domain.model.Rating
import com.easycd.nyamnyam.domain.model.Region
import kotlinx.serialization.Serializable
import java.time.Instant

/**
 * 백업 파일(.nyam)의 모양(기술서 5장). ZIP 안에 manifest.json, places.json, photos/ 가 들어 있다.
 * 등록 항목이 늘면 [CURRENT_VERSION]을 올리고 읽기 쪽에서 옛 버전을 함께 읽는다.
 * 1: 처음 모양. 2: 운영시간(hours)이 더해졌다. 1에는 hours가 없어 빈 값으로 읽는다.
 */
internal object BackupFormat {
    const val APP_ID = "nyamnyam"
    const val CURRENT_VERSION = 2
    const val MANIFEST = "manifest.json"
    const val PLACES = "places.json"
    const val PHOTO_DIR = "photos/"
    const val EXTENSION = "nyam"
}

@Serializable
internal data class Manifest(
    val app: String,
    val formatVersion: Int,
    val appVersion: String,
    val createdAt: String,
    val placeCount: Int,
)

@Serializable
internal data class PlaceRecord(
    val name: String,
    val category: String,
    val address: String,
    val sido: String,
    val sigungu: String,
    val dong: String,
    val lat: Double? = null,
    val lng: Double? = null,
    val taste: Int = 0,
    val clean: Int = 0,
    val mood: Int = 0,
    val parking: String = "unknown",
    val hours: String = "",
    val memo: String = "",
    val photos: List<String> = emptyList(),
    val createdAt: Long,
) {
    fun toPlace(photoNames: List<String> = photos): Place =
        Place(
            id = PlaceId.NEW,
            name = name,
            category = Category.fromKey(category),
            address = address,
            region = Region(sido, sigungu, dong),
            location = if (lat != null && lng != null) GeoPoint(lat, lng) else null,
            rating = Rating(taste.coerceIn(0, Rating.MAX), clean.coerceIn(0, Rating.MAX), mood.coerceIn(0, Rating.MAX)),
            parking = PlaceMapper.parkingOf(parking),
            hours = OpeningHours.of(hours).normalized(),
            memo = memo,
            photos = photoNames.map(::Photo),
            createdAt = Instant.ofEpochMilli(createdAt),
        )

    companion object {
        fun of(place: Place) =
            PlaceRecord(
                name = place.name,
                category = place.category.key,
                address = place.address,
                sido = place.region.sido,
                sigungu = place.region.sigungu,
                dong = place.region.dong,
                lat = place.location?.lat,
                lng = place.location?.lng,
                taste = place.rating.taste,
                clean = place.rating.clean,
                mood = place.rating.mood,
                parking = PlaceMapper.parkingKey(place.parking),
                hours = place.hours.text,
                memo = place.memo,
                photos = place.photos.map { it.fileName },
                createdAt = place.createdAt.toEpochMilli(),
            )
    }
}
