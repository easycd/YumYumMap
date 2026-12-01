package com.easycd.nyamnyam.domain.model

/**
 * 주소 글자에서 지역 3단계를 따낸다. 인터넷이 없어 주소 변환을 쓸 수 없을 때의 대비책이다.
 * 도로명 주소에는 동 이름이 없으므로 그때는 동이 비어 있다.
 */
object RegionParser {
    private val sigunguEndings = listOf("시", "군", "구")
    private val dongPattern = Regex(""".+(동|읍|면|리|가)$|.+동\d+가$""")

    fun parse(address: String): Region {
        val tokens = address.trim().split(Regex("""\s+""")).filter { it.isNotBlank() }
        if (tokens.isEmpty()) return Region.UNKNOWN
        val sido = tokens.first()
        val rest = tokens.drop(1)
        val sigunguTokens = rest.takeWhile { token -> sigunguEndings.any(token::endsWith) }.take(2)
        val dong = rest.drop(sigunguTokens.size).firstOrNull { dongPattern.matches(it) }.orEmpty()
        return Region(sido, sigunguTokens.joinToString(" "), dong)
    }
}
