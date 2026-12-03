package com.easycd.nyamnyam.core.data.share

import com.easycd.nyamnyam.domain.common.Outcome
import com.easycd.nyamnyam.domain.model.Place
import com.easycd.nyamnyam.domain.model.ShareContent
import com.easycd.nyamnyam.domain.port.ShareFormatter
import com.easycd.nyamnyam.domain.port.ShareIds
import javax.inject.Inject

/**
 * 텍스트 목록: 가게 이름, 종류, 주소, 운영시간(적은 곳만), 별점 3개, 주차. 받는 사람이 주소를 복사할 수 있다.
 *
 * 냠냠지도 맛집 2곳
 *
 * 1. 골목 손칼국수 (한식)
 * 서울 마포구 동교로38길 12
 * 운영시간 매일 11:00~21:00, 월 휴무
 * 맛 5 · 청결 4 · 분위기 4 · 주차 불가
 */
class TextListFormatter
    @Inject
    constructor(
        private val texts: ShareTexts,
    ) : ShareFormatter {
        override val id: String = ShareIds.FORMAT_TEXT

        override suspend fun format(places: List<Place>): Outcome<ShareContent> =
            Outcome.Ok(ShareContent.Text(text(places)))

        fun text(places: List<Place>): String =
            buildString {
                append(texts.header(places.size))
                places.forEachIndexed { i, place ->
                    append("\n\n")
                    append(texts.title(i + 1, place))
                    append('\n')
                    append(place.address)
                    append('\n')
                    texts.hoursLine(place)?.let { append(it).append('\n') }
                    append(texts.ratingLine(place))
                }
            }
    }
