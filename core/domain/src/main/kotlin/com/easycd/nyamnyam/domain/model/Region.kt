package com.easycd.nyamnyam.domain.model

/** 지역 3단계. 예: 서울 / 마포구 / 연남동. 주소에서 자동으로 정해진다. */
data class Region(
    val sido: String,
    val sigungu: String,
    val dong: String,
) {
    /** 목록의 지역 칩에 쓰는 이름. 예: "서울 마포구" */
    val sigunguLabel: String get() = listOf(sido, sigungu).filter { it.isNotBlank() }.joinToString(" ")

    val fullLabel: String get() = listOf(sido, sigungu, dong).filter { it.isNotBlank() }.joinToString(" ")

    companion object {
        val UNKNOWN = Region("", "", "")
    }
}

/** 지역으로 거르는 조건. 단계마다 그 아래 지역을 모두 포함한다. */
sealed interface RegionFilter {
    fun matches(region: Region): Boolean

    val label: String

    data object All : RegionFilter {
        override fun matches(region: Region) = true

        override val label = ""
    }

    data class Sido(
        val sido: String,
    ) : RegionFilter {
        override fun matches(region: Region) = region.sido == sido

        override val label get() = sido
    }

    data class Sigungu(
        val sido: String,
        val sigungu: String,
    ) : RegionFilter {
        override fun matches(region: Region) = region.sido == sido && region.sigungu == sigungu

        override val label get() = "$sido $sigungu"
    }

    data class Dong(
        val sido: String,
        val sigungu: String,
        val dong: String,
    ) : RegionFilter {
        override fun matches(region: Region) = region.sido == sido && region.sigungu == sigungu && region.dong == dong

        override val label get() = "$sido $sigungu $dong"
    }
}

/** 찾기 화면의 지역 목록 한 줄. 맛집이 있는 지역만 만들어진다. */
data class RegionNode(
    val name: String,
    val filter: RegionFilter,
    val count: Int,
    val children: List<RegionNode> = emptyList(),
)

/** 목록 위 지역 칩 하나. */
data class RegionChip(
    val filter: RegionFilter.Sigungu,
    val count: Int,
)
