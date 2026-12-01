package com.easycd.nyamnyam.feature.edit

import androidx.lifecycle.SavedStateHandle
import com.easycd.nyamnyam.domain.model.GeoPoint
import com.easycd.nyamnyam.domain.model.Region
import com.easycd.nyamnyam.domain.model.ResolvedAddress

/**
 * 위치 정하기(S09)에서 고른 자리를 추가 화면(S02)에 넘기는 통로.
 * 두 화면은 서로를 부르지 않는다. app이 추가 화면의 화면 이동 기록(NavBackStackEntry)의 저장 상태에 값을 넣고,
 * 추가 화면으로 돌아오면 그 값을 꺼내 [EditRoute]에 넘긴다.
 * (화면 이동 기록의 저장 상태는 ViewModel이 받는 저장 상태와 다른 것이라, ViewModel이 직접 읽을 수 없다.)
 */
object PickedLocation {
    private const val ADDRESS = "picked.address"
    private const val LAT = "picked.lat"
    private const val LNG = "picked.lng"
    private const val SIDO = "picked.sido"
    private const val SIGUNGU = "picked.sigungu"
    private const val DONG = "picked.dong"

    fun deliver(
        handle: SavedStateHandle,
        picked: ResolvedAddress,
    ) {
        handle[LAT] = picked.location.lat
        handle[LNG] = picked.location.lng
        handle[SIDO] = picked.region.sido
        handle[SIGUNGU] = picked.region.sigungu
        handle[DONG] = picked.region.dong
        // 주소를 마지막에 넣는다. 추가 화면은 주소가 생기는 것을 신호로 읽는다.
        handle[ADDRESS] = picked.address
    }

    /** 새 값이 들어오면 주소가 바뀐다. */
    fun addressFlow(handle: SavedStateHandle) = handle.getStateFlow<String?>(ADDRESS, null)

    /** 넘어온 값. 지우지 않는다. */
    fun peek(handle: SavedStateHandle): ResolvedAddress? {
        val address = handle.get<String>(ADDRESS) ?: return null
        return ResolvedAddress(
            address = address,
            region = Region(handle[SIDO] ?: "", handle[SIGUNGU] ?: "", handle[DONG] ?: ""),
            location = GeoPoint(handle[LAT] ?: 0.0, handle[LNG] ?: 0.0),
        )
    }

    /** 다 쓴 값을 지운다. 같은 값을 두 번 쓰지 않는다. */
    fun clear(handle: SavedStateHandle) {
        listOf(ADDRESS, LAT, LNG, SIDO, SIGUNGU, DONG).forEach { handle.remove<Any>(it) }
    }
}
