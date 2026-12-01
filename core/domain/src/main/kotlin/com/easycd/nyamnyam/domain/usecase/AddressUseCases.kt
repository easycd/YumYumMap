package com.easycd.nyamnyam.domain.usecase

import com.easycd.nyamnyam.domain.common.AppError
import com.easycd.nyamnyam.domain.common.Outcome
import com.easycd.nyamnyam.domain.common.then
import com.easycd.nyamnyam.domain.model.AppPermission
import com.easycd.nyamnyam.domain.model.GeoPoint
import com.easycd.nyamnyam.domain.model.PermissionState
import com.easycd.nyamnyam.domain.model.ResolvedAddress
import com.easycd.nyamnyam.domain.port.AddressResolver
import com.easycd.nyamnyam.domain.port.LocationProvider
import com.easycd.nyamnyam.domain.port.PermissionGate
import javax.inject.Inject

/** 주소 자동 입력 파이프라인: 권한 확인 → 현재 위치 → 주소 변환. */
class ResolveCurrentAddress
    @Inject
    constructor(
        private val permissions: PermissionGate,
        private val location: LocationProvider,
        private val addresses: AddressResolver,
    ) {
        suspend operator fun invoke(): Outcome<ResolvedAddress> {
            if (permissions.state(AppPermission.LOCATION) != PermissionState.GRANTED) {
                return Outcome.Fail(AppError.PermissionDenied(AppPermission.LOCATION))
            }
            return location.current().then { addresses.fromLocation(it) }
        }
    }

/** 위치 정하기 화면에서 핀이 가리키는 자리의 주소. */
class ResolveAddressAt
    @Inject
    constructor(
        private val addresses: AddressResolver,
    ) {
        suspend operator fun invoke(point: GeoPoint): Outcome<ResolvedAddress> = addresses.fromLocation(point)
    }

/** 직접 고친 주소의 좌표와 지역. */
class LocateAddress
    @Inject
    constructor(
        private val addresses: AddressResolver,
    ) {
        suspend operator fun invoke(address: String): Outcome<ResolvedAddress> = addresses.fromAddress(address)
    }
