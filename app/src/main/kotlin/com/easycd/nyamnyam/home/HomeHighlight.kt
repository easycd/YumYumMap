package com.easycd.nyamnyam.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import com.easycd.nyamnyam.domain.model.PlaceId
import com.easycd.nyamnyam.feature.list.ListViewModel

/**
 * 방금 저장해서 목록에서 반짝일 맛집. 추가 화면이 홈의 화면 이동 기록에 id를 넣고,
 * 홈 안의 목록(폰, 펼친 폴드, 탁상 모드 어디든)이 이 값을 읽어 반짝인 뒤 비운다.
 */
class HomeHighlight(
    val id: PlaceId?,
    val used: () -> Unit,
)

val LocalHomeHighlight = staticCompositionLocalOf { HomeHighlight(null) {} }

/** 화면 이동 기록에 넣어 둔 반짝일 맛집을 읽는다. */
@Composable
fun NavBackStackEntry.homeHighlight(): HomeHighlight {
    val id by savedStateHandle.getStateFlow(ListViewModel.HIGHLIGHT_KEY, NO_HIGHLIGHT).collectAsStateWithLifecycle()
    return HomeHighlight(id.takeIf { it != NO_HIGHLIGHT }?.let(::PlaceId)) {
        savedStateHandle[ListViewModel.HIGHLIGHT_KEY] = NO_HIGHLIGHT
    }
}

private const val NO_HIGHLIGHT = 0L
