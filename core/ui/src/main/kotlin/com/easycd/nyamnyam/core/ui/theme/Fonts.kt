package com.easycd.nyamnyam.core.ui.theme

import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.easycd.nyamnyam.core.ui.R

/**
 * 화면설계서 '글자': Noto Sans KR. 굵기를 바꿀 수 있는 글꼴 파일 하나에 모든 굵기가 들어 있어,
 * 쓰는 굵기(400~900)만 이름을 붙여 꺼내 쓴다. 라이선스는 SIL OFL 1.1(assets/licenses/NotoSansKR-OFL.txt).
 */
@OptIn(ExperimentalTextApi::class)
val NotoSansKr: FontFamily =
    FontFamily(
        listOf(
            FontWeight.Normal,
            FontWeight.Medium,
            FontWeight.SemiBold,
            FontWeight.Bold,
            FontWeight.ExtraBold,
            FontWeight.Black,
        ).map { weight ->
            Font(
                R.font.noto_sans_kr,
                weight = weight,
                variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
            )
        },
    )
