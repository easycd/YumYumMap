package com.easycd.nyamnyam.feature.list.component

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class KeepWordsTest {
    @Test
    fun `낱말 안 글자 사이에만 이음표가 들어가고 띄어쓰기는 그대로다`() {
        assertEquals("성⁠수 파⁠스⁠타", keepWords("성수 파스타"))
    }

    @Test
    fun `이음표를 빼면 원래 이름과 같다`() {
        val name = "마포 맛집 52"
        assertEquals(name, keepWords(name).replace("⁠", ""))
    }
}
