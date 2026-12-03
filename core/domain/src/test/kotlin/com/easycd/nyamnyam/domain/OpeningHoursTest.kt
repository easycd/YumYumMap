package com.easycd.nyamnyam.domain

import com.easycd.nyamnyam.domain.model.GeoPoint
import com.easycd.nyamnyam.domain.model.OpeningHours
import com.easycd.nyamnyam.domain.model.PlaceDraft
import com.easycd.nyamnyam.testing.MAPO_YEONNAM
import com.easycd.nyamnyam.testing.T0
import com.easycd.nyamnyam.testing.place
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class OpeningHoursTest {
    @Test
    @DisplayName("적는 중에는 줄바꿈만 띄어쓰기로 바꾸고 60자에서 자른다")
    fun typing() {
        assertEquals("매일 11:00~21:00 월 휴무", OpeningHours.of("매일 11:00~21:00\n월 휴무").text)
        assertEquals("11시 ", OpeningHours.of("11시 ").text)
        assertEquals(OpeningHours.MAX_LENGTH, OpeningHours.of("가".repeat(80)).text.length)
    }

    @Test
    @DisplayName("저장할 때는 앞뒤 공백을 지우고, 공백뿐이면 빈 값이다")
    fun saving() {
        val draft = PlaceDraft(name = "가게", address = "주소", hours = OpeningHours("  매일 11:00~21:00 "))
        val place = draft.toPlace(GeoPoint(37.5, 127.0), MAPO_YEONNAM, T0)

        assertEquals("매일 11:00~21:00", place.hours.text)
        assertTrue(OpeningHours("   ").isBlank)
        assertFalse(OpeningHours("매일").isBlank)
    }

    @Test
    @DisplayName("고치기로 열면 운영시간이 그대로 채워지고, 중복 판단에는 쓰지 않는다")
    fun editing() {
        val saved = place(id = 1).copy(hours = OpeningHours("화~일 12:00~22:00"))
        val draft = PlaceDraft.from(saved)

        assertEquals(saved.hours, draft.hours)
        assertEquals(saved.duplicateKey, draft.copy(hours = OpeningHours.EMPTY).duplicateKey)
    }
}
