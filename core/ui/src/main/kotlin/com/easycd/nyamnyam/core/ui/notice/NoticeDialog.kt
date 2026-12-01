package com.easycd.nyamnyam.core.ui.notice

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.easycd.nyamnyam.core.ui.R
import com.easycd.nyamnyam.core.ui.component.LocalToastState
import com.easycd.nyamnyam.core.ui.component.PillButton
import com.easycd.nyamnyam.core.ui.component.PillStyle
import com.easycd.nyamnyam.core.ui.component.ToastKind
import com.easycd.nyamnyam.core.ui.glass.GlassLevel
import com.easycd.nyamnyam.core.ui.glass.GlassSurface
import com.easycd.nyamnyam.core.ui.theme.Dimens
import com.easycd.nyamnyam.core.ui.theme.NyamTheme

/**
 * 안내 창 하나를 그린다. 모든 화면이 이것 하나를 쓰므로 창 모양이 같다.
 * 버튼이 둘이면 나란히, 하나나 셋이면 세로로 놓는다.
 * 예상하지 못한 오류([Notice.Error])는 창 대신 위에서 잠깐 뜨는 알림으로 알린다(기술서 9장).
 */
@Composable
fun NoticeDialog(
    notice: Notice,
    onAction: (NoticeAction) -> Unit,
) {
    if (notice == Notice.Error) return ProblemToast(onAction)
    val motion = NyamTheme.motion
    val pop = remember(notice) { Animatable(if (motion.reduced) 1f else .7f) }
    LaunchedEffect(notice) { pop.animateTo(1f, tween(motion.ms(400), easing = motion.spring)) }
    val title = stringResource(notice.title)
    Dialog(
        onDismissRequest = { onAction(NoticeAction.Dismiss) },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        GlassSurface(
            modifier =
                Modifier
                    .width(288.dp)
                    .graphicsLayer {
                        scaleX = pop.value
                        scaleY = pop.value
                        alpha = pop.value.coerceIn(0f, 1f)
                    }.semantics { paneTitle = title },
            shape = Dimens.dialogShape,
            level = GlassLevel.Strong,
            role = null,
        ) {
            Column(
                modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 22.dp, bottom = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    title,
                    style = NyamTheme.type.placeName,
                    color = NyamTheme.colors.ink,
                    textAlign = TextAlign.Center,
                )
                Text(
                    notice.body(),
                    style = NyamTheme.type.caption,
                    color = NyamTheme.colors.ink2,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 6.dp, bottom = 16.dp),
                )
                NoticeButtons(notice.buttons, onAction)
            }
        }
    }
}

@Composable
private fun NoticeButtons(
    buttons: List<NoticeButton>,
    onAction: (NoticeAction) -> Unit,
) {
    @Composable
    fun One(
        button: NoticeButton,
        modifier: Modifier,
    ) = PillButton(
        text = stringResource(button.label),
        onClick = { onAction(button.action) },
        style = if (button.primary) PillStyle.Accent else PillStyle.Quiet,
        modifier = modifier.height(48.dp),
    )
    if (buttons.size == 2) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            buttons.forEach { One(it, Modifier.weight(1f)) }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            buttons.forEach { One(it, Modifier.fillMaxWidth()) }
        }
    }
}

@Composable
private fun ProblemToast(onAction: (NoticeAction) -> Unit) {
    val toast = LocalToastState.current
    val text = stringResource(R.string.error_unknown)
    LaunchedEffect(Unit) {
        toast.show(text, ToastKind.Problem)
        onAction(NoticeAction.Dismiss)
    }
}
