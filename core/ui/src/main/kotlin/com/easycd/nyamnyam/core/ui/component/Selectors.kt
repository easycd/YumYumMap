package com.easycd.nyamnyam.core.ui.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.easycd.nyamnyam.core.ui.glass.GlassSurface
import com.easycd.nyamnyam.core.ui.icon.NyamIcons
import com.easycd.nyamnyam.core.ui.theme.Dimens
import com.easycd.nyamnyam.core.ui.theme.NyamTheme

/** 지역 칩처럼 하나를 고르는 칩. 고른 칩은 글자색과 바탕색이 뒤집힌다. */
@Composable
fun NyamChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = NyamTheme.colors
    val motion = NyamTheme.motion
    val bg by animateColorAsState(
        if (selected) c.ink else c.ink.copy(alpha = 0f),
        tween(motion.ms(300)),
        label = "chipBg",
    )
    val fg by animateColorAsState(if (selected) c.bg else c.ink, tween(motion.ms(300)), label = "chipFg")
    val interaction = remember { MutableInteractionSource() }
    GlassSurface(
        modifier = modifier.height(Dimens.chipHeight).pressScale(interaction, .93f),
        shape = Dimens.pill,
        elevation = 4.dp,
        role = null,
    ) {
        Box(
            Modifier
                .fillMaxHeight()
                .background(bg)
                .selectable(selected, interaction, null, role = Role.RadioButton, onClick = onClick)
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            // 고른 칩은 색과 체크 표시를 함께 쓴다(색만으로 구분하지 않는다).
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (selected) SelectedMark(fg)
                Text(text, style = NyamTheme.type.label, color = fg, maxLines = 1)
            }
        }
    }
}

/**
 * 여러 개 중 하나를 고르는 유리 막대. 고른 칸으로 유리 알약이 미끄러져 간다.
 * 예: 음식 종류, 주차, 화면 모드, 찾는 방법
 * 칸이 많으면 [perRow]개씩 여러 줄로 나눈다(좁은 화면과 큰 글씨에서 글자가 잘리지 않게).
 */
@Composable
fun <T> SegmentedControl(
    options: List<T>,
    selected: T?,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    perRow: Int = options.size,
) {
    val rows = options.chunked(perRow.coerceAtLeast(1))
    if (rows.size == 1) {
        SegmentRow(options, selected, label, onSelect, modifier)
    } else {
        Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Dimens.gap)) {
            rows.forEach { row -> SegmentRow(row, selected, label, onSelect) }
        }
    }
}

/** 유리 막대 한 줄. 고른 항목이 다른 줄에 있으면 알약을 그리지 않는다. */
@Composable
private fun <T> SegmentRow(
    options: List<T>,
    selected: T?,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = NyamTheme.colors
    val motion = NyamTheme.motion
    val index = options.indexOf(selected)
    GlassSurface(
        modifier = modifier.fillMaxWidth().height(Dimens.touch),
        shape = Dimens.pill,
        elevation = 4.dp,
        role = null,
    ) {
        BoxWithConstraints(Modifier.fillMaxSize().padding(4.dp)) {
            val cell = maxWidth / options.size
            val x by animateDpAsState(
                cell * index.coerceAtLeast(0),
                tween(motion.ms(motion.tabSlide), easing = motion.spring),
                label = "seg",
            )
            if (index >= 0) {
                Box(
                    Modifier
                        .offset { IntOffset(x.roundToPx(), 0) }
                        .width(cell)
                        .fillMaxHeight()
                        .shadow(4.dp, Dimens.pill, ambientColor = c.glassShadow, spotColor = c.glassShadow)
                        .clip(Dimens.pill)
                        .background(c.glassStrong),
                )
            }
            Row(Modifier.fillMaxSize().selectableGroup()) {
                options.forEachIndexed { i, option ->
                    SegmentCell(label(option), on = i == index, onClick = { onSelect(option) })
                }
            }
        }
    }
}

@Composable
private fun RowScope.SegmentCell(
    text: String,
    on: Boolean,
    onClick: () -> Unit,
) {
    val c = NyamTheme.colors
    Box(
        Modifier
            .weight(1f)
            .fillMaxHeight()
            .clip(Dimens.pill)
            .selectable(on, role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            if (on) SelectedMark(c.ink)
            // 좁은 화면에 큰 글씨면 체크 옆 글자가 '…'로 잘리므로, 칸에 맞춰 조금씩 줄인다.
            val style = NyamTheme.type.label.copy(fontWeight = if (on) FontWeight.Bold else FontWeight.SemiBold)
            Text(
                text,
                style = style,
                color = if (on) c.ink else c.ink2,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                autoSize = TextAutoSize.StepBased(minFontSize = MIN_SEGMENT_SIZE, maxFontSize = style.fontSize),
            )
        }
    }
}

/** 고른 항목 앞의 작은 체크. 화면 읽기 프로그램은 '선택됨' 상태로 이미 읽으므로 설명은 달지 않는다. */
@Composable
private fun SelectedMark(tint: Color) {
    Icon(NyamIcons.Check, contentDescription = null, tint = tint, modifier = Modifier.padding(end = 3.dp).size(14.dp))
}

private val MIN_SEGMENT_SIZE = 10.sp
