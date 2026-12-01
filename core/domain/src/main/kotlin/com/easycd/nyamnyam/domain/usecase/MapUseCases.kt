package com.easycd.nyamnyam.domain.usecase

import com.easycd.nyamnyam.domain.common.AppError
import com.easycd.nyamnyam.domain.common.Outcome
import com.easycd.nyamnyam.domain.model.AppPermission
import com.easycd.nyamnyam.domain.model.GeoPoint
import com.easycd.nyamnyam.domain.model.PermissionState
import com.easycd.nyamnyam.domain.port.Connectivity
import com.easycd.nyamnyam.domain.port.LocationProvider
import com.easycd.nyamnyam.domain.port.PermissionGate
import javax.inject.Inject

/** 지도의 '내 위치'와 위치 정하기의 처음 자리. 권한이 없으면 권한 오류를 돌려준다. */
class GetCurrentLocation
    @Inject
    constructor(
        private val permissions: PermissionGate,
        private val location: LocationProvider,
    ) {
        suspend operator fun invoke(): Outcome<GeoPoint> {
            if (permissions.state(AppPermission.LOCATION) != PermissionState.GRANTED) {
                return Outcome.Fail(AppError.PermissionDenied(AppPermission.LOCATION))
            }
            return location.current()
        }
    }

/** 지도를 불러올 수 있는지. 인터넷이 없으면 위치 정하기 화면을 열지 않는다. */
class CheckOnline
    @Inject
    constructor(
        private val connectivity: Connectivity,
    ) {
        operator fun invoke(): Boolean = connectivity.isOnline()
    }
