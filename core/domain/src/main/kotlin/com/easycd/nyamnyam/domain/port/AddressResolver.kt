package com.easycd.nyamnyam.domain.port

import com.easycd.nyamnyam.domain.common.Outcome
import com.easycd.nyamnyam.domain.model.GeoPoint
import com.easycd.nyamnyam.domain.model.ResolvedAddress

/** 좌표와 주소를 서로 바꾼다. 어느 회사의 서비스를 쓰는지는 구현이 정한다. */
interface AddressResolver {
    suspend fun fromLocation(point: GeoPoint): Outcome<ResolvedAddress>

    suspend fun fromAddress(address: String): Outcome<ResolvedAddress>
}
