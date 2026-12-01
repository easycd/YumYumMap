package com.easycd.nyamnyam.core.ui.theme

import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext

/**
 * 화면설계서 '움직임' 표의 값. 기기에서 애니메이션을 껐으면 모든 시간이 0이 되어 바로 바뀐다.
 * 움직임 하나는 0.5초를 넘기지 않는다.
 */
@Immutable
data class Motion(
    val reduced: Boolean,
    /** 화면 이동: 오른쪽에서 밀려 들어옴 */
    val screenPush: Int,
    /** 뒤로 가기: 왼쪽에서 돌아옴 */
    val screenPop: Int,
    /** 추가 화면, 시트: 아래에서 올라와 튕기며 멈춤 */
    val sheetRise: Int,
    /** 지역 찾기: 위에서 내려옴 */
    val searchDrop: Int,
    /** 하단 탭 알약 */
    val tabSlide: Int,
    /** 맛집 카드가 차례로 떠오르는 간격 */
    val cardStagger: Int,
    /** 별이 하나씩 튀어 오르는 간격 */
    val starStagger: Int,
    /** 지도 핀이 떨어지는 시간 */
    val pinDrop: Int,
    /** 버튼, 칩, 카드를 눌렀을 때 */
    val press: Int,
    /** 알림이 떠 있는 시간 */
    val toastHold: Long,
    /** 화면 모드 전환 */
    val modeSwitch: Int,
    val spring: Easing,
    val ease: Easing,
) {
    fun ms(value: Int): Int = if (reduced) 0 else value
}

private val Spring = CubicBezierEasing(.34f, 1.45f, .5f, 1f)
private val Ease = CubicBezierEasing(.2f, .8f, .2f, 1f)

val DefaultMotion =
    Motion(
        reduced = false,
        screenPush = 400,
        screenPop = 360,
        sheetRise = 500,
        searchDrop = 450,
        tabSlide = 500,
        cardStagger = 50,
        starStagger = 45,
        pinDrop = 500,
        press = 250,
        toastHold = 3_000,
        modeSwitch = 500,
        spring = Spring,
        ease = Ease,
    )

val ReducedMotion =
    DefaultMotion.copy(
        reduced = true,
        screenPush = 0,
        screenPop = 0,
        sheetRise = 0,
        searchDrop = 0,
        tabSlide = 0,
        cardStagger = 0,
        starStagger = 0,
        pinDrop = 0,
        press = 0,
        modeSwitch = 0,
    )

val LocalMotion = staticCompositionLocalOf { DefaultMotion }

/** 기기의 '애니메이션 줄이기'(애니메이터 길이 배율 0)를 따른다. */
@Composable
fun rememberMotion(): Motion {
    val context = LocalContext.current
    return remember(context) {
        val scale = Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        if (scale == 0f) ReducedMotion else DefaultMotion
    }
}
