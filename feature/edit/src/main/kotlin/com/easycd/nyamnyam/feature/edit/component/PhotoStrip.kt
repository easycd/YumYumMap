package com.easycd.nyamnyam.feature.edit.component

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.easycd.nyamnyam.core.ui.component.PlacePhoto
import com.easycd.nyamnyam.core.ui.icon.NyamIcons
import com.easycd.nyamnyam.core.ui.theme.Dimens
import com.easycd.nyamnyam.core.ui.theme.NyamTheme
import com.easycd.nyamnyam.domain.model.Category
import com.easycd.nyamnyam.domain.model.Photo
import com.easycd.nyamnyam.domain.model.Place
import com.easycd.nyamnyam.feature.edit.R
import kotlin.math.roundToInt

private val THUMB = 56.dp
private val GAP = 10.dp

/** 사진을 어디서 가져올지. */
enum class PhotoSource { Album, Camera }

/**
 * 사진 칸: 맨 앞 사진이 대표 사진. 사진을 누르면 대표가 되고, 길게 눌러 끌면 순서가 바뀐다.
 * 사진 위 X로 지우고, 5장이 차면 추가 칸이 사라진다.
 */
@Composable
fun PhotoStrip(
    photos: List<Photo>,
    category: Category,
    onAdd: (PhotoSource) -> Unit,
    onRemove: (Int) -> Unit,
    onMove: (from: Int, to: Int) -> Unit,
) {
    val stepPx = with(LocalDensity.current) { (THUMB + GAP).toPx() }
    Row(horizontalArrangement = Arrangement.spacedBy(GAP), verticalAlignment = Alignment.CenterVertically) {
        photos.forEachIndexed { index, photo ->
            DraggableThumb(photo, index, photos.size, category, stepPx, onRemove, onMove)
        }
        if (photos.size < Place.MAX_PHOTOS) AddPhotoButton(onAdd)
    }
}

@Composable
private fun DraggableThumb(
    photo: Photo,
    index: Int,
    count: Int,
    category: Category,
    stepPx: Float,
    onRemove: (Int) -> Unit,
    onMove: (Int, Int) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    var dragX by remember(photo) { mutableFloatStateOf(0f) }
    var dragging by remember(photo) { mutableStateOf(false) }
    val description = stringResource(R.string.edit_photo_cd, index + 1)
    Box(
        Modifier
            .zIndex(if (dragging) 1f else 0f)
            .graphicsLayer {
                translationX = dragX
                val s = if (dragging) 1.1f else 1f
                scaleX = s
                scaleY = s
            }.pointerInput(photo, index, count) {
                detectDragGesturesAfterLongPress(
                    onDragStart = {
                        dragging = true
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    },
                    onDrag = { change, amount ->
                        change.consume()
                        dragX += amount.x
                    },
                    onDragEnd = {
                        val target = (index + (dragX / stepPx).roundToInt()).coerceIn(0, count - 1)
                        dragging = false
                        dragX = 0f
                        if (target != index) onMove(index, target)
                    },
                    onDragCancel = {
                        dragging = false
                        dragX = 0f
                    },
                )
            },
    ) {
        PlacePhoto(
            photo = photo,
            category = category,
            modifier =
                Modifier
                    .size(THUMB)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(role = Role.Button) { if (index > 0) onMove(index, 0) }
                    .semantics { contentDescription = description },
        )
        if (index == 0) LeadBadge(Modifier.align(Alignment.BottomStart))
        RemoveBadge(onClick = { onRemove(index) }, modifier = Modifier.align(Alignment.TopEnd))
    }
}

@Composable
private fun LeadBadge(modifier: Modifier) {
    Text(
        stringResource(R.string.edit_photo_lead),
        style = NyamTheme.type.tiny,
        color = NyamTheme.colors.accentInk,
        modifier =
            modifier
                .padding(3.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(NyamTheme.colors.accent)
                .padding(horizontal = 5.dp, vertical = 1.dp),
    )
}

/** 사진 위 X. 그림은 작지만 누르는 영역은 넉넉하게 둔다. */
@Composable
private fun RemoveBadge(
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val c = NyamTheme.colors
    // 그림은 20dp지만 누르는 영역은 48dp. 그림은 사진 오른쪽 위 모서리에 붙여 둔다.
    Box(
        modifier
            .size(Dimens.touch)
            .clickable(
                role = Role.Button,
                onClickLabel = stringResource(R.string.edit_photo_delete_cd),
                onClick = onClick,
            ).padding(4.dp),
        contentAlignment = Alignment.TopEnd,
    ) {
        Box(
            Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(c.ink)
                .border(1.5.dp, c.bg, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                NyamIcons.Close,
                contentDescription = stringResource(R.string.edit_photo_delete_cd),
                tint = c.bg,
                modifier = Modifier.size(11.dp),
            )
        }
    }
}

/** 점선 추가 칸. 누르면 앨범과 카메라 중 고른다. */
@Composable
private fun AddPhotoButton(onAdd: (PhotoSource) -> Unit) {
    val c = NyamTheme.colors
    var open by remember { mutableStateOf(false) }
    val label = stringResource(R.string.edit_photo_add_cd)
    Box {
        Box(
            Modifier
                .size(THUMB)
                .clip(RoundedCornerShape(16.dp))
                .background(c.glass)
                .border(1.5.dp, c.line2, RoundedCornerShape(16.dp))
                .clickable(role = Role.Button, onClickLabel = label) { open = true },
            contentAlignment = Alignment.Center,
        ) {
            Icon(NyamIcons.Camera, contentDescription = label, tint = c.ink2, modifier = Modifier.size(22.dp))
        }
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            shape = RoundedCornerShape(20.dp),
            containerColor = c.bg,
            tonalElevation = 0.dp,
            shadowElevation = 12.dp,
        ) {
            SourceItem(R.string.edit_photo_from_album, NyamIcons.Image) {
                open = false
                onAdd(PhotoSource.Album)
            }
            SourceItem(R.string.edit_photo_from_camera, NyamIcons.Camera) {
                open = false
                onAdd(PhotoSource.Camera)
            }
        }
    }
}

@Composable
private fun SourceItem(
    @StringRes label: Int,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    val c = NyamTheme.colors
    DropdownMenuItem(
        text = { Text(stringResource(label), style = NyamTheme.type.body, color = c.ink) },
        leadingIcon = { Icon(icon, null, tint = c.ink) },
        onClick = onClick,
        modifier = Modifier.heightIn(min = 48.dp),
    )
}
