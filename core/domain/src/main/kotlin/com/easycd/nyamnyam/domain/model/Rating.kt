package com.easycd.nyamnyam.domain.model

/** 별점 3종. 각각 0~5이고 0은 안 매김. */
data class Rating(
    val taste: Int = 0,
    val clean: Int = 0,
    val mood: Int = 0,
) {
    init {
        require(listOf(taste, clean, mood).all { it in 0..MAX }) { "별점은 0~$MAX 사이여야 한다" }
    }

    /** 매긴 별점만의 평균. 하나도 안 매겼으면 null. */
    val average: Double?
        get() = listOf(taste, clean, mood).filter { it > 0 }.takeIf { it.isNotEmpty() }?.average()

    companion object {
        const val MAX = 5
        val NONE = Rating()
    }
}
