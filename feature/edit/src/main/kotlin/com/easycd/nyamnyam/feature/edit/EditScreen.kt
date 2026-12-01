package com.easycd.nyamnyam.feature.edit

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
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
import com.easycd.nyamnyam.core.ui.permission.rememberPermissionRequester
import com.easycd.nyamnyam.core.ui.theme.Dimens
import com.easycd.nyamnyam.domain.model.AppPermission
import com.easycd.nyamnyam.domain.model.Category
import com.easycd.nyamnyam.domain.model.GeoPoint
import com.easycd.nyamnyam.domain.model.PlaceId
import com.easycd.nyamnyam.domain.model.ResolvedAddress
import com.easycd.nyamnyam.feature.edit.component.EditForm
import com.easycd.nyamnyam.feature.edit.component.PhotoSource
import com.easycd.nyamnyam.feature.edit.component.rememberPhotoPickers

/** S02 추가·수정. 새로 추가할 때는 열리자마자 현재 위치 주소를 채운다. */
@Composable
fun EditRoute(
    onClose: () -> Unit,
    onSaved: (PlaceId) -> Unit,
    onPickLocation: (Category, GeoPoint?) -> Unit,
    /** 위치 정하기에서 막 돌아왔을 때 고른 자리. 한 번 넘기면 [onPickedLocationUsed]로 비운다. */
    pickedLocation: ResolvedAddress? = null,
    onPickedLocationUsed: () -> Unit = {},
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
    val toast = LocalToastState.current
    val haptic = LocalHapticFeedback.current
    val savedMessage = stringResource(R.string.toast_saved)
    val pickers = rememberPhotoPickers(state.draft.photos.size) { viewModel.onEvent(EditEvent.PhotosPicked(it)) }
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
    EditScreen(state, viewModel::onEvent, addPhoto)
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
        CenterTopBar(stringResource(if (state.isNew) R.string.edit_title_add else R.string.edit_title_edit)) {
            GlassIconButton(
                NyamIcons.Close,
                stringResource(R.string.edit_close_cd),
                { onEvent(EditEvent.CloseRequested) },
            )
        }
        if (!state.loaded) return@Column
        EditForm(state, onEvent, onAddPhoto)
        PillButton(
            text = stringResource(R.string.edit_save),
            onClick = { onEvent(EditEvent.SaveClicked) },
            enabled = !state.saving,
            modifier = Modifier.fillMaxWidth().padding(top = 22.dp, bottom = 24.dp),
        )
    }
}
