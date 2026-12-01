package com.easycd.nyamnyam.core.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/** 화면설계서 '글자'. 기기 글자 크기 설정을 따라 커지도록 sp로 둔다. */
@Immutable
data class NyamType(
    /** 화면 제목. 28sp, 800 */
    val screenTitle: TextStyle,
    /** 가운데 놓이는 작은 제목. 예: 맛집 추가, 설정 */
    val barTitle: TextStyle,
    /** 시트와 큰 카드 제목 */
    val sheetTitle: TextStyle,
    /** 가게 이름. 17sp, 700 */
    val placeName: TextStyle,
    /** 입력하는 글과 본문. 16sp, 400 */
    val body: TextStyle,
    val bodyBold: TextStyle,
    /** 버튼 글자 */
    val button: TextStyle,
    /** 칩, 탭 글자 */
    val label: TextStyle,
    /** 주소, 별점 같은 보조 글. 13sp, 500 */
    val caption: TextStyle,
    /** 칸 이름표 */
    val fieldLabel: TextStyle,
    /** 아주 작은 표시. 예: 대표, +2 */
    val tiny: TextStyle,
    /** 큰 숫자. 예: 상세 화면의 평균 */
    val bigNumber: TextStyle,
    /** 시작 화면의 앱 이름 */
    val display: TextStyle,
) {
    val material: Typography
        get() =
            Typography(
                bodyLarge = body,
                bodyMedium = body,
                labelLarge = button,
                titleLarge = sheetTitle,
                headlineMedium = screenTitle,
            )
}

private val tight = (-0.03).em

val DefaultType =
    NyamType(
        screenTitle =
            TextStyle(
                fontFamily = NotoSansKr,
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = tight,
                lineHeight = 34.sp,
            ),
        barTitle =
            TextStyle(
                fontFamily = NotoSansKr,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = tight,
            ),
        sheetTitle =
            TextStyle(
                fontFamily = NotoSansKr,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.02).em,
            ),
        placeName = TextStyle(fontFamily = NotoSansKr, fontSize = 17.sp, fontWeight = FontWeight.Bold),
        body = TextStyle(fontFamily = NotoSansKr, fontSize = 16.sp, fontWeight = FontWeight.Normal, lineHeight = 24.sp),
        bodyBold =
            TextStyle(
                fontFamily = NotoSansKr,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 24.sp,
            ),
        button = TextStyle(fontFamily = NotoSansKr, fontSize = 16.sp, fontWeight = FontWeight.Bold),
        label = TextStyle(fontFamily = NotoSansKr, fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
        caption =
            TextStyle(
                fontFamily = NotoSansKr,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                lineHeight = 19.sp,
            ),
        fieldLabel = TextStyle(fontFamily = NotoSansKr, fontSize = 13.sp, fontWeight = FontWeight.Bold),
        tiny = TextStyle(fontFamily = NotoSansKr, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold),
        bigNumber =
            TextStyle(
                fontFamily = NotoSansKr,
                fontSize = 44.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = tight,
            ),
        display =
            TextStyle(
                fontFamily = NotoSansKr,
                fontSize = 30.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = (-0.01).em,
            ),
    )

val LocalNyamType = staticCompositionLocalOf { DefaultType }
