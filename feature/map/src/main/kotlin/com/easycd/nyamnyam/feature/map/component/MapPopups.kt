package com.easycd.nyamnyam.feature.map.component

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.easycd.nyamnyam.core.ui.category.label
import com.easycd.nyamnyam.core.ui.component.CategoryPin
import com.easycd.nyamnyam.core.ui.component.LocalToastState
import com.easycd.nyamnyam.core.ui.component.PlacePhoto
import com.easycd.nyamnyam.core.ui.component.ratingLine
import com.easycd.nyamnyam.core.ui.glass.GlassLevel
import com.easycd.nyamnyam.core.ui.glass.GlassSurface
import com.easycd.nyamnyam.core.ui.icon.NyamIcons
import com.easycd.nyamnyam.core.ui.theme.NyamTheme
import com.easycd.nyamnyam.core.ui.util.formatAverage
import com.easycd.nyamnyam.domain.model.MapPin
import com.easycd.nyamnyam.domain.model.Place
import com.easycd.nyamnyam.domain.model.PlaceId
import com.easycd.nyamnyam.feature.map.R
import kotlinx.coroutines.launch
import com.easycd.nyamnyam.core.ui.R as UiR

private val popupShape = RoundedCornerShape(20.dp)

/** 핀 하나를 눌렀을 때: 사진, 가게 이름, 종류·지역·주차, 평균 별점, 주소 복사와 네이버 검색, 상세 보기. */
@Composable
fun PlacePopup(
    place: Place,
    onOpenPlace: (PlaceId) -> Unit,
    onNaver: () -> Unit,
) {
    val c = NyamTheme.colors
    GlassSurface(Modifier.fillMaxWidth(), shape = popupShape, level = GlassLevel.Strong, onClick = {
        onOpenPlace(place.id)
    }) {
        Column(Modifier.padding(bottom = 10.dp)) {
            Row(Modifier.fillMaxWidth().height(72.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                place.photos.take(2).ifEmpty { listOf(null) }.forEach { photo ->
                    PlacePhoto(photo, place.category, Modifier.weight(1f).fillMaxSize())
                }
            }
            Text(
                place.name,
                style = NyamTheme.type.placeName,
                color = c.accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 10.dp),
            )
            Text(
                listOf(place.category.label(), place.region.sigunguLabel, place.parking.label())
                    .filter {
                        it.isNotBlank()
                    }.joinToString(" · "),
                style = NyamTheme.type.caption,
                color = c.ink2,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 14.dp),
            )
            ScoreLine(place)
            PopupActions(place, onNaver, onOpen = { onOpenPlace(place.id) })
        }
    }
}

@Composable
private fun ScoreLine(place: Place) {
    val c = NyamTheme.colors
    Row(Modifier.padding(start = 14.dp, end = 14.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(NyamIcons.Star, null, tint = c.star, modifier = Modifier.size(14.dp))
        Text(
            formatAverage(place.rating.average),
            style = NyamTheme.type.label,
            color = c.ink,
            modifier = Modifier.padding(start = 3.dp, end = 6.dp),
        )
        Text(ratingLine(place.rating), style = NyamTheme.type.caption, color = c.ink2, maxLines = 1)
    }
}

@Composable
private fun PopupActions(
    place: Place,
    onNaver: () -> Unit,
    onOpen: () -> Unit,
) {
    val clipboard = LocalClipboard.current
    val toast = LocalToastState.current
    val scope = rememberCoroutineScope()
    val copied = stringResource(UiR.string.toast_address_copied)
    Row(
        Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RoundAction(NyamIcons.Copy, stringResource(UiR.string.cd_copy_address)) {
            scope.launch {
                clipboard.setClipEntry(
                    ClipEntry(android.content.ClipData.newPlainText(place.address, place.address)),
                )
            }
            toast.show(copied)
        }
        Spacer(Modifier.size(8.dp))
        RoundAction(NyamIcons.Search, stringResource(UiR.string.cd_naver_search), onNaver)
        Spacer(Modifier.weight(1f))
        Row(
            Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(24.dp))
                .border(1.dp, NyamTheme.colors.line2, RoundedCornerShape(24.dp))
                .clickable(role = Role.Button, onClick = onOpen)
                .padding(start = 16.dp, end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.map_open_detail), style = NyamTheme.type.label, color = NyamTheme.colors.ink)
            Icon(NyamIcons.Next, null, tint = NyamTheme.colors.ink, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun RoundAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .size(48.dp)
            .clip(CircleShape)
            .border(1.dp, NyamTheme.colors.line2, CircleShape)
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = label, tint = NyamTheme.colors.ink, modifier = Modifier.size(18.dp))
    }
}

/** 같은 자리에 맛집이 여러 곳일 때: "이 자리에 2곳"과 줄 목록. 줄을 누르면 상세. */
@Composable
fun GroupPopup(
    pin: MapPin,
    onOpenPlace: (PlaceId) -> Unit,
) {
    val c = NyamTheme.colors
    GlassSurface(Modifier.fillMaxWidth(), shape = popupShape, level = GlassLevel.Strong, role = null) {
        Column(Modifier.padding(start = 6.dp, end = 6.dp, top = 12.dp, bottom = 6.dp)) {
            Text(
                stringResource(R.string.map_here_count, pin.places.size),
                style = NyamTheme.type.bodyBold,
                color = c.ink,
                modifier = Modifier.padding(start = 10.dp, bottom = 6.dp),
            )
            pin.places.forEach { place ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(role = Role.Button) { onOpenPlace(place.id) }
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CategoryPin(place.category, width = 18.dp)
                    Text(
                        place.name,
                        style = NyamTheme.type.label,
                        color = c.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        stringResource(R.string.map_score, formatAverage(place.rating.average)),
                        style = NyamTheme.type.caption,
                        color = c.ink2,
                    )
                    Icon(NyamIcons.Next, null, tint = c.ink2, modifier = Modifier.size(14.dp))
                }
            }
        }
    }
}
