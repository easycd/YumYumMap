package com.easycd.nyamnyam.core.ui.component

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.easycd.nyamnyam.core.ui.glass.GlassLevel
import com.easycd.nyamnyam.core.ui.glass.GlassSurface
import com.easycd.nyamnyam.core.ui.theme.Dimens
import com.easycd.nyamnyam.core.ui.theme.NyamTheme

/** 뒤를 어둡게 덮는 막. 누르면 닫힌다. */
@Composable
private fun BoxScope.Scrim(onDismiss: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        Modifier
            .matchParentSize()
            .background(NyamTheme.colors.scrim)
            .clickable(interaction, indication = null, onClick = onDismiss),
    )
}

/**
 * 아래에서 올라와 살짝 튕기며 멈추는 유리 시트(화면설계서 '움직임'). 예: 보내기
 * 같은 화면 안에 겹쳐 그리므로 뒤의 내용이 유리에 흐리게 비친다.
 */
@Composable
fun BottomSheetOverlay(
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    BackHandler(onBack = onDismiss)
    val motion = NyamTheme.motion
    val rise = remember { Animatable(if (motion.reduced) 0f else 1f) }
    LaunchedEffect(Unit) { rise.animateTo(0f, tween(motion.ms(motion.sheetRise), easing = motion.spring)) }
    val maxHeight = windowHeight() * .9f
    Box(Modifier.fillMaxSize()) {
        Scrim(onDismiss)
        GlassSurface(
            modifier =
                Modifier
                    .align(Alignment.BottomEnd)
                    .paneWidth()
                    .navigationBarsPadding()
                    .padding(8.dp)
                    .heightIn(max = maxHeight)
                    .graphicsLayer {
                        translationY = rise.value * size.height
                        alpha = 1f - rise.value * .6f
                    },
            shape = Dimens.sheetShape,
            level = GlassLevel.Strong,
            role = null,
        ) {
            Column(
                Modifier
                    .verticalScroll(
                        rememberScrollState(),
                    ).padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 18.dp),
            ) {
                Box(
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(bottom = 12.dp)
                        .size(width = 36.dp, height = 4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(NyamTheme.colors.line2),
                )
                content()
            }
        }
    }
}

/** 위에서 내려오는 유리 판. 예: 찾기 */
@Composable
fun TopDropOverlay(
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    BackHandler(onBack = onDismiss)
    val motion = NyamTheme.motion
    val drop = remember { Animatable(if (motion.reduced) 0f else 1f) }
    LaunchedEffect(Unit) { drop.animateTo(0f, tween(motion.ms(motion.searchDrop), easing = motion.spring)) }
    Box(Modifier.fillMaxSize()) {
        Scrim(onDismiss)
        GlassSurface(
            modifier =
                Modifier
                    .align(Alignment.TopEnd)
                    .paneWidth()
                    .statusBarsPadding()
                    .padding(8.dp)
                    .heightIn(max = windowHeight() * .84f)
                    .graphicsLayer {
                        translationY = -drop.value * size.height
                        alpha = 1f - drop.value
                    },
            shape = RoundedCornerShape(30.dp),
            level = GlassLevel.Strong,
            role = null,
        ) {
            Column(Modifier.padding(10.dp), content = content)
        }
    }
}

/**
 * 판의 폭. 넓은 창(펼친 폴드 등)에서는 접히는 선에 걸치지 않게 오른쪽 칸만 쓴다(알림과 같은 규칙).
 */
@Composable
private fun Modifier.paneWidth(): Modifier {
    val wide =
        with(LocalDensity.current) {
            LocalWindowInfo.current.containerSize.width
                .toDp()
        } >= WIDE_WINDOW
    return fillMaxWidth(if (wide) .5f else 1f)
}

/** 이 폭부터 화면을 두 칸으로 나눈다(Material 창 크기 '중간'의 시작). */
private val WIDE_WINDOW = 600.dp

/** 지금 창의 높이. 접는 폰이나 화면 나누기에서도 실제 창 크기를 따른다. */
@Composable
private fun windowHeight(): Dp =
    with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.height
            .toDp()
    }
