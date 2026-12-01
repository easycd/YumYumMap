package com.easycd.nyamnyam.feature.share

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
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
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PillButton(
                text = stringResource(R.string.share_send_kakao),
                onClick = { viewModel.onEvent(ShareEvent.SendKakao) },
                icon = NyamIcons.Chat,
                enabled = state.canSend,
                modifier = Modifier.weight(1f),
            )
            PillButton(
                text = stringResource(R.string.share_copy),
                onClick = { viewModel.onEvent(ShareEvent.CopyText) },
                style = PillStyle.Ghost,
                icon = NyamIcons.Copy,
                enabled = state.canSend,
            )
        }
    }
    state.notice?.let { NoticeDialog(it) { action -> viewModel.onEvent(ShareEvent.NoticeAnswered(action)) } }
}
