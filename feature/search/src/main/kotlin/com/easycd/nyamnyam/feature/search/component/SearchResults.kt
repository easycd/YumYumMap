package com.easycd.nyamnyam.feature.search.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.easycd.nyamnyam.core.ui.category.label
import com.easycd.nyamnyam.core.ui.component.CategoryPin
import com.easycd.nyamnyam.core.ui.icon.NyamIcons
import com.easycd.nyamnyam.core.ui.theme.Dimens
import com.easycd.nyamnyam.core.ui.theme.NyamTheme
import com.easycd.nyamnyam.domain.model.PlaceId
import com.easycd.nyamnyam.domain.model.RegionFilter
import com.easycd.nyamnyam.feature.search.R
import com.easycd.nyamnyam.feature.search.SearchEvent
import com.easycd.nyamnyam.feature.search.SearchMode
import com.easycd.nyamnyam.feature.search.SearchUiState

/** 찾는 방법에 따라 지역 목록, 가게 이름 목록, 음식 종류 목록을 보여 준다. */
@Composable
fun SearchResults(
    state: SearchUiState,
    send: (SearchEvent) -> Unit,
    onOpenPlace: (PlaceId) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        when (state.mode) {
            SearchMode.REGION -> if (state.query.isBlank()) RegionLevels(state, send) else RegionMatches(state, send)
            SearchMode.NAME -> NameResults(state, onOpenPlace)
            SearchMode.CATEGORY -> CategoryResults(state, send)
        }
    }
}

@Composable
private fun PinIcon() = Icon(NyamIcons.Pin, null, tint = NyamTheme.colors.ink2, modifier = Modifier.size(16.dp))

@Composable
private fun ListIcon() = Icon(NyamIcons.List, null, tint = NyamTheme.colors.ink2, modifier = Modifier.size(16.dp))

/** 전체 > 시·도 > 시·군·구. 첫 줄은 지금 단계 전체. 동을 누르면 바로 그 동 맛집을 보여 준다. */
@Composable
private fun RegionLevels(
    state: SearchUiState,
    send: (SearchEvent) -> Unit,
) {
    Crumbs(state.path, send)
    val whole = state.levelNode
    val wholeText =
        whole?.let { stringResource(R.string.search_whole, state.path.joinToString(" ")) }
            ?: stringResource(R.string.search_all)
    ResultRow(0, wholeText, count(whole?.count ?: state.total), {
        send(
            SearchEvent.RegionChosen(
                whole?.filter ?: RegionFilter.All,
            ),
        )
    }) { ListIcon() }
    state.levelNodes.forEachIndexed { i, node ->
        val more = node.children.isNotEmpty() && state.path.size < 2
        ResultRow(
            i + 1,
            node.name,
            count(node.count),
            { send(SearchEvent.NodeClicked(node)) },
            more = more,
        ) { PinIcon() }
    }
}

@Composable
private fun RegionMatches(
    state: SearchUiState,
    send: (SearchEvent) -> Unit,
) {
    val matches = state.regionMatches
    if (matches.isEmpty()) return NoneText(stringResource(R.string.search_none_region, state.query.trim()))
    matches.forEachIndexed { i, node ->
        ResultRow(
            i,
            node.filter.label,
            count(node.count),
            { send(SearchEvent.RegionChosen(node.filter)) },
        ) { PinIcon() }
    }
}

/** 저장한 맛집을 가나다순으로. 누르면 바로 상세. */
@Composable
private fun NameResults(
    state: SearchUiState,
    onOpenPlace: (PlaceId) -> Unit,
) {
    if (state.names.isEmpty() &&
        state.query.isNotBlank()
    ) {
        return NoneText(stringResource(R.string.search_none_name, state.query.trim()))
    }
    state.names.forEachIndexed { i, place ->
        val area =
            listOf(
                place.region.sigungu
                    .split(" ")
                    .lastOrNull()
                    .orEmpty(),
                place.region.dong,
            ).filter {
                it.isNotBlank()
            }.joinToString(" ")
        ResultRow(i, place.name, stringResource(R.string.search_place_sub, place.category.label(), area), {
            onOpenPlace(place.id)
        }, more = true) {
            CategoryPin(place.category, width = 18.dp)
        }
    }
}

/** 맛집이 있는 종류만 맛집 수와 함께. 누르면 목록과 지도에 그 종류만 남는다. */
@Composable
private fun CategoryResults(
    state: SearchUiState,
    send: (SearchEvent) -> Unit,
) {
    ResultRow(0, stringResource(R.string.search_all_categories), count(state.total), {
        send(SearchEvent.CategoryChosen(null))
    }) { ListIcon() }
    state.categories.forEachIndexed { i, item ->
        ResultRow(
            i + 1,
            item.category.label(),
            count(item.count),
            { send(SearchEvent.CategoryChosen(item.category)) },
        ) {
            CategoryPin(item.category, width = 18.dp)
        }
    }
}

@Composable
private fun count(n: Int) = stringResource(R.string.search_count, n)

@Composable
private fun NoneText(text: String) {
    Text(
        text,
        style = NyamTheme.type.caption,
        color = NyamTheme.colors.ink2,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp),
    )
}

@Composable
private fun Crumbs(
    path: List<String>,
    send: (SearchEvent) -> Unit,
) {
    val c = NyamTheme.colors
    Row(Modifier.padding(start = 6.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Crumb(stringResource(R.string.search_crumb_root), path.isEmpty()) { send(SearchEvent.CrumbClicked(0)) }
        path.forEachIndexed { i, name ->
            Icon(NyamIcons.Next, null, tint = c.ink3, modifier = Modifier.size(12.dp))
            Crumb(name, i == path.lastIndex) { send(SearchEvent.CrumbClicked(i + 1)) }
        }
    }
}

@Composable
private fun Crumb(
    text: String,
    current: Boolean,
    onClick: () -> Unit,
) {
    Text(
        text,
        style = NyamTheme.type.fieldLabel,
        color = if (current) NyamTheme.colors.accent else NyamTheme.colors.ink2,
        modifier =
            Modifier
                .heightIn(min = Dimens.touch)
                .clip(RoundedCornerShape(8.dp))
                .clickable(role = Role.Button, onClick = onClick)
                .padding(8.dp),
    )
}
