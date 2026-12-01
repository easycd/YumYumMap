package com.easycd.nyamnyam.domain.usecase

import com.easycd.nyamnyam.domain.model.Place
import com.easycd.nyamnyam.domain.port.ExternalLinks
import javax.inject.Inject

/** '가게 이름 + 구 이름'으로 네이버 검색을 연다. 네이버 앱이 없으면 브라우저. */
class OpenNaverSearch
    @Inject
    constructor(
        private val links: ExternalLinks,
    ) {
        operator fun invoke(place: Place) = links.openNaverSearch(place)
    }

/** 스토어의 앱 화면을 연다. */
class OpenStorePage
    @Inject
    constructor(
        private val links: ExternalLinks,
    ) {
        operator fun invoke() = links.openStorePage()
    }

/** 권한을 다시 거절했을 때 '설정 열기'로 기기의 앱 권한 화면을 연다. */
class OpenAppSettings
    @Inject
    constructor(
        private val links: ExternalLinks,
    ) {
        operator fun invoke() = links.openAppSettings()
    }
