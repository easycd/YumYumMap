package com.easycd.nyamnyam.feature.edit

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.easycd.nyamnyam.core.ui.component.CenterTopBar
import com.easycd.nyamnyam.core.ui.component.GlassIconButton
import com.easycd.nyamnyam.core.ui.component.LocalToastState
import com.easycd.nyamnyam.core.ui.component.PillButton
import com.easycd.nyamnyam.core.ui.component.readableScreen
import com.easycd.nyamnyam.core.ui.icon.NyamIcons
import com.easycd.nyamnyam.core.ui.notice.NoticeDialog
import com.easycd.nyamnyam.core.ui.permission.PermissionRequester
import com.easycd.nyamnyam.core.ui.permission.rememberPermissionRequester
import com.easycd.nyamnyam.core.ui.theme.Dimens
import com.easycd.nyamnyam.domain.model.AppPermission
import com.easycd.nyamnyam.domain.model.Category
import com.easycd.nyamnyam.domain.model.GeoPoint
import com.easycd.nyamnyam.domain.model.PlaceId
import com.easycd.nyamnyam.domain.model.ResolvedAddress
import com.easycd.nyamnyam.feature.edit.component.EditForm
import com.easycd.nyamnyam.feature.edit.component.PhotoSection
import com.easycd.nyamnyam.feature.edit.component.PhotoSource
import com.easycd.nyamnyam.feature.edit.component.rememberPhotoPickers

/** 추가 화면이 ViewModel에게서 받은 일(권한 묻기, 화면 이동, 저장 알림)을 처리한다. */
@Composable
private fun EditEffects(
    viewModel: EditViewModel,
    requester: PermissionRequester,
    onClose: () -> Unit,
    onSaved: (PlaceId) -> Unit,
    onPickLocation: (Category, GeoPoint?) -> Unit,
) {
    val toast = LocalToastState.current
    val haptic = LocalHapticFeedback.current
    val savedMessage = stringResource(R.string.toast_saved)
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                EditEffect.RequestLocationPermission ->
                    requester.request(
                        AppPermission.LOCATION,
                    ) { viewModel.onEvent(EditEvent.LocationPermissionResult(it)) }
                is EditEffect.OpenPickLocation -> onPickLocation(effect.category, effect.location)
                EditEffect.Close -> onClose()
                is EditEffect.Saved -> {
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    toast.show(savedMessage)
                    onSaved(effect.id)
                }
            }
        }
    }
}

/** S02 추가·수정. 새로 추가할 때는 열리자마자 현재 위치 주소를 채운다. */
@Composable
fun EditRoute(
    onClose: () -> Unit,
    onSaved: (PlaceId) -> Unit,
    onPickLocation: (Category, GeoPoint?) -> Unit,
    /** 위치 정하기에서 막 돌아왔을 때 고른 자리. 한 번 넘기면 [onPickedLocationUsed]로 비운다. */
    pickedLocation: ResolvedAddress? = null,
    onPickedLocationUsed: () -> Unit = {},
    /** 플립을 반쯤 접어 세웠는가. 그러면 위에 사진, 아래에 입력 칸을 둔다. */
    tabletop: Boolean = false,
    viewModel: EditViewModel = hiltViewModel(),
) {
    LaunchedEffect(pickedLocation) {
        pickedLocation?.let {
            viewModel.onEvent(EditEvent.LocationPicked(it))
            onPickedLocationUsed()
        }
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val requester = rememberPermissionRequester()
    val pickers = rememberPhotoPickers(state.draft.photos.size) { viewModel.onEvent(EditEvent.PhotosPicked(it)) }
    EditEffects(viewModel, requester, onClose, onSaved, onPickLocation)
    BackHandler { viewModel.onEvent(EditEvent.CloseRequested) }
    val addPhoto: (PhotoSource) -> Unit = { source ->
        val permission = if (source == PhotoSource.Album) AppPermission.PHOTOS else AppPermission.CAMERA
        requester.request(permission) { granted ->
            if (!granted) {
                viewModel.onEvent(EditEvent.PermissionDenied(permission))
            } else if (source == PhotoSource.Album) {
                pickers.openAlbum()
            } else {
                pickers.openCamera()
            }
        }
    }
    if (tabletop) {
        TabletopEditScreen(state, viewModel::onEvent, addPhoto)
    } else {
        EditScreen(state, viewModel::onEvent, addPhoto)
    }
    state.notice?.let { notice -> NoticeDialog(notice) { viewModel.onEvent(EditEvent.NoticeAnswered(it)) } }
}

@Composable
fun EditScreen(
    state: EditUiState,
    onEvent: (EditEvent) -> Unit,
    onAddPhoto: (PhotoSource) -> Unit,
) {
    Column(
        Modifier
            .readableScreen()
            .statusBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = Dimens.screenPadding, vertical = 8.dp),
    ) {
        EditTopBar(state, onEvent)
        if (!state.loaded) return@Column
        EditForm(state, onEvent, onAddPhoto)
        SaveButton(state, onEvent)
    }
}

/**
 * 플립을 반쯤 접어 세웠을 때(화면설계서 '접는 폰'): 위쪽 반은 보는 곳이라 사진만,
 * 아래쪽 반은 누르는 곳이라 입력 칸과 저장 버튼을 둔다.
 */
@Composable
fun TabletopEditScreen(
    state: EditUiState,
    onEvent: (EditEvent) -> Unit,
    onAddPhoto: (PhotoSource) -> Unit,
) {
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        Column(Modifier.weight(1f).fillMaxWidth().padding(horizontal = Dimens.screenPadding)) {
            EditTopBar(state, onEvent)
            if (state.loaded) PhotoSection(state, onEvent, onAddPhoto)
        }
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.screenPadding),
        ) {
            if (!state.loaded) return@Column
            EditForm(state, onEvent, onAddPhoto, showPhotos = false)
            SaveButton(state, onEvent)
        }
    }
}

@Composable
private fun EditTopBar(
    state: EditUiState,
    onEvent: (EditEvent) -> Unit,
) {
    CenterTopBar(stringResource(if (state.isNew) R.string.edit_title_add else R.string.edit_title_edit)) {
        GlassIconButton(NyamIcons.Close, stringResource(R.string.edit_close_cd), { onEvent(EditEvent.CloseRequested) })
    }
}

@Composable
private fun SaveButton(
    state: EditUiState,
    onEvent: (EditEvent) -> Unit,
) {
    PillButton(
        text = stringResource(R.string.edit_save),
        onClick = { onEvent(EditEvent.SaveClicked) },
        enabled = !state.saving,
        modifier = Modifier.fillMaxWidth().padding(top = 22.dp, bottom = 24.dp),
    )
}
