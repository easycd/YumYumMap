package com.easycd.nyamnyam.feature.detail.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.easycd.nyamnyam.core.ui.component.GlassIconButton
import com.easycd.nyamnyam.core.ui.component.PlacePhoto
import com.easycd.nyamnyam.core.ui.glass.GlassSurface
import com.easycd.nyamnyam.core.ui.icon.NyamIcons
import com.easycd.nyamnyam.core.ui.theme.Dimens
import com.easycd.nyamnyam.core.ui.theme.NyamTheme
import com.easycd.nyamnyam.domain.model.Place
import com.easycd.nyamnyam.feature.detail.R

/** 위쪽 사진. 옆으로 넘겨 보고, 누르면 화면 가득 크게 본다. 사진이 없으면 기본 그림. */
@Composable
fun DetailHero(
    place: Place,
    page: Int,
    onPageChange: (Int) -> Unit,
    onOpenViewer: () -> Unit,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val count = place.photos.size.coerceAtLeast(1)
    val pager = rememberPagerState(initialPage = page.coerceIn(0, count - 1)) { count }
    LaunchedEffect(pager) { snapshotFlow { pager.currentPage }.collect(onPageChange) }
    LaunchedEffect(page) { if (page != pager.currentPage && page < count) pager.scrollToPage(page) }
    Box(
        Modifier
            .fillMaxWidth()
            .height(256.dp)
            .padding(horizontal = 8.dp)
            .clip(RoundedCornerShape(Dimens.heroRadius)),
    ) {
        HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { index ->
            val label = stringResource(R.string.detail_photo_cd, place.name, index + 1, count)
            PlacePhoto(
                photo = place.photos.getOrNull(index),
                category = place.category,
                contentDescription = label,
                modifier =
                    Modifier
                        .fillMaxSize()
                        .then(
                            if (place.photos.isEmpty()) {
                                Modifier
                            } else {
                                Modifier.clickable(role = Role.Image, onClickLabel = label, onClick = onOpenViewer)
                            },
                        ),
            )
        }
        Row(
            Modifier.fillMaxWidth().padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            GlassIconButton(NyamIcons.Back, stringResource(R.string.detail_back_cd), onBack)
            Spacer(Modifier.weight(1f))
            GlassIconButton(NyamIcons.Edit, stringResource(R.string.detail_edit_cd), onEdit, iconSize = 20.dp)
            GlassIconButton(NyamIcons.Trash, stringResource(R.string.detail_delete_cd), onDelete, iconSize = 20.dp)
        }
        if (count >
            1
        ) {
            PageDots(count, pager.currentPage, Modifier.align(Alignment.BottomCenter).padding(bottom = 40.dp))
        }
    }
}

/** 지금 몇 번째 사진인지. 고른 점은 옆으로 늘어난다. */
@Composable
private fun PageDots(
    count: Int,
    current: Int,
    modifier: Modifier,
) {
    val c = NyamTheme.colors
    GlassSurface(modifier, shape = RoundedCornerShape(12.dp), elevation = 2.dp, role = null) {
        Row(Modifier.padding(horizontal = 9.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            repeat(count) { i ->
                Box(
                    Modifier
                        .height(6.dp)
                        .width(if (i == current) 14.dp else 6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (i == current) c.ink else c.ink.copy(alpha = .3f)),
                )
            }
        }
    }
}
