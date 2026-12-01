package com.easycd.nyamnyam.feature.share

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.easycd.nyamnyam.core.ui.notice.Notice
import com.easycd.nyamnyam.core.ui.notice.NoticeAction
import com.easycd.nyamnyam.core.ui.notice.toNotice
import com.easycd.nyamnyam.domain.common.Outcome
import com.easycd.nyamnyam.domain.model.RegionFilter
import com.easycd.nyamnyam.domain.model.RegionNode
import com.easycd.nyamnyam.domain.model.ShareContent
import com.easycd.nyamnyam.domain.model.ShareList
import com.easycd.nyamnyam.domain.port.ShareIds
import com.easycd.nyamnyam.domain.state.PlaceFilterHolder
import com.easycd.nyamnyam.domain.usecase.BuildShareList
import com.easycd.nyamnyam.domain.usecase.FormatShare
import com.easycd.nyamnyam.domain.usecase.ObserveRegionTree
import com.easycd.nyamnyam.domain.usecase.ObserveSettings
import com.easycd.nyamnyam.domain.usecase.RememberShareFormat
import com.easycd.nyamnyam.domain.usecase.SendShare
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * S05 보내기. 지역 하나를 골라 그 지역 맛집을 카카오톡이나 글로 보낸다.
 * 모양(포맷터)과 보내는 곳(채널)이 따로라서 둘을 자유롭게 짝지을 수 있다.
 */
