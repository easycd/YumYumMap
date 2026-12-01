package com.easycd.nyamnyam.feature.detail.component

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.easycd.nyamnyam.core.ui.component.GlassIconButton
import com.easycd.nyamnyam.core.ui.component.PlacePhoto
import com.easycd.nyamnyam.core.ui.icon.NyamIcons
import com.easycd.nyamnyam.core.ui.theme.NyamTheme
import com.easycd.nyamnyam.domain.model.Category
import com.easycd.nyamnyam.domain.model.Photo
import com.easycd.nyamnyam.feature.detail.R

/** 사진을 화면 가득 크게 본다. 두 손가락으로 확대하고, 두 번 누르면 원래 크기로 돌아온다. */
@Composable
fun PhotoViewer(
    photos: List<Photo>,
    category: Category,
    page: Int,
    onPageChange: (Int) -> Unit,
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)
    val pager = rememberPagerState(initialPage = page.coerceIn(0, photos.lastIndex)) { photos.size }
    LaunchedEffect(pager) { snapshotFlow { pager.currentPage }.collect(onPageChange) }
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { index ->
            ZoomablePhoto(photos[index], category)
        }
        Text(
            stringResource(R.string.detail_viewer_count, pager.currentPage + 1, photos.size),
            style = NyamTheme.type.bodyBold,
            color = Color.White,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(top = 18.dp),
        )
        GlassIconButton(
            NyamIcons.Close,
            stringResource(R.string.detail_viewer_close_cd),
            onClose,
            modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(8.dp),
        )
    }
}

@Composable
private fun ZoomablePhoto(
    photo: Photo,
    category: Category,
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val transform =
        rememberTransformableState { zoom, pan, _ ->
            scale = (scale * zoom).coerceIn(1f, 5f)
            offset = if (scale == 1f) Offset.Zero else offset + pan
        }
    Box(
        Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(onDoubleTap = {
                    scale = 1f
                    offset = Offset.Zero
                })
            }.transformable(transform, canPan = { scale > 1f }),
        contentAlignment = Alignment.Center,
    ) {
        PlacePhoto(
            photo = photo,
            category = category,
            contentScale = ContentScale.Fit,
            placeholder = false,
            modifier =
                Modifier.fillMaxSize().graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                },
        )
    }
}
