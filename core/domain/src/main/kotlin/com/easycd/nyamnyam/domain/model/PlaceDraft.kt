package com.easycd.nyamnyam.domain.model

import java.time.Instant

/** 추가·수정 화면에서 적고 있는 내용. 저장할 때 [Place]가 된다. */
data class PlaceDraft(
    val id: PlaceId = PlaceId.NEW,
    val name: String = "",
    val category: Category = Category.DEFAULT,
    val address: String = "",
    val region: Region = Region.UNKNOWN,
    /** GPS나 위치 정하기로 이미 아는 좌표. 주소를 직접 고치면 null로 돌린다. */
    val location: GeoPoint? = null,
    val rating: Rating = Rating.NONE,
    val parking: Parking = Parking.UNKNOWN,
    val hours: OpeningHours = OpeningHours.EMPTY,
    val memo: String = "",
    val photos: List<Photo> = emptyList(),
    val createdAt: Instant? = null,
) {
    val isNew: Boolean get() = id.isNew

    val canAddPhoto: Boolean get() = photos.size < Place.MAX_PHOTOS

    /** 빠진 필수 항목. 비어 있으면 저장할 수 있다. */
    fun validate(): Set<DraftError> =
        buildSet {
            if (name.isBlank()) add(DraftError.NAME_REQUIRED)
            if (address.isBlank()) add(DraftError.ADDRESS_REQUIRED)
        }

    val duplicateKey: DuplicateKey
        get() = DuplicateKey(name.trim(), region.sido, region.dong, category)

    fun toPlace(
        location: GeoPoint?,
        region: Region,
        now: Instant,
    ): Place =
        Place(
            id = id,
            name = name.trim(),
            category = category,
            address = address.trim(),
            region = region,
            location = location,
            rating = rating,
            parking = parking,
            hours = hours.normalized(),
            memo = memo.trim(),
            photos = photos.take(Place.MAX_PHOTOS),
            createdAt = createdAt ?: now,
        )

    companion object {
        fun from(place: Place): PlaceDraft =
            PlaceDraft(
                id = place.id,
                name = place.name,
                category = place.category,
                address = place.address,
                region = place.region,
                location = place.location,
                rating = place.rating,
                parking = place.parking,
                hours = place.hours,
                memo = place.memo,
                photos = place.photos,
                createdAt = place.createdAt,
            )
    }
}

enum class DraftError { NAME_REQUIRED, ADDRESS_REQUIRED }

/** 좌표와 주소를 서로 바꾼 결과. */
data class ResolvedAddress(
    val address: String,
    val region: Region,
    val location: GeoPoint,
)
