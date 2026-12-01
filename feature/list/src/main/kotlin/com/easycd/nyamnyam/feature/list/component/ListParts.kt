package com.easycd.nyamnyam.feature.list.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.easycd.nyamnyam.core.ui.category.label
import com.easycd.nyamnyam.core.ui.component.GlassIconButton
import com.easycd.nyamnyam.core.ui.component.NyamChip
import com.easycd.nyamnyam.core.ui.component.SegmentedControl
import com.easycd.nyamnyam.core.ui.component.pressScale
import com.easycd.nyamnyam.core.ui.icon.NyamIcons
import com.easycd.nyamnyam.core.ui.theme.Dimens
import com.easycd.nyamnyam.core.ui.theme.NyamTheme
import com.easycd.nyamnyam.domain.model.Category
import com.easycd.nyamnyam.domain.model.PlaceSort
import com.easycd.nyamnyam.domain.model.RegionFilter
import com.easycd.nyamnyam.feature.list.ListEvent
import com.easycd.nyamnyam.feature.list.R
import com.easycd.nyamnyam.core.ui.R as UiR

/** 제목 "맛집"과 지금 보이는 맛집 수, 오른쪽에 보내기와 설정. */
@Composable
fun ListHeader(
    count: Int,
    hasAnyPlace: Boolean,
    onShare: () -> Unit,
    onSettings: () -> Unit,
) {
    val c = NyamTheme.colors
    Row(
        Modifier.fillMaxWidth().heightIn(min = Dimens.touch).padding(bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            Modifier.weight(1f).semantics(mergeDescendants = true) { heading() },
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(stringResource(R.string.list_title), style = NyamTheme.type.screenTitle, color = c.ink)
            if (hasAnyPlace) {
                Text(
                    count.toString(),
                    style = NyamTheme.type.bodyBold,
                    color = c.ink3,
                    modifier = Modifier.padding(start = 6.dp, bottom = 4.dp),
                )
            }
        }
        if (hasAnyPlace) GlassIconButton(NyamIcons.Share, stringResource(R.string.list_share_cd), onShare)
        GlassIconButton(NyamIcons.Sliders, stringResource(R.string.list_settings_cd), onSettings)
    }
}

/** 맨 왼쪽 돋보기(찾기)와 지역 칩. 칩은 맛집을 등록한 시·군·구만 나온다. */
@Composable
fun RegionChipRow(
    chips: List<RegionFilter>,
    selected: RegionFilter,
    onEvent: (ListEvent) -> Unit,
    onSearch: () -> Unit,
) {
    val all = listOf<RegionFilter>(RegionFilter.All) + chips
    LazyRow(
        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        contentPadding = PaddingValues(end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        item(key = "search") {
            GlassIconButton(NyamIcons.Search, stringResource(R.string.list_search_cd), onSearch, iconSize = 19.dp)
        }
        items(all, key = { it.label.ifEmpty { "all" } }) { region ->
            NyamChip(
                text = region.label.ifEmpty { stringResource(R.string.list_region_all) },
                selected = region == selected,
                onClick = { onEvent(ListEvent.RegionPicked(region)) },
            )
        }
    }
}

/** 전체, 한식, 양식, 중식, 기타. 지역과 함께 걸 수 있다. */
@Composable
fun CategoryBar(
    options: List<Category?>,
    selected: Category?,
    onEvent: (ListEvent) -> Unit,
) {
    SegmentedControl(
        options = options,
        selected = selected,
        label = { it?.label() ?: stringResource(UiR.string.cat_all) },
        onSelect = { onEvent(ListEvent.CategoryPicked(it)) },
    )
}

/** 누를 때마다 최신순과 평균 높은 순이 바뀐다. */
@Composable
fun SortRow(
    sort: PlaceSort,
    onEvent: (ListEvent) -> Unit,
) {
    val c = NyamTheme.colors
    val label =
        stringResource(
            when (sort) {
                PlaceSort.NEWEST -> R.string.list_sort_newest
                PlaceSort.TOP_RATED -> R.string.list_sort_top_rated
            },
        )
    val interaction = remember { MutableInteractionSource() }
    Box(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 2.dp), contentAlignment = Alignment.CenterEnd) {
        Row(
            Modifier
                .heightIn(min = Dimens.touch)
                .pressScale(interaction)
                .clip(Dimens.pill)
                .clickable(
                    interaction,
                    null,
                    role = Role.Button,
                    onClickLabel = stringResource(R.string.list_sort_cd, label),
                ) {
                    onEvent(ListEvent.SortToggled)
                }.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(label, style = NyamTheme.type.fieldLabel, color = c.ink2)
            Icon(NyamIcons.Swap, contentDescription = null, tint = c.ink2, modifier = Modifier.size(16.dp))
        }
    }
}
