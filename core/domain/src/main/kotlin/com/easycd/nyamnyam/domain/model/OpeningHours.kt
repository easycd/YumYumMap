package com.easycd.nyamnyam.domain.model

/**
 * 운영시간. 지금은 "매일 11:00~21:00, 월 휴무"처럼 한 줄로 자유롭게 적는다(선택 항목).
 * 나중에 요일별 시간으로 바꾸더라도 이 타입 안쪽만 바꾸면 되도록 문자열을 감싸 둔다.
 */
@JvmInline
value class OpeningHours(
    val text: String,
) {
    val isBlank: Boolean get() = text.isBlank()

    /** 저장할 때 모양: 줄바꿈은 띄어쓰기로, 앞뒤 공백은 지우고, 길이는 [MAX_LENGTH]까지. */
    fun normalized(): OpeningHours = of(text).let { OpeningHours(it.text.trim()) }

    companion object {
        const val MAX_LENGTH = 60
        val EMPTY = OpeningHours("")

        /** 적는 중인 값: 줄바꿈만 없애고 길이를 자른다. 끝 공백은 더 적을 수 있게 남긴다. */
        fun of(raw: String): OpeningHours = OpeningHours(raw.replace(LINE_BREAKS, " ").take(MAX_LENGTH))

        private val LINE_BREAKS = Regex("[\r\n]+")
    }
}
