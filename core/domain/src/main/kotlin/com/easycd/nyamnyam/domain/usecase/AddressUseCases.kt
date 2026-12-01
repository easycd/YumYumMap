package com.easycd.nyamnyam.domain.usecase

import com.easycd.nyamnyam.domain.common.AppError
import com.easycd.nyamnyam.domain.common.Outcome
import com.easycd.nyamnyam.domain.common.then
import com.easycd.nyamnyam.domain.model.AppPermission
import com.easycd.nyamnyam.domain.model.GeoPoint
import com.easycd.nyamnyam.domain.model.PermissionState
import com.easycd.nyamnyam.domain.model.Region
import com.easycd.nyamnyam.domain.model.ResolvedAddress
import com.easycd.nyamnyam.domain.port.AddressResolver
import com.easycd.nyamnyam.domain.port.Connectivity
import com.easycd.nyamnyam.domain.port.LocationProvider
import com.easycd.nyamnyam.domain.port.PermissionGate
import com.easycd.nyamnyam.domain.port.PlaceRepository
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

/**
 * 좌표 없이 저장된 맛집(인터넷 없이 저장했거나, 좌표 없는 백업을 불러온 곳)의 좌표를 주소로 찾아 채운다.
 * 좌표가 없으면 지도에 핀이 안 나오기 때문이다. 인터넷이 없거나 주소를 못 찾으면 그대로 두고 다음에 다시 한다.
 * 지역은 사용자가 적은 주소에서 정한 것을 그대로 두고, 비어 있는 칸만 채운다.
 */
class LocateMissingPlaces
    @Inject
    constructor(
        private val places: PlaceRepository,
        private val addresses: AddressResolver,
        private val connectivity: Connectivity,
    ) {
        /** 좌표를 채운 맛집 수 */
        suspend operator fun invoke(): Int {
            if (!connectivity.isOnline()) return 0
            var filled = 0
            places
                .getAll()
                .filter { it.location == null && it.address.isNotBlank() }
                .forEach { place ->
                    val found = addresses.fromAddress(place.address) as? Outcome.Ok ?: return@forEach
                    places.save(
                        place.copy(
                            location = found.value.location,
                            region = place.region.filledFrom(found.value.region),
                        ),
                    )
                    filled++
                }
            return filled
        }

        private fun Region.filledFrom(other: Region) =
            Region(
                sido = sido.ifBlank { other.sido },
                sigungu = sigungu.ifBlank { other.sigungu },
                dong = dong.ifBlank { other.dong },
            )
    }
