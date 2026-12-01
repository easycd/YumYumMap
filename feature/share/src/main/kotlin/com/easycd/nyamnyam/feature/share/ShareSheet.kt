package com.easycd.nyamnyam.feature.share

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.easycd.nyamnyam.core.ui.component.BottomSheetOverlay
import com.easycd.nyamnyam.core.ui.component.GroupLabel
import com.easycd.nyamnyam.core.ui.component.LocalToastState
import com.easycd.nyamnyam.core.ui.component.PillButton
import com.easycd.nyamnyam.core.ui.component.PillStyle
import com.easycd.nyamnyam.core.ui.icon.NyamIcons
import com.easycd.nyamnyam.core.ui.notice.NoticeDialog
import com.easycd.nyamnyam.core.ui.theme.Dimens
import com.easycd.nyamnyam.core.ui.theme.NyamTheme
import com.easycd.nyamnyam.feature.share.component.FormatCards
import com.easycd.nyamnyam.feature.share.component.Preview
import com.easycd.nyamnyam.feature.share.component.RegionPicker

/** S05 보내기. 목록 위 보내기 버튼을 누르면 아래에서 올라온다. */
@Composable
fun ShareSheet(
    onDismiss: () -> Unit,
    viewModel: ShareViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val toast = LocalToastState.current
    val sent = stringResource(R.string.toast_share_sent)
    val copied = stringResource(R.string.toast_share_copied)
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            toast.show(if (effect == ShareEffect.Sent) sent else copied)
            onDismiss()
        }
    }
    BottomSheetOverlay(onDismiss) {
        Text(stringResource(R.string.share_title), style = NyamTheme.type.sheetTitle, color = NyamTheme.colors.ink)
        GroupLabel(stringResource(R.string.share_region))
        RegionPicker(state, viewModel::onEvent)
        GroupLabel(stringResource(R.string.share_format))
        FormatCards(state.format) { viewModel.onEvent(ShareEvent.FormatPicked(it)) }
        Preview(state, Modifier.padding(top = 12.dp, bottom = 14.dp))
        SendButtons(state, viewModel::onEvent)
    }
    state.notice?.let { NoticeDialog(it) { action -> viewModel.onEvent(ShareEvent.NoticeAnswered(action)) } }
}

/** 카카오톡으로 보내기와 글로 복사. 글자를 크게 키웠으면 잘리지 않게 위아래로 놓는다. */
@Composable
private fun SendButtons(
    state: ShareUiState,
    onEvent: (ShareEvent) -> Unit,
) {
    val kakao: @Composable (Modifier) -> Unit = { modifier ->
        PillButton(
            text = stringResource(R.string.share_send_kakao),
            onClick = { onEvent(ShareEvent.SendKakao) },
            icon = NyamIcons.Chat,
            enabled = state.canSend,
            modifier = modifier,
        )
    }
    val copy: @Composable (Modifier) -> Unit = { modifier ->
        PillButton(
            text = stringResource(R.string.share_copy),
            onClick = { onEvent(ShareEvent.CopyText) },
            style = PillStyle.Ghost,
            icon = NyamIcons.Copy,
            enabled = state.canSend,
            modifier = modifier,
        )
    }
    if (LocalDensity.current.fontScale > LARGE_FONT) {
        Column(verticalArrangement = Arrangement.spacedBy(Dimens.gap)) {
            kakao(Modifier.fillMaxWidth())
            copy(Modifier.fillMaxWidth())
        }
    } else {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Dimens.gap)) {
            kakao(Modifier.weight(1f))
            copy(Modifier)
        }
    }
}

/** 이보다 글자 배율이 크면 버튼을 위아래로 놓는다. */
private const val LARGE_FONT = 1.3f