@HiltViewModel
class ShareViewModel
    @Inject
    constructor(
        observeRegionTree: ObserveRegionTree,
        private val buildShareList: BuildShareList,
        private val formatShare: FormatShare,
        private val sendShare: SendShare,
        private val observeSettings: ObserveSettings,
        private val rememberShareFormat: RememberShareFormat,
        private val filter: PlaceFilterHolder,
    ) : ViewModel() {
        private val mutable = MutableStateFlow(ShareUiState())
        val state: StateFlow<ShareUiState> = mutable.asStateFlow()

        private val effectChannel = Channel<ShareEffect>(Channel.BUFFERED)
        val effects: Flow<ShareEffect> = effectChannel.receiveAsFlow()
        private var previewJob: Job? = null

        init {
            viewModelScope.launch { observeRegionTree().collect { tree -> mutable.update { it.copy(tree = tree) } } }
            viewModelScope.launch {
                val format = observeSettings().first().lastShareFormat
                mutable.update { it.copy(format = format) }
                // 목록에서 지역을 보고 있었다면 그 지역이 미리 골라져 있다.
                filter.flow.value.region
                    .takeIf { it != RegionFilter.All }
                    ?.let(::choose)
            }
        }

        fun onEvent(event: ShareEvent) {
            when (event) {
                ShareEvent.RegionRowClicked ->
                    mutable.update {
                        it.copy(
                            picking = !it.picking,
                            path = pathOf(it.region),
                        )
                    }
                is ShareEvent.NodeClicked -> drill(event.node)
                is ShareEvent.WholeClicked -> choose(event.filter)
                is ShareEvent.CrumbClicked -> mutable.update { it.copy(path = it.path.take(event.level)) }
                is ShareEvent.FormatPicked -> pickFormat(event.formatId)
                ShareEvent.SendKakao -> send(ShareIds.CHANNEL_KAKAOTALK, mutable.value.format, allowFirst50 = false)
                ShareEvent.CopyText -> send(ShareIds.CHANNEL_CLIPBOARD, ShareIds.FORMAT_TEXT, allowFirst50 = false)
                is ShareEvent.NoticeAnswered -> answer(event.action)
            }
        }

        /** 시·도, 시·군·구는 한 단계 들어가고, 동은 바로 고른다. */
        private fun drill(node: RegionNode) {
            if (node.children.isEmpty()) choose(node.filter) else mutable.update { it.copy(path = it.path + node.name) }
        }

        private fun choose(region: RegionFilter) {
            mutable.update { it.copy(region = region, picking = false) }
            viewModelScope.launch {
                val list = buildShareList(region)
                mutable.update { it.copy(list = list) }
                refreshPreview()
            }
        }

        private fun pickFormat(formatId: String) {
            mutable.update { it.copy(format = formatId) }
            viewModelScope.launch { rememberShareFormat(formatId) }
            refreshPreview()
        }

        private fun refreshPreview() {
            previewJob?.cancel()
            val s = mutable.value
            if (s.places.isEmpty()) return mutable.update { it.copy(preview = null) }
            previewJob =
                viewModelScope.launch {
                    // 보낼 목록 전체로 만들어야 머리글의 수가 실제로 보내는 수와 같다. 글 목록은 앞 몇 곳만 보여 준다.
                    val content = (formatShare(s.format, s.places) as? Outcome.Ok)?.value
                    mutable.update { it.copy(preview = content?.let(::shortened)) }
                }
        }

        /** 글 목록은 머리글과 앞 [PREVIEW_COUNT]곳까지만. 항목은 빈 줄로 나뉜다. */
        private fun shortened(content: ShareContent): ShareContent =
            when (content) {
                is ShareContent.Text ->
                    content.copy(
                        text =
                            content.text
                                .split(ENTRY_SEPARATOR)
                                .take(1 + PREVIEW_COUNT)
                                .joinToString(ENTRY_SEPARATOR),
                    )
                else -> content
            }

        private fun send(
            channelId: String,
            formatId: String,
            allowFirst50: Boolean,
        ) {
            val s = mutable.value
            val list = s.list
            if (list is ShareList.OverLimit && !allowFirst50) {
                return mutable.update {
                    it.copy(
                        notice = Notice.OverLimit(list.total),
                        pending = Pending(channelId, formatId),
                    )
                }
            }
            if (s.places.isEmpty() || s.sending) return
            mutable.update { it.copy(sending = true) }
            viewModelScope.launch {
                val result = sendShare(channelId, formatId, s.places)
                mutable.update { it.copy(sending = false) }
                when (result) {
                    is Outcome.Ok ->
                        effectChannel.send(
                            if (channelId ==
                                ShareIds.CHANNEL_CLIPBOARD
                            ) {
                                ShareEffect.Copied
                            } else {
                                ShareEffect.Sent
                            },
                        )
                    is Outcome.Fail -> mutable.update { it.copy(notice = result.error.toNotice()) }
                }
            }
        }

        private fun answer(action: NoticeAction) {
            val s = mutable.value
            mutable.update { it.copy(notice = null, pending = null) }
            when (s.notice) {
                is Notice.OverLimit ->
                    if (action == NoticeAction.Confirm) {
                        s.pending?.let { send(it.channelId, it.formatId, allowFirst50 = true) }
                    } else {
                        mutable.update { it.copy(picking = true, path = pathOf(it.region)) }
                    }
                Notice.KakaoTalkMissing ->
                    if (action ==
                        NoticeAction.Confirm
                    ) {
                        send(ShareIds.CHANNEL_CLIPBOARD, ShareIds.FORMAT_TEXT, allowFirst50 = true)
                    }
                else -> Unit
            }
        }

        /** 고른 지역의 윗단계까지 펼쳐 둔다. 예: 서울 마포구 연남동 → [서울, 마포구] */
        private fun pathOf(region: RegionFilter?): List<String> =
            when (region) {
                is RegionFilter.Dong -> listOf(region.sido, region.sigungu)
                is RegionFilter.Sigungu -> listOf(region.sido)
                else -> emptyList()
            }

        private companion object {
            const val PREVIEW_COUNT = 2
            const val ENTRY_SEPARATOR = "\n\n"
        }
    }

/** 50곳을 넘어 물어본 동안 기다리는 보내기. */
data class Pending(
    val channelId: String,
    val formatId: String,
)
