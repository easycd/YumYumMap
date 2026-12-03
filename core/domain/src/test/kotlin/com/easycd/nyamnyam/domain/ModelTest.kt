package com.easycd.nyamnyam.domain

import com.easycd.nyamnyam.domain.model.Category
import com.easycd.nyamnyam.domain.model.DraftError
import com.easycd.nyamnyam.domain.model.PlaceDraft
import com.easycd.nyamnyam.domain.model.PlaceFilter
import com.easycd.nyamnyam.domain.model.PlaceSort
import com.easycd.nyamnyam.domain.model.Rating
import com.easycd.nyamnyam.domain.model.Region
import com.easycd.nyamnyam.domain.model.RegionFilter
import com.easycd.nyamnyam.domain.model.RegionParser
import com.easycd.nyamnyam.testing.BUSAN
import com.easycd.nyamnyam.testing.MAPO_SEOGYO
import com.easycd.nyamnyam.testing.MAPO_YEONNAM
import com.easycd.nyamnyam.testing.SEONGDONG
import com.easycd.nyamnyam.testing.place
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ModelTest {
    @Test
    @DisplayName("평균은 매긴 별점만으로 계산한다")
    fun case01() {
        assertEquals(4.5, Rating(taste = 5, clean = 4, mood = 0).average)
        assertEquals(13.0 / 3, Rating(5, 4, 4).average)
    }

    @Test
    @DisplayName("하나도 안 매기면 평균이 없다")
    fun case02() {
        assertNull(Rating.NONE.average)
    }

    @Test
    @DisplayName("별점은 0에서 5 사이여야 한다")
    fun case03() {
        assertThrows<IllegalArgumentException> { Rating(taste = 6) }
    }

    @Test
    @DisplayName("지번 주소에서 지역 3단계를 따낸다")
    fun case04() {
        assertEquals(Region("서울", "마포구", "연남동"), RegionParser.parse("서울 마포구 연남동 239-10"))
        assertEquals(Region("경기", "수원시 영통구", "매탄동"), RegionParser.parse("경기 수원시 영통구 매탄동 12"))
        assertEquals(Region("서울", "성동구", "성수동1가"), RegionParser.parse("서울 성동구 성수동1가 685"))
    }

    @Test
    @DisplayName("도로명 주소에는 동이 없어 비워 둔다")
    fun case05() {
        assertEquals(Region("서울", "마포구", ""), RegionParser.parse("서울 마포구 동교로38길 12"))
    }

    @Test
    @DisplayName("빈 주소는 지역 없음")
    fun case06() {
        assertEquals(Region.UNKNOWN, RegionParser.parse("  "))
    }

    @Test
    @DisplayName("지역 조건은 아래 단계를 모두 포함한다")
    fun case07() {
        assertTrue(RegionFilter.All.matches(BUSAN))
        assertTrue(RegionFilter.Sido("서울").matches(MAPO_YEONNAM))
        assertTrue(RegionFilter.Sigungu("서울", "마포구").matches(MAPO_SEOGYO))
        assertFalse(RegionFilter.Sigungu("서울", "마포구").matches(SEONGDONG))
        assertFalse(RegionFilter.Dong("서울", "마포구", "연남동").matches(MAPO_SEOGYO))
    }

    @Test
    @DisplayName("조건은 지역과 종류를 함께 건다")
    fun case08() {
        val filter = PlaceFilter(RegionFilter.Sigungu("서울", "마포구"), Category.CHINESE)
        assertFalse(filter.matches(place(category = Category.KOREAN)))
        assertTrue(filter.matches(place(category = Category.CHINESE)))
        assertFalse(filter.matches(place(category = Category.CHINESE, region = BUSAN)))
    }

    @Test
    @DisplayName("평균 높은 순은 별점 없는 곳을 맨 뒤로 보낸다")
    fun case09() {
        val high = place(1, rating = Rating(5, 5, 5))
        val low = place(2, rating = Rating(3, 3, 3))
        val none = place(3, rating = Rating.NONE)
        assertEquals(listOf(high, low, none), listOf(none, low, high).sortedWith(PlaceSort.TOP_RATED.comparator))
    }

    @Test
    @DisplayName("정렬은 누를 때마다 다음 기준으로 넘어간다")
    fun case10() {
        assertEquals(PlaceSort.TOP_RATED, PlaceSort.NEWEST.next())
        assertEquals(PlaceSort.NEWEST, PlaceSort.TOP_RATED.next())
    }

    @Test
    @DisplayName("가게 이름과 주소가 비면 저장할 수 없다")
    fun case11() {
        assertEquals(setOf(DraftError.NAME_REQUIRED, DraftError.ADDRESS_REQUIRED), PlaceDraft().validate())
        assertTrue(PlaceDraft(name = "가게", address = "서울").validate().isEmpty())
    }

    @Test
    @DisplayName("모르는 종류 값은 기타로 읽는다")
    fun case12() {
        assertEquals(Category.ETC, Category.fromKey("japanese"))
        assertEquals(Category.KOREAN, Category.fromKey("korean"))
    }

    @Test
    @DisplayName("카페와 관광지는 정한 글자로 저장되고 다시 읽힌다. 고르는 순서는 한식, 양식, 중식, 카페, 관광지, 기타")
    fun cafeAndAttraction() {
        assertEquals("cafe", Category.CAFE.key)
        assertEquals("attraction", Category.ATTRACTION.key)
        Category.entries.forEach { assertEquals(it, Category.fromKey(it.key)) }
        assertEquals(
            listOf(
                Category.KOREAN,
                Category.WESTERN,
                Category.CHINESE,
                Category.CAFE,
                Category.ATTRACTION,
                Category.ETC,
            ),
            Category.entries,
        )
    }

    @Test
    @DisplayName("시·도의 긴 이름과 나라 이름을 짧게 맞춘다")
    fun case13() {
        assertEquals(Region("서울", "마포구", "연남동"), RegionParser.parse("대한민국 서울특별시 마포구 연남동 239-10"))
        assertEquals(Region("경기", "성남시 분당구", "삼평동"), RegionParser.parse("경기도 성남시 분당구 삼평동 681"))
        assertEquals(Region("제주", "제주시", "삼도이동"), RegionParser.parse("제주특별자치도 제주시 삼도이동 1"))
        assertEquals("서울 마포구 동교로38길 12", RegionParser.normalizeAddress("대한민국 서울특별시 마포구 동교로38길 12"))
        assertEquals("부산", RegionParser.normalizeSido("부산광역시"))
        assertEquals("서울", RegionParser.normalizeSido("서울"))
    }
}
