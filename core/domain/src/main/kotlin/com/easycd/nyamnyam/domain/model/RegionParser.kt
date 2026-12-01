package com.easycd.nyamnyam.domain.model

/**
 * 주소 글자에서 지역 3단계를 따낸다. 인터넷이 없어 주소 변환을 쓸 수 없을 때의 대비책이다.
 * 도로명 주소에는 동 이름이 없으므로 그때는 동이 비어 있다.
 * 시·도는 짧은 이름으로 맞춘다. "서울특별시"와 "서울"이 다른 지역으로 갈라지지 않게 한다.
 */
object RegionParser {
    private val sigunguEndings = listOf("시", "군", "구")
    private val dongPattern = Regex(""".+(동|읍|면|리|가)$|.+동\d+가$""")
    private val countryPrefixes = setOf("대한민국", "한국")

    /** 시·도의 긴 이름을 목록과 찾기에 쓰는 짧은 이름으로. */
    private val sidoAliases =
        mapOf(
            "서울특별시" to "서울",
            "서울시" to "서울",
            "부산광역시" to "부산",
            "부산시" to "부산",
            "대구광역시" to "대구",
            "대구시" to "대구",
            "인천광역시" to "인천",
            "인천시" to "인천",
            "광주광역시" to "광주",
            "대전광역시" to "대전",
            "대전시" to "대전",
            "울산광역시" to "울산",
            "울산시" to "울산",
            "세종특별자치시" to "세종",
            "세종시" to "세종",
            "경기도" to "경기",
            "강원특별자치도" to "강원",
            "강원도" to "강원",
            "충청북도" to "충북",
            "충청남도" to "충남",
            "전북특별자치도" to "전북",
            "전라북도" to "전북",
            "전라남도" to "전남",
            "경상북도" to "경북",
            "경상남도" to "경남",
            "제주특별자치도" to "제주",
            "제주도" to "제주",
        )

    fun normalizeSido(sido: String): String = sidoAliases[sido] ?: sido

    /** 주소 앞의 나라 이름과 우편번호를 걷어 내고, 시·도를 짧은 이름으로 바꾼 주소. */
    fun normalizeAddress(address: String): String {
        val tokens = tokensOf(address)
        if (tokens.isEmpty()) return address.trim()
        return (listOf(normalizeSido(tokens.first())) + tokens.drop(1)).joinToString(" ")
    }

    fun parse(address: String): Region {
        val tokens = tokensOf(address)
        if (tokens.isEmpty()) return Region.UNKNOWN
        val sido = normalizeSido(tokens.first())
        val rest = tokens.drop(1)
        val sigunguTokens = rest.takeWhile { token -> sigunguEndings.any(token::endsWith) }.take(2)
        val dong = rest.drop(sigunguTokens.size).firstOrNull { dongPattern.matches(it) }.orEmpty()
        return Region(sido, sigunguTokens.joinToString(" "), dong)
    }

    private fun tokensOf(address: String): List<String> =
        address
            .trim()
            .split(Regex("""\s+"""))
            .filter { it.isNotBlank() }
            .dropWhile { it in countryPrefixes || it.all(Char::isDigit) }
}
