package com.easycd.nyamnyam.domain.model

/**
 * 음식 종류(카페와 관광지도 함께 고른다). 핀 그림이나 색 같은 화면 정보는 여기에 두지 않고 core:ui가 종류별로 짝지어 둔다.
 * [key]는 DB와 백업 파일에 저장되는 값이라 바꾸면 안 된다.
 */
enum class Category(
    val key: String,
) {
    KOREAN("korean"),
    WESTERN("western"),
    CHINESE("chinese"),
    CAFE("cafe"),
    ATTRACTION("attraction"),
    ETC("etc"),
    ;

    companion object {
        val DEFAULT = ETC

        fun fromKey(key: String): Category = entries.firstOrNull { it.key == key } ?: DEFAULT
    }
}
