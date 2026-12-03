package com.easycd.nyamnyam.feature.edit.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.easycd.nyamnyam.core.ui.category.label
import com.easycd.nyamnyam.core.ui.category.shortLabelRes
import com.easycd.nyamnyam.core.ui.component.SegmentedControl
import com.easycd.nyamnyam.core.ui.component.StarRatingInput
import com.easycd.nyamnyam.core.ui.glass.GlassSurface
import com.easycd.nyamnyam.core.ui.theme.Dimens
import com.easycd.nyamnyam.core.ui.theme.NyamTheme
import com.easycd.nyamnyam.domain.model.Category
import com.easycd.nyamnyam.domain.model.Parking
import com.easycd.nyamnyam.domain.model.Rating
import com.easycd.nyamnyam.feature.edit.EditEvent
import com.easycd.nyamnyam.feature.edit.EditUiState
import com.easycd.nyamnyam.feature.edit.R
import com.easycd.nyamnyam.feature.edit.RatingKind
import com.easycd.nyamnyam.feature.edit.of
import com.easycd.nyamnyam.core.ui.R as UiR

/** 입력 칸들. 순서는 화면설계서 S02 그대로. */
@Composable
fun EditForm(
    state: EditUiState,
    onEvent: (EditEvent) -> Unit,
    onAddPhoto: (PhotoSource) -> Unit,
    /** 플립 탁상 모드에서는 사진을 위쪽 반에 따로 두므로 여기서는 뺀다. */
    showPhotos: Boolean = true,
) {
    NameField(state, onEvent)
    FormField(stringResource(R.string.edit_category)) {
        SegmentedControl(
            Category.entries,
            state.draft.category,
            { it.label() },
            { onEvent(EditEvent.CategoryPicked(it)) },
            perRow = CATEGORY_PER_ROW,
        )
    }
    AddressSection(state, onEvent)
    FormField(stringResource(R.string.edit_rating)) {
        RatingsBox(state.draft.rating) { kind, v -> onEvent(EditEvent.RatingChanged(kind, v)) }
    }
    if (showPhotos) PhotoSection(state, onEvent, onAddPhoto)
    FormField(stringResource(R.string.edit_parking)) {
        SegmentedControl(
            options = Parking.entries,
            selected = state.draft.parking,
            label = { stringResource(it.shortLabelRes()) },
            onSelect = { onEvent(EditEvent.ParkingPicked(it)) },
        )
    }
    FormField(stringResource(R.string.edit_hours)) {
        GlassTextField(
            value = state.draft.hours.text,
            onValueChange = { onEvent(EditEvent.HoursChanged(it)) },
            placeholder = stringResource(R.string.edit_hours_hint),
            label = stringResource(R.string.edit_hours),
        )
    }
    FormField(stringResource(R.string.edit_memo)) {
        GlassTextField(
            value = state.draft.memo,
            onValueChange = { onEvent(EditEvent.MemoChanged(it)) },
            placeholder = stringResource(R.string.edit_memo_hint),
            label = stringResource(R.string.edit_memo),
            singleLine = false,
            minHeight = 96.dp,
        )
    }
}

/** 가게 이름(필수). 비운 채 저장하면 칸이 흔들리고 "가게 이름을 적어 주세요". */
@Composable
private fun NameField(
    state: EditUiState,
    onEvent: (EditEvent) -> Unit,
) {
    val error = if (state.nameError) stringResource(R.string.edit_name_error) else null
    FormField(
        stringResource(R.string.edit_name),
        trailingLabel = stringResource(R.string.edit_required),
        error = error,
        shake = state.shake,
    ) {
        GlassTextField(
            value = state.draft.name,
            onValueChange = { onEvent(EditEvent.NameChanged(it)) },
            placeholder = stringResource(R.string.edit_name_hint),
            label = stringResource(R.string.edit_name),
            isError = state.nameError,
            errorText = error,
        )
    }
}

/** 주소(필수)와 그 아래 지역 칩. */
@Composable
private fun AddressSection(
    state: EditUiState,
    onEvent: (EditEvent) -> Unit,
) {
    val error = if (state.addressError) stringResource(R.string.edit_address_error) else null
    FormField(
        stringResource(R.string.edit_address),
        trailingLabel = stringResource(R.string.edit_required),
        error = error,
        shake = state.shake,
    ) {
        AddressField(
            address = state.draft.address,
            finding = state.finding,
            isError = state.addressError,
            onChange = { onEvent(EditEvent.AddressChanged(it)) },
            onPickOnMap = { onEvent(EditEvent.PickOnMapRequested) },
            onLocate = { onEvent(EditEvent.LocateRequested) },
        )
    }
    AddressHint(state.draft.region, state.finding)
}

/** 사진 최대 5장. */
@Composable
internal fun PhotoSection(
    state: EditUiState,
    onEvent: (EditEvent) -> Unit,
    onAddPhoto: (PhotoSource) -> Unit,
) {
    val photos = state.draft.photos
    FormField(
        stringResource(R.string.edit_photos),
        trailingLabel = stringResource(R.string.edit_photos_count, photos.size),
    ) {
        PhotoStrip(
            photos = photos,
            category = state.draft.category,
            onAdd = onAddPhoto,
            onRemove = { onEvent(EditEvent.PhotoRemoved(it)) },
            onMove = { from, to -> onEvent(EditEvent.PhotoMoved(from, to)) },
        )
    }
}

private val ratingRows =
    listOf(
        RatingKind.TASTE to UiR.string.rating_taste,
        RatingKind.CLEAN to UiR.string.rating_clean,
        RatingKind.MOOD to UiR.string.rating_mood,
    )

/** 맛, 청결, 분위기를 각각 5점 만점으로. 안 매겨도 저장된다. */
@Composable
private fun RatingsBox(
    rating: Rating,
    onChange: (RatingKind, Int) -> Unit,
) {
    GlassSurface(Modifier.fillMaxWidth(), shape = Dimens.fieldShape, elevation = 4.dp, role = null) {
        Column(Modifier.padding(start = 14.dp, end = 6.dp)) {
            ratingRows.forEachIndexed { i, (kind, labelRes) ->
                if (i > 0) HorizontalDivider(color = NyamTheme.colors.line)
                val label = stringResource(labelRes)
                // 이름 옆에 별 다섯 개가 안 들어가면(큰 글씨, 플립) 별을 다음 줄로 내린다. 이름이 한 글자씩 꺾이지 않게.
                FlowRow(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(label, style = NyamTheme.type.bodyBold, color = NyamTheme.colors.ink)
                    StarRatingInput(label, rating.of(kind), { onChange(kind, it) })
                }
            }
        }
    }
}

/** 여섯 칸을 세 개씩 두 줄로: 한식·양식·중식 / 카페·관광지·기타. */
private const val CATEGORY_PER_ROW = 3
