package com.easycd.nyamnyam.core.data

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.easycd.nyamnyam.core.data.share.ShareTexts
import com.easycd.nyamnyam.core.data.share.TextListFormatter
import com.easycd.nyamnyam.domain.model.OpeningHours
import com.easycd.nyamnyam.testing.place
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/** 기기 테스트: 보내는 글에 운영시간은 적은 곳만 한 줄 들어간다. */
@RunWith(AndroidJUnit4::class)
class TextListFormatterTest {
    private val formatter = TextListFormatter(ShareTexts(ApplicationProvider.getApplicationContext()))

    @Test
    fun hoursLineOnlyWhenWritten() {
        val withHours = place(id = 1).copy(hours = OpeningHours("매일 11:00~21:00, 월 휴무"))
        val without = place(id = 2, name = "둘째")

        val blocks = formatter.text(listOf(withHours, without)).split("\n\n")

        assertEquals(
            listOf("1. 골목 손칼국수 (한식)", withHours.address, "운영시간 매일 11:00~21:00, 월 휴무"),
            blocks[1].lines().take(3),
        )
        assertEquals(3, blocks[2].lines().size)
        assertEquals(false, blocks[2].contains("운영시간"))
    }
}
