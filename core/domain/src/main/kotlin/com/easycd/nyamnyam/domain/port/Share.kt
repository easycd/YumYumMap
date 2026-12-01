package com.easycd.nyamnyam.domain.port

import com.easycd.nyamnyam.domain.common.AppError
import com.easycd.nyamnyam.domain.common.Outcome
import com.easycd.nyamnyam.domain.model.Place
import com.easycd.nyamnyam.domain.model.ShareContent

/** 목록을 보내는 곳 하나. 채널을 늘리려면 구현을 추가해 등록한다. */
interface ShareChannel {
    val id: String

    /** 지금 쓸 수 있는가. 예: 카카오톡이 깔려 있는가. */
    fun isAvailable(): Boolean

    /** 쓸 수 없을 때 알릴 오류. */
    val unavailableError: AppError

    suspend fun send(content: ShareContent): Outcome<Unit>
}

/** 목록을 보내는 모양 하나. 모양을 늘리려면 구현을 추가해 등록한다. */
interface ShareFormatter {
    val id: String

    suspend fun format(places: List<Place>): Outcome<ShareContent>
}

object ShareIds {
    const val CHANNEL_KAKAOTALK = "kakaotalk"
    const val CHANNEL_CLIPBOARD = "clipboard"
    const val FORMAT_TEXT = "text"
    const val FORMAT_CARD_IMAGE = "card_image"
}
