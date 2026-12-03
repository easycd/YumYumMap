package com.easycd.nyamnyam.core.ui.category

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.easycd.nyamnyam.core.ui.R
import com.easycd.nyamnyam.domain.model.Category
import com.easycd.nyamnyam.domain.model.Parking

/** 음식 종류에 딸린 화면 정보: 이름, 지도 핀 그림, 핀 색. 화이트와 블랙 모드에서 같은 색이다. */
@Immutable
data class CategoryStyle(
    @StringRes val label: Int,
    @DrawableRes val pin: Int,
    val color: Color,
)

/**
 * 종류마다 화면 정보를 한 곳에만 둔다(기술서 8장). when에 else를 쓰지 않으므로
 * 종류를 추가하고 여기를 빼먹으면 컴파일이 되지 않는다.
 */
fun Category.style(): CategoryStyle =
    when (this) {
        Category.KOREAN -> CategoryStyle(R.string.cat_korean, R.drawable.pin_korean, Color(0xFFC2410C))
        Category.WESTERN -> CategoryStyle(R.string.cat_western, R.drawable.pin_western, Color(0xFF1F6F8B))
        Category.CHINESE -> CategoryStyle(R.string.cat_chinese, R.drawable.pin_chinese, Color(0xFFB4232A))
        Category.CAFE -> CategoryStyle(R.string.cat_cafe, R.drawable.pin_cafe, Color(0xFF7B3FA0))
        Category.ATTRACTION -> CategoryStyle(R.string.cat_attraction, R.drawable.pin_attraction, Color(0xFF2F7D32))
        Category.ETC -> CategoryStyle(R.string.cat_etc, R.drawable.pin_etc, Color(0xFF6B5B4E))
    }

@Composable
fun Category.label(): String = stringResource(style().label)

@StringRes
fun Parking.labelRes(): Int =
    when (this) {
        Parking.AVAILABLE -> R.string.parking_available
        Parking.UNAVAILABLE -> R.string.parking_unavailable
        Parking.UNKNOWN -> R.string.parking_unknown
    }

@StringRes
fun Parking.shortLabelRes(): Int =
    when (this) {
        Parking.AVAILABLE -> R.string.parking_available_short
        Parking.UNAVAILABLE -> R.string.parking_unavailable_short
        Parking.UNKNOWN -> R.string.parking_unknown_short
    }

@Composable
fun Parking.label(): String = stringResource(labelRes())
