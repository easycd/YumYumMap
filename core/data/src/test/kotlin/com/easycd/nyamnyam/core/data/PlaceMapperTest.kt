package com.easycd.nyamnyam.core.data

import com.easycd.nyamnyam.core.data.db.PhotoEntity
import com.easycd.nyamnyam.core.data.db.PlaceMapper
import com.easycd.nyamnyam.core.data.db.PlaceWithPhotos
import com.easycd.nyamnyam.core.data.device.IntentExternalLinks
import com.easycd.nyamnyam.domain.model.Category
import com.easycd.nyamnyam.domain.model.GeoPoint
import com.easycd.nyamnyam.domain.model.OpeningHours
import com.easycd.nyamnyam.domain.model.Parking
import com.easycd.nyamnyam.domain.model.Photo
import com.easycd.nyamnyam.domain.model.Region
import com.easycd.nyamnyam.testing.MAPO_YEONNAM
import com.easycd.nyamnyam.testing.place
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PlaceMapperTest {
    @Test
    @DisplayName("맛집을 DB 행으로 바꿨다가 되돌리면 같은 맛집이다")
    fun roundTrip() {
        val original =
            place(id = 7, photos = listOf(Photo("a.jpg"), Photo("b.jpg"), Photo("c.jpg")))
                .copy(parking = Parking.AVAILABLE, hours = OpeningHours("매일 11:00~21:00, 월 휴무"), memo = "면이 쫄깃해요")
        val entity = PlaceMapper.toEntity(original)
        val photos = PlaceMapper.photoNames(original).mapIndexed { i, name -> PhotoEntity(i + 1L, 7, name, i) }

        assertEquals(original, PlaceMapper.toDomain(PlaceWithPhotos(entity, photos)))
    }

    @Test
    @DisplayName("사진은 sort_order 순서로 돌아온다. 0이 대표 사진")
    fun photoOrder() {
        val entity = PlaceMapper.toEntity(place(id = 1))
        val shuffled =
            listOf(
                PhotoEntity(1, 1, "third.jpg", 2),
                PhotoEntity(2, 1, "first.jpg", 0),
                PhotoEntity(3, 1, "second.jpg", 1),
            )

        val photos = PlaceMapper.toDomain(PlaceWithPhotos(entity, shuffled)).photos

        assertEquals(listOf("first.jpg", "second.jpg", "third.jpg"), photos.map { it.fileName })
    }

    @Test
    @DisplayName("좌표가 없으면 지도에 나오지 않는 맛집이 된다")
    fun missingLocation() {
        val entity = PlaceMapper.toEntity(place(id = 1, location = null))

        assertNull(entity.lat)
        assertNull(PlaceMapper.toDomain(PlaceWithPhotos(entity, emptyList())).location)
    }

    @Test
    @DisplayName("모르는 값은 기본값으로 읽는다: 종류는 기타, 주차는 모름")
    fun unknownKeys() {
        val entity = PlaceMapper.toEntity(place(id = 1)).copy(category = "japanese", parking = "maybe")

        val read = PlaceMapper.toDomain(PlaceWithPhotos(entity, emptyList()))

        assertEquals(Category.ETC, read.category)
        assertEquals(Parking.UNKNOWN, read.parking)
    }

    @Test
    @DisplayName("운영시간이 없던 행은 빈 운영시간으로 읽는다")
    fun emptyHours() {
        val entity = PlaceMapper.toEntity(place(id = 1))

        assertEquals("", entity.hours)
        assertEquals(OpeningHours.EMPTY, PlaceMapper.toDomain(PlaceWithPhotos(entity, emptyList())).hours)
    }

    @Test
    @DisplayName("주차 값은 문서에 정한 글자로 저장한다")
    fun parkingKeys() {
        assertEquals("available", PlaceMapper.parkingKey(Parking.AVAILABLE))
        assertEquals("unavailable", PlaceMapper.parkingKey(Parking.UNAVAILABLE))
        assertEquals("unknown", PlaceMapper.parkingKey(Parking.UNKNOWN))
    }

    @Test
    @DisplayName("네이버 검색어는 '가게 이름 + 구 이름'이다")
    fun naverQuery() {
        assertEquals("골목 손칼국수 마포구", IntentExternalLinks.searchQuery(place(region = MAPO_YEONNAM)))
        val bundang = place(name = "판교 칼국수", region = Region("경기", "성남시 분당구", "삼평동"), location = GeoPoint(37.4, 127.1))
        assertEquals("판교 칼국수 분당구", IntentExternalLinks.searchQuery(bundang))
        assertEquals("이름만", IntentExternalLinks.searchQuery(place(name = "이름만", region = Region.UNKNOWN)))
    }
}
