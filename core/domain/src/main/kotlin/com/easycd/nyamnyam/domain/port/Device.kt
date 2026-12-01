package com.easycd.nyamnyam.domain.port

import com.easycd.nyamnyam.domain.model.AppPermission
import com.easycd.nyamnyam.domain.model.PermissionState
import com.easycd.nyamnyam.domain.model.Place
import java.time.Instant

/** 권한 상태 확인. 권한을 묻는 창은 화면이 띄운다. */
interface PermissionGate {
    fun state(permission: AppPermission): PermissionState
}

/** 앱 밖으로 나가는 이동. */
interface ExternalLinks {
    /** '가게 이름 + 구 이름'으로 네이버 검색을 연다. 네이버 앱이 없으면 브라우저. */
    fun openNaverSearch(place: Place)

    /** 기기의 앱 권한 설정 화면을 연다. */
    fun openAppSettings()

    /** 스토어의 냠냠지도 화면을 연다. 더 새 버전의 백업을 불러오려 할 때 업데이트로 보낸다. */
    fun openStorePage()
}

interface TimeProvider {
    fun now(): Instant
}

/** 인터넷에 연결되어 있는지. 지도는 인터넷이 있어야 불러올 수 있다. */
interface Connectivity {
    fun isOnline(): Boolean
}
