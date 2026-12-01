package com.easycd.nyamnyam.domain.state

import com.easycd.nyamnyam.domain.model.Category
import com.easycd.nyamnyam.domain.model.PlaceFilter
import com.easycd.nyamnyam.domain.model.PlaceSort
import com.easycd.nyamnyam.domain.model.RegionFilter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton

/** 목록, 지도, 찾기가 함께 쓰는 조건을 한 곳에 둔다. 화면끼리 값을 주고받지 않는다. */
@Singleton
class PlaceFilterHolder
    @Inject
    constructor() {
        private val state = MutableStateFlow(PlaceFilter())
        val flow: StateFlow<PlaceFilter> = state.asStateFlow()

        fun setRegion(region: RegionFilter) = state.update { it.copy(region = region) }

        fun setCategory(category: Category?) = state.update { it.copy(category = category) }

        fun toggleSort() = state.update { it.copy(sort = it.sort.next()) }

        fun setSort(sort: PlaceSort) = state.update { it.copy(sort = sort) }

        /** 지역과 종류 조건을 지운다. 정렬은 그대로 둔다. */
        fun clear() = state.update { it.copy(region = RegionFilter.All, category = null) }
    }
