package com.easycd.nyamnyam.core.data.di

import com.easycd.nyamnyam.core.data.share.CardImageFormatter
import com.easycd.nyamnyam.core.data.share.ClipboardChannel
import com.easycd.nyamnyam.core.data.share.KakaoTalkChannel
import com.easycd.nyamnyam.core.data.share.TextListFormatter
import com.easycd.nyamnyam.domain.port.ShareChannel
import com.easycd.nyamnyam.domain.port.ShareFormatter
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

/**
 * 보내는 곳(채널)과 보내는 모양(포맷터)을 묶음으로 등록한다(기술서 8장).
 * 새 채널이나 모양은 구현 클래스 하나와 여기 한 줄이면 보내기 화면에 나타난다.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class ShareModule {
    @Binds
    @IntoSet
    abstract fun kakao(channel: KakaoTalkChannel): ShareChannel

    @Binds
    @IntoSet
    abstract fun clipboard(channel: ClipboardChannel): ShareChannel

    @Binds
    @IntoSet
    abstract fun text(formatter: TextListFormatter): ShareFormatter

    @Binds
    @IntoSet
    abstract fun card(formatter: CardImageFormatter): ShareFormatter
}
