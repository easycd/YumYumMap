package com.easycd.nyamnyam.feature.share.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.easycd.nyamnyam.core.ui.glass.GlassSurface
import com.easycd.nyamnyam.core.ui.icon.NyamIcons
import com.easycd.nyamnyam.core.ui.theme.Dimens
import com.easycd.nyamnyam.core.ui.theme.NyamTheme
import com.easycd.nyamnyam.feature.share.R
import com.easycd.nyamnyam.feature.share.ShareEvent
import com.easycd.nyamnyam.feature.share.ShareUiState

private val rowShape = RoundedCornerShape(18.dp)

/** 보낼 지역. 누르면 시·도, 시·군·구, 동 목록이 세로로 펼쳐진다. 맛집을 등록한 지역만 나온다. */
@Composable
fun RegionPicker(
    state: ShareUiState,
    onEvent: (ShareEvent) -> Unit,
) {
    if (!state.picking) {
        GlassSurface(Modifier.fillMaxWidth(), shape = rowShape, elevation = 4.dp, onClick = {
            onEvent(ShareEvent.RegionRowClicked)
        }) {
            RegionRow(
                icon = NyamIcons.Pin,
                text = state.region?.label ?: stringResource(R.string.share_region_hint),
                count = if (state.region != null) stringResource(R.string.share_region_count, state.total) else null,
                more = true,
            )
        }
        return
    }
    GlassSurface(Modifier.fillMaxWidth(), shape = rowShape, elevation = 4.dp, role = null) {
        Column(Modifier.padding(4.dp)) {
            Crumbs(state.path, onEvent)
            state.wholeNode?.let { whole ->
                Clickable({ onEvent(ShareEvent.WholeClicked(whole.filter)) }) {
                    RegionRow(
                        NyamIcons.List,
                        stringResource(R.string.share_region_whole, state.path.joinToString(" ")),
                        countText(whole.count),
                        false,
                    )
                }
            }
            state.levelNodes.forEach { node ->
                Clickable({ onEvent(ShareEvent.NodeClicked(node)) }) {
                    RegionRow(NyamIcons.Pin, node.name, countText(node.count), more = node.children.isNotEmpty())
                }
            }
        }
    }
}

@Composable
private fun countText(count: Int) = stringResource(R.string.share_region_count, count)

@Composable
private fun Crumbs(
    path: List<String>,
    onEvent: (ShareEvent) -> Unit,
) {
    val c = NyamTheme.colors
    Row(Modifier.padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        CrumbItem(stringResource(R.string.share_crumb_root), path.isEmpty()) { onEvent(ShareEvent.CrumbClicked(0)) }
        path.forEachIndexed { i, name ->
            Icon(NyamIcons.Next, null, tint = c.ink3, modifier = Modifier.size(12.dp))
            CrumbItem(name, i == path.lastIndex) { onEvent(ShareEvent.CrumbClicked(i + 1)) }
        }
    }
}

@Composable
private fun CrumbItem(
    text: String,
    current: Boolean,
    onClick: () -> Unit,
) {
    Text(
        text,
        style = NyamTheme.type.fieldLabel,
        color = if (current) NyamTheme.colors.accent else NyamTheme.colors.ink2,
        modifier =
            Modifier
                .heightIn(min = Dimens.touch)
                .clip(RoundedCornerShape(8.dp))
                .clickable(role = Role.Button, onClick = onClick)
                .padding(8.dp),
    )
}

@Composable
private fun Clickable(
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(role = Role.Button, onClick = onClick)) {
        content()
    }
}

@Composable
private fun RegionRow(
    icon: ImageVector,
    text: String,
    count: String?,
    more: Boolean,
) {
    val c = NyamTheme.colors
    Row(
        Modifier.fillMaxWidth().heightIn(min = 50.dp).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(icon, null, tint = c.ink2, modifier = Modifier.size(16.dp))
        Text(
            text,
            style = NyamTheme.type.label,
            color = c.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (count != null) Text(count, style = NyamTheme.type.caption, color = c.ink2)
        if (more) Icon(NyamIcons.Next, null, tint = c.ink2, modifier = Modifier.size(14.dp))
    }
}
