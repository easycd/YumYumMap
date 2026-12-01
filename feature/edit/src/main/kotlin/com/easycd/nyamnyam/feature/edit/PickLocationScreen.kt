package com.easycd.nyamnyam.feature.edit

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.easycd.nyamnyam.core.ui.theme.NyamTheme
import com.easycd.nyamnyam.domain.model.ResolvedAddress

/** 1단계 자리 표시. 4단계에서 지도로 바꾼다. */
@Composable
@Suppress("UNUSED_PARAMETER")
fun PickLocationRoute(
    onBack: () -> Unit,
    onPicked: (ResolvedAddress) -> Unit,
) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(stringResource(R.string.edit_title_add), style = NyamTheme.type.screenTitle, color = NyamTheme.colors.ink)
    }
}
