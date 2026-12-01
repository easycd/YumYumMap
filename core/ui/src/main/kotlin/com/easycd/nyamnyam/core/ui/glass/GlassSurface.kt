package com.easycd.nyamnyam.core.ui.glass

import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.easycd.nyamnyam.core.ui.theme.Dimens
import com.easycd.nyamnyam.core.ui.theme.NyamColors
import com.easycd.nyamnyam.core.ui.theme.NyamTheme
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur

/** 유리의 진하기. 시트와 안내 창은 글자가 잘 읽히게 더 진하다. */
enum class GlassLevel { Regular, Strong }

/**
 * 실시간 흐림을 쓸지. 목록이 빠르게 넘어가는 동안처럼 성능이 모자랄 때 false로 내려 보낸다.
 * Android 12 미만은 이 값과 상관없이 흐림 없이 진한 유리색으로 그린다.
 */
val LocalGlassBlur = compositionLocalOf { true }

private val blurSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/**
 * 유리 판 하나(기술서 10장). 화면은 흐림 값이나 테두리 빛을 직접 다루지 않고 이것으로 감싸기만 한다.
 * - 뒤 배경을 18dp 흐리고 채도를 높여 비춘다(Android 12 이상).
 * - 가장자리 1dp 선에 주황빛과 노란빛이 돌고, 위쪽 안쪽에 밝은 선, 표면에 비스듬한 광택이 있다.
 * - [onClick]이 있으면 누를 때 살짝 줄었다가 돌아온다.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = Dimens.cardShape,
    level: GlassLevel = GlassLevel.Regular,
    elevation: Dp = 10.dp,
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    role: Role? = Role.Button,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = NyamTheme.colors
    val motion = NyamTheme.motion
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null) .96f else 1f,
        animationSpec = tween(motion.ms(motion.press), easing = motion.spring),
        label = "press",
    )
    Box(
        modifier =
            modifier
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }.shadow(
                    elevation,
                    shape,
                    clip = false,
                    ambientColor = colors.glassShadow,
                    spotColor = colors.glassShadow,
                ).clip(shape)
                .glassFill(colors, level)
                .glassEdges(colors, shape)
                .let {
                    if (onClick == null) {
                        it
                    } else {
                        it.clickable(
                            interaction,
                            indication = null,
                            role = role,
                            onClickLabel = onClickLabel,
                            onClick = onClick,
                        )
                    }
                },
        contentAlignment = contentAlignment,
        content = content,
    )
}

@Composable
private fun Modifier.glassFill(
    colors: NyamColors,
    level: GlassLevel,
): Modifier {
    val tint = if (level == GlassLevel.Strong) colors.glassStrong else colors.glass
    val haze = LocalHazeState.current
    if (!blurSupported || haze == null || !LocalGlassBlur.current) {
        val fallback = if (level == GlassLevel.Strong) colors.glassStrong.copy(alpha = .98f) else colors.glassOpaque
        return drawWithCache { onDrawBehind { drawRect(fallback) } }
    }
    val style =
        remember(tint) {
            HazeBlurStyle {
                blurRadius(18.dp)
                noiseFactor(0f)
                colorEffects(listOf(HazeColorEffect.colorFilter(saturation), HazeColorEffect.tint(tint)))
            }
        }
    return hazeBlur(HazeInput.Sources(haze), style)
}

private val saturation = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(1.9f) })

/** 표면 광택, 위쪽 밝은 선, 무지갯빛 테두리. */
private fun Modifier.glassEdges(
    colors: NyamColors,
    shape: Shape,
): Modifier =
    drawWithCache {
        val outline: Outline = shape.createOutline(size, layoutDirection, this)
        val path = Path().apply { addOutline(outline) }
        val edge = 1.dp.toPx()
        val sheen =
            Brush.linearGradient(
                0f to colors.sheenStart,
                .42f to colors.sheenMid,
                1f to colors.sheenEnd,
                start = Offset.Zero,
                end = Offset(size.width, size.height),
            )
        val iridescent =
            Brush.linearGradient(
                colors.iridescence.map { it.copy(alpha = it.alpha * .7f) },
                start = Offset.Zero,
                end = Offset(size.width, size.height),
            )
        val highlight =
            Brush.verticalGradient(
                0f to colors.glassHighlight,
                1f to Color.Transparent,
                startY = 0f,
                endY = 2.5.dp.toPx(),
            )
        onDrawWithContent {
            drawPath(path, sheen)
            clipPath(path) { drawRect(highlight, size = size.copy(height = 2.5.dp.toPx())) }
            drawContent()
            drawPath(path, colors.glassEdge, style = Stroke(edge))
            drawPath(path, iridescent, style = Stroke(edge))
        }
    }
