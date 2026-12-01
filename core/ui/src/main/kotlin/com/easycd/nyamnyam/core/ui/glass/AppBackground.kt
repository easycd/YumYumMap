package com.easycd.nyamnyam.core.ui.glass

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.easycd.nyamnyam.core.ui.theme.NyamColors
import com.easycd.nyamnyam.core.ui.theme.NyamTheme
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

/** 유리 판이 뒤를 흐리게 비출 때 쓰는 상태. [AppBackground]가 만든다. */
val LocalHazeState = staticCompositionLocalOf<HazeState?> { null }

/**
 * 화면 맨 아래에 한 번 그리는 배경: 한 방향 그라데이션과 천천히 떠다니는 빛 번짐 세 개.
 * 이 위에 놓이는 [GlassSurface]는 이 배경을 흐려서 비춘다.
 */
@Composable
fun AppBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val hazeState = rememberHazeState()
    val colors = NyamTheme.colors
    val drift = rememberDrift(NyamTheme.motion.reduced)
    Box(modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .hazeSource(hazeState, zIndex = 0f)
                .drawWall(colors, drift),
        )
        CompositionLocalProvider(LocalHazeState provides hazeState) {
            content()
        }
    }
}

/** 배경 위에서 스크롤되는 내용도 유리 뒤에 비치게 할 때 쓴다. 예: 하단 탭 뒤로 지나가는 카드. */
@Composable
fun Modifier.glassSource(zIndex: Float = 1f): Modifier {
    val state = LocalHazeState.current ?: return this
    return hazeSource(state, zIndex = zIndex)
}

@Composable
private fun rememberDrift(reduced: Boolean): State<Float> {
    if (reduced) return remember { mutableFloatStateOf(0f) }
    val transition = rememberInfiniteTransition(label = "drift")
    return transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(13_000, easing = LinearEasing), RepeatMode.Reverse),
        label = "drift",
    )
}

/** 떠다니는 값은 그리기 단계에서만 읽어 화면을 다시 구성하지 않는다. */
private fun Modifier.drawWall(
    colors: NyamColors,
    drift: State<Float>,
): Modifier = drawBehind { drawWall(colors, drift.value) }

private fun DrawScope.drawWall(
    colors: NyamColors,
    t: Float,
) {
    val w = size.width
    val h = size.height
    // 165도 방향의 한 줄 그라데이션.
    drawRect(
        Brush.linearGradient(
            0f to colors.wall[0],
            .36f to colors.wall[1],
            .62f to colors.wall[2],
            1f to colors.wall[3],
            start = Offset(w * .37f, 0f),
            end = Offset(w * .63f, h),
        ),
    )
    blob(colors.blobs[0], Offset(w * (-.05f + .06f * t), h * (.05f + .08f * t)), w * .75f)
    blob(colors.blobs[1], Offset(w * (1.05f - .06f * t), h * (.42f + .05f * t)), w * .7f)
    blob(colors.blobs[2], Offset(w * (.1f + .08f * t), h * (1.0f - .06f * t)), w * .72f)
}

private fun DrawScope.blob(
    color: Color,
    center: Offset,
    radius: Float,
) {
    drawCircle(
        Brush.radialGradient(
            0f to color.copy(alpha = .95f),
            .55f to color.copy(alpha = .45f),
            1f to color.copy(alpha = 0f),
            center = center,
            radius = radius,
        ),
        radius = radius,
        center = center,
    )
}
