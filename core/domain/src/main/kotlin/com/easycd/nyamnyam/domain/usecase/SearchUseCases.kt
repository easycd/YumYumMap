package com.easycd.nyamnyam.domain.usecase

import com.easycd.nyamnyam.domain.model.Category
import com.easycd.nyamnyam.domain.model.CategoryCount
import com.easycd.nyamnyam.domain.model.Place
import com.easycd.nyamnyam.domain.model.RegionChip
import com.easycd.nyamnyam.domain.model.RegionFilter
import com.easycd.nyamnyam.domain.model.RegionNode
import com.easycd.nyamnyam.domain.port.PlaceRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** 맛집이 있는 지역만으로 시·도 → 시·군·구 → 동 목록을 만든다. 맛집 많은 순. */
class ObserveRegionTree
    @Inject
    constructor(
        private val places: PlaceRepository,
    ) {
        operator fun invoke(): Flow<List<RegionNode>> = places.observeAll().map(::build)

        private fun build(all: List<Place>): List<RegionNode> =
            all
                .groupBy { it.region.sido }
                .filterKeys { it.isNotBlank() }
                .map { (sido, inSido) ->
                    RegionNode(sido, RegionFilter.Sido(sido), inSido.size, sigunguNodes(sido, inSido))
                }.sortedWith(byCount)

        private fun sigunguNodes(
            sido: String,
            inSido: List<Place>,
        ) = inSido
            .groupBy { it.region.sigungu }
            .filterKeys { it.isNotBlank() }
            .map { (sigungu, inSigungu) ->
                RegionNode(
                    sigungu,
                    RegionFilter.Sigungu(sido, sigungu),
                    inSigungu.size,
                    inSigungu
                        .groupBy { it.region.dong }
                        .filterKeys { it.isNotBlank() }
                        .map { (dong, inDong) ->
                            RegionNode(dong, RegionFilter.Dong(sido, sigungu, dong), inDong.size)
                        }.sortedWith(byCount),
                )
            }.sortedWith(byCount)

        private val byCount = compareByDescending<RegionNode> { it.count }.thenBy { it.name }
    }

/** 목록 위 지역 칩. 맛집이 많은 시·군·구부터 [LIMIT]개. */
class ObserveRegionChips
    @Inject
    constructor(
        private val places: PlaceRepository,
    ) {
        operator fun invoke(): Flow<List<RegionChip>> =
            places.observeAll().map { all ->
                all
                    .filter { it.region.sido.isNotBlank() && it.region.sigungu.isNotBlank() }
                    .groupingBy { RegionFilter.Sigungu(it.region.sido, it.region.sigungu) }
                    .eachCount()
                    .map { (filter, count) -> RegionChip(filter, count) }
                    .sortedWith(compareByDescending<RegionChip> { it.count }.thenBy { it.filter.label })
                    .take(LIMIT)
            }

        companion object {
            const val LIMIT = 5
        }
    }

/** 가게 이름에 [query]가 들어간 맛집. 가나다순. 빈 검색어면 전부. */
class SearchPlacesByName
    @Inject
    constructor(
        private val places: PlaceRepository,
    ) {
        operator fun invoke(query: String): Flow<List<Place>> =
            places.observeAll().map { all ->
                val q = query.trim()
                all
                    .filter { q.isEmpty() || it.name.contains(q, ignoreCase = true) }
                    .sortedWith(compareBy<Place> { it.name }.thenByDescending { it.createdAt })
            }
    }

/** 맛집이 있는 음식 종류와 그 수. */
class ObserveCategoryCounts
    @Inject
    constructor(
        private val places: PlaceRepository,
    ) {
        operator fun invoke(): Flow<List<CategoryCount>> =
            places.observeAll().map { all ->
                Category.entries.map { c -> CategoryCount(c, all.count { it.category == c }) }.filter { it.count > 0 }
            }
    }
