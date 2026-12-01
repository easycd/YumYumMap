package com.easycd.nyamnyam.feature.list

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.easycd.nyamnyam.core.ui.theme.NyamTheme

/** 1단계 자리 표시. 3단계 이후에 실제 화면으로 바꾼다. */
@Composable
@Suppress("UNUSED_PARAMETER")
fun ListRoute(
    onOpenPlace: (com.easycd.nyamnyam.domain.model.PlaceId) -> Unit,
    onShare: () -> Unit,
    onSettings: () -> Unit,
    onSearch: () -> Unit,
    onAdd: () -> Unit,
) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(stringResource(R.string.list_title), style = NyamTheme.type.screenTitle, color = NyamTheme.colors.ink)
    }
}
