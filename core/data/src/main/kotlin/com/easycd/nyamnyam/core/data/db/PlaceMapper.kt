package com.easycd.nyamnyam.core.data.db

import com.easycd.nyamnyam.domain.model.Category
import com.easycd.nyamnyam.domain.model.GeoPoint
import com.easycd.nyamnyam.domain.model.OpeningHours
import com.easycd.nyamnyam.domain.model.Parking
import com.easycd.nyamnyam.domain.model.Photo
import com.easycd.nyamnyam.domain.model.Place
import com.easycd.nyamnyam.domain.model.PlaceId
import com.easycd.nyamnyam.domain.model.Rating
import com.easycd.nyamnyam.domain.model.Region
import java.time.Instant

/** DB 표와 도메인 모델을 서로 바꾼다. DB 칸을 바꿔도 도메인과 화면은 그대로다. */
internal object PlaceMapper {
    fun toDomain(row: PlaceWithPhotos): Place {
        val p = row.place
        return Place(
            id = PlaceId(p.id),
            name = p.name,
            category = Category.fromKey(p.category),
            address = p.address,
            region = Region(p.sido, p.sigungu, p.dong),
            location = if (p.lat != null && p.lng != null) GeoPoint(p.lat, p.lng) else null,
            rating =
                Rating(
                    p.taste.coerceIn(0, Rating.MAX),
                    p.clean.coerceIn(0, Rating.MAX),
                    p.mood.coerceIn(0, Rating.MAX),
                ),
            parking = parkingOf(p.parking),
            hours = OpeningHours(p.hours),
            memo = p.memo,
            photos = row.photos.sortedBy { it.sortOrder }.map { Photo(it.fileName) },
            createdAt = Instant.ofEpochMilli(p.createdAt),
        )
    }

    fun toEntity(place: Place): PlaceEntity =
        PlaceEntity(
            id = place.id.value,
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
            parking = parkingKey(place.parking),
            hours = place.hours.text,
            memo = place.memo,
            createdAt = place.createdAt.toEpochMilli(),
        )

    fun photoNames(place: Place): List<String> = place.photos.map { it.fileName }

    fun parkingKey(parking: Parking): String =
        when (parking) {
            Parking.AVAILABLE -> "available"
            Parking.UNAVAILABLE -> "unavailable"
            Parking.UNKNOWN -> "unknown"
        }

    fun parkingOf(key: String): Parking =
        when (key) {
            "available" -> Parking.AVAILABLE
            "unavailable" -> Parking.UNAVAILABLE
            else -> Parking.UNKNOWN
        }
}
