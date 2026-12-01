package com.easycd.nyamnyam.domain.usecase

import com.easycd.nyamnyam.domain.common.AppError
import com.easycd.nyamnyam.domain.common.Outcome
import com.easycd.nyamnyam.domain.common.then
import com.easycd.nyamnyam.domain.model.Place
import com.easycd.nyamnyam.domain.model.PlaceSort
import com.easycd.nyamnyam.domain.model.RegionFilter
import com.easycd.nyamnyam.domain.model.ShareContent
import com.easycd.nyamnyam.domain.model.ShareList
import com.easycd.nyamnyam.domain.port.PlaceRepository
import com.easycd.nyamnyam.domain.port.ShareChannel
import com.easycd.nyamnyam.domain.port.ShareFormatter
import javax.inject.Inject

/** 고른 지역의 맛집을 최신순으로 모은다. 한 번에 [ShareList.LIMIT]곳까지. */
class BuildShareList
    @Inject
    constructor(
        private val places: PlaceRepository,
    ) {
        suspend operator fun invoke(region: RegionFilter): ShareList {
            val inRegion =
                places.getAll().filter { region.matches(it.region) }.sortedWith(PlaceSort.NEWEST.comparator)
            return when {
                inRegion.isEmpty() -> ShareList.Empty
                inRegion.size > ShareList.LIMIT -> ShareList.OverLimit(inRegion.size, inRegion.take(ShareList.LIMIT))
                else -> ShareList.Ready(inRegion)
            }
        }
    }

/** 고른 모양으로 보낼 내용을 만든다. 미리보기와 보내기가 같은 결과를 쓴다. */
class FormatShare
    @Inject
    constructor(
        private val formatters: Set<@JvmSuppressWildcards ShareFormatter>,
    ) {
        suspend operator fun invoke(
            formatId: String,
            places: List<Place>,
        ): Outcome<ShareContent> {
            val formatter = formatters.firstOrNull { it.id == formatId } ?: return Outcome.Fail(AppError.Unknown())
            return formatter.format(places.take(ShareList.LIMIT))
        }
    }

/** 고른 채널로 보낸다. 채널을 쓸 수 없으면 그 채널이 정한 오류를 돌려준다. */
class SendShare
    @Inject
    constructor(
        private val channels: Set<@JvmSuppressWildcards ShareChannel>,
        private val format: FormatShare,
    ) {
        suspend operator fun invoke(
            channelId: String,
            formatId: String,
            places: List<Place>,
        ): Outcome<Unit> {
            val channel = channels.firstOrNull { it.id == channelId } ?: return Outcome.Fail(AppError.Unknown())
            if (!channel.isAvailable()) return Outcome.Fail(channel.unavailableError)
            return format(formatId, places).then { channel.send(it) }
        }
    }
