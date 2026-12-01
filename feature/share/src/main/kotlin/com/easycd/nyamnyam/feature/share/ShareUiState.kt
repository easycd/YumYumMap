package com.easycd.nyamnyam.feature.share

import androidx.compose.runtime.Immutable
import com.easycd.nyamnyam.core.ui.notice.Notice
import com.easycd.nyamnyam.core.ui.notice.NoticeAction
import com.easycd.nyamnyam.domain.model.Place
import com.easycd.nyamnyam.domain.model.RegionFilter
import com.easycd.nyamnyam.domain.model.RegionNode
import com.easycd.nyamnyam.domain.model.ShareContent
import com.easycd.nyamnyam.domain.model.ShareList
import com.easycd.nyamnyam.domain.port.ShareIds

@Immutable
data class ShareUiState(
    /** 맛집이 있는 지역만으로 만든 시·도 → 시·군·구 → 동 */
    val tree: List<RegionNode> = emptyList(),
    val region: RegionFilter? = null,
    val list: ShareList = ShareList.Empty,
    /** 지역 목록을 펼쳤는가 */
    val picking: Boolean = false,
    /** 펼친 목록에서 지금 보는 단계. 예: [서울, 마포구] */
    val path: List<String> = emptyList(),
    val format: String = ShareIds.FORMAT_TEXT,
    val preview: ShareContent? = null,
    val sending: Boolean = false,
    val notice: Notice? = null,
    val pending: Pending? = null,
) {
    /** 보낼 맛집. 50곳을 넘으면 최신순 앞의 50곳. */
    val places: List<Place>
        get() =
            when (val l = list) {
                ShareList.Empty -> emptyList()
                is ShareList.Ready -> l.places
                is ShareList.OverLimit -> l.firstBatch
            }

    /** 고른 지역의 전체 맛집 수 */
    val total: Int
        get() =
            when (val l = list) {
                ShareList.Empty -> 0
                is ShareList.Ready -> l.places.size
                is ShareList.OverLimit -> l.total
            }

    val canSend: Boolean get() = places.isNotEmpty() && !sending

    /** 펼친 목록의 지금 단계 노드들. */
    val levelNodes: List<RegionNode>
        get() = path.fold(tree) { nodes, name -> nodes.firstOrNull { it.name == name }?.children.orEmpty() }

    /** 지금 단계 전체를 고르는 줄. 맨 위 단계에는 없다. */
    val wholeNode: RegionNode?
        get() =
            path
                .fold<String, Pair<List<RegionNode>, RegionNode?>>(tree to null) { (nodes, _), name ->
                    val node = nodes.firstOrNull { it.name == name }
                    node?.children.orEmpty() to node
                }.second
}

sealed interface ShareEvent {
    data object RegionRowClicked : ShareEvent

    data class NodeClicked(
        val node: RegionNode,
    ) : ShareEvent

    data class WholeClicked(
        val filter: RegionFilter,
    ) : ShareEvent

    data class CrumbClicked(
        val level: Int,
    ) : ShareEvent

    data class FormatPicked(
        val formatId: String,
    ) : ShareEvent

    data object SendKakao : ShareEvent

    data object CopyText : ShareEvent

    data class NoticeAnswered(
        val action: NoticeAction,
    ) : ShareEvent
}

sealed interface ShareEffect {
    data object Sent : ShareEffect

    data object Copied : ShareEffect
}
