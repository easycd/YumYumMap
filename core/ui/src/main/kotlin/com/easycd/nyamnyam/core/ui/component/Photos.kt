package com.easycd.nyamnyam.core.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import com.easycd.nyamnyam.core.ui.category.style
import com.easycd.nyamnyam.core.ui.theme.NyamTheme
import com.easycd.nyamnyam.domain.model.Category
import com.easycd.nyamnyam.domain.model.Photo

/**
 * 사진 파일 이름을 그림을 읽을 수 있는 값(파일 경로 등)으로 바꾼다.
 * 사진이 어디 저장되는지는 데이터 계층만 알므로 app이 이 값을 채워 준다.
 */
fun interface PhotoResolver {
    fun resolve(photo: Photo): Any?
}

val LocalPhotoResolver = staticCompositionLocalOf { PhotoResolver { null } }

/** 맛집 사진 한 장. 사진이 없으면 음식 종류 색의 기본 그림(접시)을 그린다. */
@Composable
fun PlacePhoto(
    photo: Photo?,
    category: Category,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    contentScale: ContentScale = ContentScale.Crop,
    placeholder: Boolean = true,
) {
    Box(modifier) {
        if (placeholder || photo == null) PlatePlaceholder(category, Modifier.fillMaxSize())
        if (photo != null) {
            AsyncImage(
                model = LocalPhotoResolver.current.resolve(photo),
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/** 사진이 없을 때의 기본 그림: 종류 색 바탕 위에 위에서 본 접시와 음식. */
@Composable
fun PlatePlaceholder(
    category: Category,
    modifier: Modifier = Modifier,
) {
    val c = NyamTheme.colors
    val base = category.style().color
    val table = lerp(base, c.bg, if (c.isDark) .55f else .35f)
    val food = lerp(base, Color.White, .18f)
    Canvas(modifier) {
        drawRect(table)
        val r = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)
        drawCircle(c.plateRim, radius = r * .9f, center = center)
        drawCircle(c.plate, radius = r * .84f, center = center)
        drawCircle(food, radius = r * .58f, center = center)
        drawCircle(
            Brush.radialGradient(
                0f to Color.White.copy(alpha = .45f),
                1f to Color.White.copy(alpha = 0f),
                center = Offset(center.x - r * .16f, center.y - r * .2f),
                radius = r * .3f,
            ),
            radius = r * .3f,
            center = Offset(center.x - r * .16f, center.y - r * .2f),
        )
    }
}
