package com.easycd.nyamnyam.domain.port

import com.easycd.nyamnyam.domain.common.Outcome
import com.easycd.nyamnyam.domain.model.GeoPoint

interface LocationProvider {
    /** 현재 위치를 한 번 가져온다. */
    suspend fun current(): Outcome<GeoPoint>
}
