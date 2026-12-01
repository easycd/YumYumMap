package com.easycd.nyamnyam.feature.detail

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.easycd.nyamnyam.core.ui.component.LocalToastState
import com.easycd.nyamnyam.core.ui.notice.NoticeDialog
import com.easycd.nyamnyam.domain.model.Place
import com.easycd.nyamnyam.domain.model.PlaceId
import com.easycd.nyamnyam.feature.detail.component.DetailBody
import com.easycd.nyamnyam.feature.detail.component.DetailHero
import com.easycd.nyamnyam.feature.detail.component.PhotoViewer

/** S03 상세. 맛집 하나의 기록을 보고, 네이버로 넘어가 가게 정보를 확인한다. */
@Composable
fun DetailRoute(
    onBack: () -> Unit,
    onEdit: (PlaceId) -> Unit,
    onDeleted: () -> Unit,
    viewModel: DetailViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val toast = LocalToastState.current
    val haptic = LocalHapticFeedback.current
    val deletedMessage = stringResource(R.string.toast_deleted)
    LaunchedEffect(viewModel) {
        viewModel.effects.collect {
            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
            toast.show(deletedMessage)
            onDeleted()
        }
    }
    val place = state.place
    if (place != null) {
        DetailScreen(
            place = place,
            onBack = onBack,
            onEdit = { onEdit(place.id) },
            onEvent = viewModel::onEvent,
        )
    }
    state.notice?.let { NoticeDialog(it) { action -> viewModel.onEvent(DetailEvent.NoticeAnswered(action)) } }
}

@Composable
fun DetailScreen(
    place: Place,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onEvent: (DetailEvent) -> Unit,
) {
    var page by rememberSaveable(place.id.value) { mutableStateOf(0) }
    var viewing by rememberSaveable { mutableStateOf(false) }
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(bottom = 30.dp),
        ) {
            DetailHero(
                place = place,
                page = page,
                onPageChange = { page = it },
                onOpenViewer = { viewing = true },
                onBack = onBack,
                onEdit = onEdit,
                onDelete = { onEvent(DetailEvent.DeleteClicked) },
            )
            DetailBody(
                place = place,
                onNaver = { onEvent(DetailEvent.NaverSearchClicked) },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp).offset(y = (-28).dp),
            )
        }
        if (viewing && place.photos.isNotEmpty()) {
            PhotoViewer(place.photos, place.category, page, onPageChange = { page = it }, onClose = { viewing = false })
        }
    }
}
