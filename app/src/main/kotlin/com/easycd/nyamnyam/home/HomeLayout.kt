package com.easycd.nyamnyam.home

import androidx.compose.material3.adaptive.WindowAdaptiveInfo
import androidx.window.core.layout.WindowSizeClass

/** 홈 화면을 어떤 모양으로 그릴지. 창 크기와 접힘 상태로만 정한다. */
enum class HomeLayout {
    /** 일반 폰, 폴드 접힘, 플립 펼침: 한 칸에 탭 두 개 */
    Phone,

    /** 폭 600dp 이상(폴드 펼침): 왼쪽 목록, 오른쪽 지도·상세·추가 */
    Wide,

    /** 플립을 반쯤 접어 세움: 위에 지도, 아래에 목록과 버튼 */
    Tabletop,
    ;

    companion object {
        /** 넓은 화면이 먼저다. 펼친 폴드를 반쯤 접어도 두 칸이 더 쓰기 편하다. */
        fun of(info: WindowAdaptiveInfo): HomeLayout =
            when {
                info.windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND) -> Wide
                info.windowPosture.isTabletop -> Tabletop
                else -> Phone
            }
    }
}
