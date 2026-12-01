package com.easycd.nyamnyam.home

import androidx.activity.ComponentActivity
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.window.core.layout.WindowSizeClass
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowLayoutInfo
import androidx.window.testing.layout.FoldingFeature
import androidx.window.testing.layout.WindowLayoutInfoPublisherRule
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * 기기 테스트: 접힘 상태를 흉내 내어 홈 화면 모양이 바뀌는지 본다.
 * 에뮬레이터는 반쯤 접어도 힌지를 '평평함'으로 알려 주는 경우가 있어, 접힘 정보는 테스트가 직접 넣는다.
 */
@RunWith(AndroidJUnit4::class)
class HomeLayoutTest {
    @get:Rule(order = 0)
    val publisher = WindowLayoutInfoPublisherRule()

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<ComponentActivity>()

    private var layout: HomeLayout? = null
    private var wide = false

    private fun show() =
        compose.setContent {
            val info = currentWindowAdaptiveInfo()
            wide = info.windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)
            layout = HomeLayout.of(info)
        }

    private fun fold(state: FoldingFeature.State) {
        val feature =
            FoldingFeature(
                activity = compose.activity,
                state = state,
                orientation = FoldingFeature.Orientation.HORIZONTAL,
            )
        publisher.overrideWindowLayoutInfo(WindowLayoutInfo(listOf(feature)))
        compose.waitForIdle()
    }

    @Test
    fun halfOpenedHorizontalFoldIsTabletopUnlessWide() {
        show()
        fold(FoldingFeature.State.HALF_OPENED)

        assertEquals(if (wide) HomeLayout.Wide else HomeLayout.Tabletop, layout)
    }

    @Test
    fun flatFoldStaysPhoneUnlessWide() {
        show()
        fold(FoldingFeature.State.FLAT)

        assertEquals(if (wide) HomeLayout.Wide else HomeLayout.Phone, layout)
    }

    @Test
    fun noFoldIsPhoneUnlessWide() {
        show()
        publisher.overrideWindowLayoutInfo(WindowLayoutInfo(emptyList()))
        compose.waitForIdle()

        assertEquals(if (wide) HomeLayout.Wide else HomeLayout.Phone, layout)
    }
}
