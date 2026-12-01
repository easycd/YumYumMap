package com.easycd.nyamnyam.home

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.easycd.nyamnyam.R
import com.easycd.nyamnyam.core.ui.component.pressScale
import com.easycd.nyamnyam.core.ui.glass.GlassSurface
import com.easycd.nyamnyam.core.ui.icon.NyamIcons
import com.easycd.nyamnyam.core.ui.theme.Dimens
import com.easycd.nyamnyam.core.ui.theme.NyamTheme
import com.easycd.nyamnyam.core.ui.R as UiR

private val tabWidth = 86.dp

/** 하단의 유리 탭 바(목록, 지도)와 오른쪽 추가 버튼. 유리 알약이 고른 탭으로 미끄러져 간다. */
@Composable
fun HomeBottomBar(
    tab: HomeTab,
    onTab: (HomeTab) -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
    showTabs: Boolean = true,
) {
    Row(
        modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, bottom = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showTabs) TabPill(tab, onTab)
        Box(Modifier.weight(1f))
        AddButton(onAdd)
    }
}

@Composable
private fun TabPill(
    tab: HomeTab,
    onTab: (HomeTab) -> Unit,
) {
    val c = NyamTheme.colors
    val motion = NyamTheme.motion
    val x by animateDpAsState(
        if (tab == HomeTab.List) 0.dp else tabWidth,
        tween(motion.ms(motion.tabSlide), easing = motion.spring),
        label = "thumb",
    )
    GlassSurface(
        shape = Dimens.pill,
        modifier = Modifier.width(tabWidth * 2 + 10.dp).size(width = tabWidth * 2 + 10.dp, height = 62.dp),
        role = null,
    ) {
        Box(Modifier.padding(5.dp).fillMaxHeight()) {
            Box(
                Modifier
                    .offset { IntOffset(x.roundToPx(), 0) }
                    .width(tabWidth)
                    .fillMaxHeight()
                    .shadow(5.dp, Dimens.pill, ambientColor = c.glassShadow, spotColor = c.glassShadow)
                    .clip(Dimens.pill)
                    .background(c.glassStrong),
            )
            Row(Modifier.selectableGroup()) {
                TabItem(NyamIcons.List, stringResource(R.string.tab_list), tab == HomeTab.List) { onTab(HomeTab.List) }
                TabItem(NyamIcons.Map, stringResource(R.string.tab_map), tab == HomeTab.Map) { onTab(HomeTab.Map) }
            }
        }
    }
}

@Composable
private fun TabItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val c = NyamTheme.colors
    val tint = if (selected) c.accent else c.ink2
    val interaction = remember { MutableInteractionSource() }
    Column(
        Modifier
            .width(tabWidth)
            .fillMaxHeight()
            .clip(Dimens.pill)
            .selectable(selected, interaction, null, role = Role.Tab, onClick = onClick)
            .pressScale(interaction, .9f),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Text(label, style = NyamTheme.type.tiny, color = tint)
    }
}

/** 강조색 둥근 추가 버튼. 누르면 살짝 줄며 돈다. */
@Composable
private fun AddButton(onAdd: () -> Unit) {
    val c = NyamTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val label = stringResource(UiR.string.cd_add_place)
    Box(
        Modifier
            .size(62.dp)
            .pressScale(interaction, .9f)
            .shadow(14.dp, CircleShape, ambientColor = c.accent, spotColor = c.accent)
            .clip(CircleShape)
            .background(c.accent)
            .clickable(interaction, null, role = Role.Button, onClickLabel = label, onClick = onAdd),
        contentAlignment = Alignment.Center,
    ) {
        Icon(NyamIcons.Plus, contentDescription = label, tint = c.accentInk, modifier = Modifier.size(28.dp))
    }
}
