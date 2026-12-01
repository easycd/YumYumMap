package com.easycd.nyamnyam.core.ui.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.easycd.nyamnyam.core.ui.glass.GlassSurface
import com.easycd.nyamnyam.core.ui.theme.Dimens
import com.easycd.nyamnyam.core.ui.theme.NyamTheme

enum class PillStyle {
    /** 강조색. 예: 저장, 첫 맛집 추가 */
    Accent,

    /** 옅은 바탕. 안내 창의 보조 버튼 */
    Quiet,

    /** 테두리만 있는 옅은 바탕. 예: 필터 지우기, 글로 복사 */
    Ghost,
}

/** 누르면 살짝 줄었다가 돌아오는 효과. 버튼, 칩, 카드가 함께 쓴다. */
@Composable
fun Modifier.pressScale(
    interaction: MutableInteractionSource,
    pressedScale: Float = .96f,
): Modifier {
    val pressed by interaction.collectIsPressedAsState()
    val motion = NyamTheme.motion
    val scale by animateFloatAsState(
        if (pressed) pressedScale else 1f,
        tween(motion.ms(motion.press), easing = motion.spring),
        label = "press",
    )
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/** 알약 모양 버튼. */
@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: PillStyle = PillStyle.Accent,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    height: Dp = Dimens.bigButton,
) {
    val c = NyamTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val (bg, fg) =
        when (style) {
            PillStyle.Accent -> c.accent to c.accentInk
            PillStyle.Quiet -> c.line to c.ink
            PillStyle.Ghost -> c.line to c.ink
        }
    Row(
        modifier =
            modifier
                .sizeIn(minHeight = height)
                .pressScale(interaction)
                .alpha(if (enabled) 1f else .4f)
                .then(if (style == PillStyle.Accent && enabled) Modifier.accentGlow(c.accent) else Modifier)
                .clip(Dimens.pill)
                .background(bg)
                .then(if (style == PillStyle.Ghost) Modifier.border(1.dp, c.line2, Dimens.pill) else Modifier)
                .then(if (style == PillStyle.Accent) Modifier.accentShine() else Modifier)
                .clickable(interaction, null, enabled = enabled, role = Role.Button, onClick = onClick)
                .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(20.dp))
            Box(Modifier.size(8.dp))
        }
        // 좁은 화면(플립, 큰 글씨 설정)에서도 글자가 잘리지 않게 칸에 맞춰 조금씩 줄인다.
        val style = NyamTheme.type.button
        Text(
            text,
            style = style,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            autoSize = TextAutoSize.StepBased(minFontSize = MIN_LABEL_SIZE, maxFontSize = style.fontSize),
        )
    }
}

private val MIN_LABEL_SIZE = 11.sp

/** 강조색 버튼 아래로 번지는 빛. */
private fun Modifier.accentGlow(color: Color) = shadow(12.dp, Dimens.pill, ambientColor = color, spotColor = color)

/** 강조색 버튼 위쪽의 볼록한 광택. */
private fun Modifier.accentShine() =
    drawWithCache {
        val shine =
            Brush.verticalGradient(
                0f to Color.White.copy(alpha = .38f),
                .5f to Color.White.copy(alpha = 0f),
                1f to Color.Black.copy(alpha = .1f),
                startY = 0f,
                endY = size.height,
            )
        onDrawBehind { drawRect(shine, topLeft = Offset.Zero, size = size) }
    }

/** 둥근 유리 아이콘 버튼. 누르는 영역은 48dp. */
@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = Dimens.iconButton,
    iconSize: Dp = 22.dp,
    tint: Color = NyamTheme.colors.ink,
) {
    GlassSurface(
        modifier = modifier.size(size),
        shape = Dimens.pill,
        elevation = 6.dp,
        onClick = onClick,
        onClickLabel = contentDescription,
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(iconSize))
    }
}

/** 바탕 없이 아이콘만 있는 버튼. 누르는 영역은 48dp. */
@Composable
fun PlainIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = NyamTheme.colors.ink,
    iconSize: Dp = 22.dp,
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier =
            modifier
                .size(Dimens.touch)
                .pressScale(interaction, .88f)
                .clip(Dimens.pill)
                .clickable(interaction, null, role = Role.Button, onClickLabel = contentDescription, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(iconSize))
    }
}
