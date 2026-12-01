package com.easycd.nyamnyam.core.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/** 모서리와 간격 토큰(화면설계서 '유리'). */
object Dimens {
    val cardRadius = 24.dp
    val sheetRadius = 34.dp
    val fieldRadius = 18.dp
    val dialogRadius = 30.dp
    val heroRadius = 32.dp

    /** 누르는 영역은 48dp 이상. */
    val touch = 48.dp
    val iconButton = 48.dp
    val bigButton = 54.dp
    val chipHeight = 48.dp

    val screenPadding = 16.dp
    val gap = 8.dp
    val gapLarge = 14.dp

    /** 하단 탭과 추가 버튼이 가리는 높이. 목록 끝에 이만큼 비워 둔다. */
    val bottomBarSpace = 120.dp

    /** 넓은 화면에서 한 줄 글과 입력 칸이 너무 길어지지 않게 하는 최대 폭. */
    val readableMax = 560.dp

    val cardShape = RoundedCornerShape(cardRadius)
    val sheetShape = RoundedCornerShape(sheetRadius)
    val fieldShape = RoundedCornerShape(fieldRadius)
    val dialogShape = RoundedCornerShape(dialogRadius)
    val pill = RoundedCornerShape(percent = 50)
}
