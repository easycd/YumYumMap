package com.easycd.nyamnyam.core.ui.component

import com.easycd.nyamnyam.core.ui.category.style
import com.easycd.nyamnyam.domain.model.Category
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

class CategoryStyleTest {
    @Test
    @DisplayName("종류마다 이름, 핀 그림, 핀 색이 모두 달라 지도에서 한눈에 구분된다")
    fun distinct() {
        val styles = Category.entries.map { it.style() }

        assertEquals(styles.size, styles.map { it.label }.toSet().size)
        assertEquals(styles.size, styles.map { it.pin }.toSet().size)
        assertEquals(styles.size, styles.map { it.color }.toSet().size)
    }
}
