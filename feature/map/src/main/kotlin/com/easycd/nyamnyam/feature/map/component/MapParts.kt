package com.easycd.nyamnyam.feature.map.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.easycd.nyamnyam.core.ui.category.label
import com.easycd.nyamnyam.core.ui.glass.GlassSurface
import com.easycd.nyamnyam.core.ui.icon.NyamIcons
import com.easycd.nyamnyam.core.ui.theme.Dimens
import com.easycd.nyamnyam.core.ui.theme.NyamTheme
import com.easycd.nyamnyam.domain.model.Category
import com.easycd.nyamnyam.feature.map.R
import com.easycd.nyamnyam.core.ui.R as UiR

/** 음식 종류를 골라 두면 칩 아래에 '한식만 보는 중'이 뜨고, 누르면 풀린다. */
@Composable
fun CategoryOnlyChip(
    category: Category,
    onClear: () -> Unit,
) {
    val label = category.label()
    GlassSurface(
        modifier = Modifier.padding(top = 8.dp),
        shape = Dimens.pill,
        elevation = 4.dp,
        onClick = onClear,
        onClickLabel = stringResource(R.string.map_only_category_cd, label),
    ) {
        Row(
            Modifier.heightIn(min = Dimens.touch).padding(start = 14.dp, end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                stringResource(R.string.map_only_category, label),
                style = NyamTheme.type.label,
                color = NyamTheme.colors.ink,
            )
            Icon(NyamIcons.Close, null, tint = NyamTheme.colors.ink, modifier = Modifier.size(14.dp))
        }
    }
}

/** 네이버 지도 키가 없을 때 지도 자리. 개발 중에만 보인다. */
@Composable
fun MapUnavailable(modifier: Modifier = Modifier) {
    Box(modifier.background(NyamTheme.colors.mapLand), contentAlignment = Alignment.Center) {
        Text(
            stringResource(UiR.string.map_key_missing),
            style = NyamTheme.type.body,
            color = NyamTheme.colors.ink2,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(32.dp),
        )
    }
}
