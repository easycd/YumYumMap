package com.easycd.nyamnyam.feature.list.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.easycd.nyamnyam.core.ui.category.label
import com.easycd.nyamnyam.core.ui.component.PillButton
import com.easycd.nyamnyam.core.ui.component.PillStyle
import com.easycd.nyamnyam.core.ui.component.PlatePlaceholder
import com.easycd.nyamnyam.core.ui.glass.GlassSurface
import com.easycd.nyamnyam.core.ui.theme.Dimens
import com.easycd.nyamnyam.core.ui.theme.NyamTheme
import com.easycd.nyamnyam.domain.model.Category
import com.easycd.nyamnyam.domain.model.PlaceFilter
import com.easycd.nyamnyam.feature.list.R

/** 저장한 곳이 없을 때: 안내 문구와 '첫 맛집 추가' 버튼만. */
@Composable
fun EmptyCard(
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    GlassSurface(modifier.fillMaxWidth(), shape = Dimens.sheetShape, role = null) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            PlatePlaceholder(Category.ETC, Modifier.size(84.dp).clip(CircleShape))
            Text(
                stringResource(R.string.list_empty_title),
                style = NyamTheme.type.bodyBold,
                color = NyamTheme.colors.ink,
                modifier = Modifier.padding(top = 8.dp),
            )
            Text(
                stringResource(R.string.list_empty_body),
                style = NyamTheme.type.caption,
                color = NyamTheme.colors.ink2,
            )
            PillButton(
                stringResource(R.string.list_empty_add),
                onAdd,
                modifier = Modifier.padding(top = 10.dp),
                height = 48.dp,
            )
        }
    }
}

/** 조건에 맞는 곳이 없을 때: 걸어 둔 지역과 종류를 알려 주고 '필터 지우기'. */
@Composable
fun NoResultCard(
    filter: PlaceFilter,
    onClear: () -> Unit,
) {
    val conditions = listOfNotNull(filter.region.label.ifBlank { null }, filter.category?.let { categoryText(it) })
    GlassSurface(Modifier.fillMaxWidth().padding(top = 8.dp), shape = Dimens.cardShape, role = null) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                stringResource(R.string.list_no_result_title),
                style = NyamTheme.type.bodyBold,
                color = NyamTheme.colors.ink,
            )
            Text(
                conditions.joinToString(" · "),
                style = NyamTheme.type.caption,
                color = NyamTheme.colors.ink2,
                textAlign = TextAlign.Center,
            )
            PillButton(
                stringResource(R.string.list_clear_filter),
                onClear,
                style = PillStyle.Ghost,
                height = 48.dp,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

@Composable
private fun categoryText(category: Category): String = category.label()
