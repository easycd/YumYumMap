package com.easycd.nyamnyam.feature.search

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.easycd.nyamnyam.core.ui.component.PlainIconButton
import com.easycd.nyamnyam.core.ui.component.SegmentedControl
import com.easycd.nyamnyam.core.ui.component.TopDropOverlay
import com.easycd.nyamnyam.core.ui.icon.NyamIcons
import com.easycd.nyamnyam.core.ui.theme.NyamTheme
import com.easycd.nyamnyam.domain.model.PlaceId
import com.easycd.nyamnyam.feature.search.component.SearchField
import com.easycd.nyamnyam.feature.search.component.SearchResults

/** S08 찾기. 지역 칩 왼쪽 돋보기를 누르면 위에서 내려온다. */
@Composable
fun SearchPanel(
    onDismiss: () -> Unit,
    onOpenPlace: (PlaceId) -> Unit,
    viewModel: SearchViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val send: (SearchEvent) -> Unit = { if (viewModel.onEvent(it)) onDismiss() }
    TopDropOverlay(onDismiss) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SegmentedControl(
                options = SearchMode.entries,
                selected = state.mode,
                label = { stringResource(it.label()) },
                onSelect = { send(SearchEvent.ModePicked(it)) },
                modifier = Modifier.weight(1f),
            )
            PlainIconButton(
                NyamIcons.Close,
                stringResource(R.string.search_close_cd),
                onDismiss,
                tint = NyamTheme.colors.ink2,
            )
        }
        if (state.mode != SearchMode.CATEGORY) {
            SearchField(state.mode, state.query, { send(SearchEvent.QueryChanged(it)) }, Modifier.padding(top = 10.dp))
        }
        SearchResults(state, send, onOpenPlace, Modifier.padding(top = 6.dp))
    }
}

internal fun SearchMode.label(): Int =
    when (this) {
        SearchMode.REGION -> R.string.search_mode_region
        SearchMode.NAME -> R.string.search_mode_name
        SearchMode.CATEGORY -> R.string.search_mode_category
    }
