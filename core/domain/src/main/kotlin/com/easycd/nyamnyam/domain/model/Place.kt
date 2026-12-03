package com.easycd.nyamnyam.domain.model

import java.time.Instant

/** 맛집 하나. 값은 바꾸지 않고 copy()로 새로 만든다. */
data class Place(
    val id: PlaceId,
    val name: String,
    val category: Category,
    val address: String,
    val region: Region,
    /** 지도에서 찾지 못한 주소면 null. 목록에는 나오고 지도에는 나오지 않는다. */
    val location: GeoPoint?,
    val rating: Rating,
    val parking: Parking,
    /** 비어 있어도 된다. */
    val hours: OpeningHours = OpeningHours.EMPTY,
    val memo: String,
    /** 최대 [MAX_PHOTOS]장. 맨 앞이 대표 사진. */
    val photos: List<Photo>,
    val createdAt: Instant,
) {
    /** 같은 가게인지 가리는 기준: 가게 이름, 시, 동, 음식 종류. */
    val duplicateKey: DuplicateKey
        get() = DuplicateKey(name.trim(), region.sido, region.dong, category)

    companion object {
        const val MAX_PHOTOS = 5
    }
}

@JvmInline
value class PlaceId(
    val value: Long,
) {
    val isNew: Boolean get() = value == 0L

    companion object {
        /** 아직 저장하지 않은 맛집. */
        val NEW = PlaceId(0)
    }
}

data class DuplicateKey(
    val name: String,
    val sido: String,
    val dong: String,
    val category: Category,
)

data class Photo(
    /** 앱 전용 폴더 안의 파일 이름. */
    val fileName: String,
)

data class GeoPoint(
    val lat: Double,
    val lng: Double,
)

enum class Parking { AVAILABLE, UNAVAILABLE, UNKNOWN }
