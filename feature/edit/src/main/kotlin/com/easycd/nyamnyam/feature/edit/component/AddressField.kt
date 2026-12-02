package com.easycd.nyamnyam.feature.edit.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.easycd.nyamnyam.core.ui.component.PlainIconButton
import com.easycd.nyamnyam.core.ui.glass.GlassSurface
import com.easycd.nyamnyam.core.ui.icon.NyamIcons
import com.easycd.nyamnyam.core.ui.theme.Dimens
import com.easycd.nyamnyam.core.ui.theme.NyamTheme
import com.easycd.nyamnyam.domain.model.Region
import com.easycd.nyamnyam.feature.edit.R

/**
 * 주소 칸: 직접 고칠 수 있고, 오른쪽 지도 버튼은 위치 정하기(S09), 그 옆은 현재 위치로 다시 찾기.
 * 찾는 동안 칸에 빛이 지나간다.
 */
@Composable
fun AddressField(
    address: String,
    finding: Boolean,
    isError: Boolean,
    onChange: (String) -> Unit,
    onPickOnMap: () -> Unit,
    onLocate: () -> Unit,
) {
    val c = NyamTheme.colors
    val label = stringResource(R.string.edit_address)
    GlassSurface(
        modifier =
            Modifier
                .fillMaxWidth()
                .then(if (isError) Modifier.border(1.5.dp, c.bad, Dimens.fieldShape) else Modifier)
                .then(if (finding) Modifier.sweep(c.glassHighlight) else Modifier),
        shape = Dimens.fieldShape,
        elevation = 4.dp,
        role = null,
    ) {
        Row(
            Modifier.padding(start = 14.dp, end = 2.dp).heightIn(min = 52.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AddressInput(address, finding, label, onChange, Modifier.weight(1f))
            PlainIconButton(
                NyamIcons.Map,
                stringResource(R.string.edit_pick_on_map_cd),
                onPickOnMap,
                tint = c.accent,
                iconSize = 21.dp,
            )
            Spacer(Modifier.width(Dimens.gap))
            PlainIconButton(
                NyamIcons.Gps,
                stringResource(R.string.edit_gps_cd),
                onLocate,
                tint = c.accent,
                iconSize = 21.dp,
            )
        }
    }
}

/** 주소 글자 칸. 비어 있으면 찾는 중인지에 따라 안내 글자를 보여 준다. */
@Composable
private fun AddressInput(
    address: String,
    finding: Boolean,
    label: String,
    onChange: (String) -> Unit,
    modifier: Modifier,
) {
    val c = NyamTheme.colors
    BasicTextField(
        value = address,
        onValueChange = onChange,
        singleLine = true,
        textStyle = NyamTheme.type.body.copy(color = c.ink),
        cursorBrush = SolidColor(c.accent),
        modifier = modifier.semantics { contentDescription = label },
        decorationBox = { inner ->
            Box(contentAlignment = Alignment.CenterStart) {
                if (address.isEmpty()) {
                    val hint = if (finding) R.string.edit_address_finding else R.string.edit_address_hint
                    Text(stringResource(hint), style = NyamTheme.type.body, color = c.ink3)
                }
                inner()
            }
        },
    )
}

/** 찾는 동안 칸 위로 빛이 지나간다. */
@Composable
private fun Modifier.sweep(light: Color): Modifier {
    // '애니메이션 줄이기'를 켰으면 빛을 움직이지 않는다. 찾는 중이라는 건 아래 안내 글이 알려 준다.
    if (NyamTheme.motion.reduced) return this
    val transition = rememberInfiniteTransition(label = "sweep")
    val t by transition.animateFloat(
        -1f,
        1f,
        infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart),
        label = "x",
    )
    return drawWithContent {
        drawContent()
        val x = size.width * t
        drawRect(
            Brush.linearGradient(
                0f to Color.Transparent,
                .5f to light.copy(alpha = .7f),
                1f to Color.Transparent,
                start = Offset(x, 0f),
                end = Offset(x + size.width * .6f, size.height),
            ),
        )
    }
}

/** 주소 칸 아래: 정해진 지역 칩과 한 줄 안내. 지역이 정해지면 칩이 튀어나온다. */
@Composable
fun AddressHint(
    region: Region,
    finding: Boolean,
) {
    val c = NyamTheme.colors
    val text =
        when {
            finding -> R.string.edit_hint_finding
            region != Region.UNKNOWN -> R.string.edit_hint_check
            else -> R.string.edit_hint_type
        }
    // 칩과 안내가 한 줄에 안 들어가면 안내를 다음 줄로 내린다(큰 글씨에서 한 글자씩 세로로 꺾이지 않게).
    FlowRow(
        Modifier.fillMaxWidth().padding(start = 2.dp, top = 8.dp).heightIn(min = 28.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        AnimatedVisibility(
            visible = region != Region.UNKNOWN && !finding,
            enter = scaleIn(initialScale = .6f) + fadeIn(),
        ) {
            Row(
                Modifier
                    .clip(
                        Dimens.pill,
                    ).background(c.ink)
                    .padding(start = 8.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Icon(NyamIcons.Pin, contentDescription = null, tint = c.bg, modifier = Modifier.size(14.dp))
                Text(region.fullLabel, style = NyamTheme.type.tiny, color = c.bg, modifier = Modifier.graphicsLayer { })
            }
        }
        Text(stringResource(text), style = NyamTheme.type.caption, color = c.ink2)
    }
}
