package com.easycd.nyamnyam.core.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.easycd.nyamnyam.core.ui.R
import com.easycd.nyamnyam.core.ui.icon.NyamIcons
import com.easycd.nyamnyam.core.ui.theme.Dimens
import com.easycd.nyamnyam.domain.model.RegionFilter

/**
 * 맨 왼쪽 돋보기(찾기)와 지역 칩. 목록과 지도가 같은 줄을 쓴다(화면설계서 S01-2, S04-1).
 * 칩은 맛집을 등록한 시·군·구만 나온다. 맨 앞은 '전체'.
 */
@Composable
fun RegionChips(
    chips: List<RegionFilter>,
    selected: RegionFilter,
    onPick: (RegionFilter) -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(end = 4.dp),
) {
    val all = listOf<RegionFilter>(RegionFilter.All) + chips
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Dimens.gap),
        contentPadding = contentPadding,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        item(key = "search") {
            GlassIconButton(NyamIcons.Search, stringResource(R.string.cd_search), onSearch, iconSize = 19.dp)
        }
        items(all, key = { it.label.ifEmpty { "all" } }) { region ->
            NyamChip(
                text = region.label.ifEmpty { stringResource(R.string.cat_all) },
                selected = region == selected,
                onClick = { onPick(region) },
            )
        }
    }
}
