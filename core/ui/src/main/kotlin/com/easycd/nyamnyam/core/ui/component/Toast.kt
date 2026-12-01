package com.easycd.nyamnyam.core.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.easycd.nyamnyam.core.ui.glass.GlassLevel
import com.easycd.nyamnyam.core.ui.glass.GlassSurface
import com.easycd.nyamnyam.core.ui.icon.NyamIcons
import com.easycd.nyamnyam.core.ui.theme.Dimens
import com.easycd.nyamnyam.core.ui.theme.NyamTheme
import kotlinx.coroutines.delay

/** 알림의 모양. 완료는 초록 체크, 문제는 빨간 느낌표. */
enum class ToastKind { Done, Problem }

/** 위에서 내려왔다 3초 뒤 사라지는 알림. 예: 저장했어요, 문제가 생겼어요 */
@Stable
class ToastState {
    var message by mutableStateOf<String?>(null)
        private set
    var kind by mutableStateOf(ToastKind.Done)
        private set
    private var serial by mutableStateOf(0)

    fun show(
        text: String,
        kind: ToastKind = ToastKind.Done,
    ) {
        message = text
        this.kind = kind
        serial++
    }

    internal val key: Int get() = serial

    internal fun hide() {
        message = null
    }
}

val LocalToastState = staticCompositionLocalOf { ToastState() }

/** 화면 맨 위에 알림을 띄우는 자리. app이 한 번 놓는다. */
@Composable
fun ToastHost(
    state: ToastState,
    modifier: Modifier = Modifier,
) {
    val motion = NyamTheme.motion
    var shown by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(state.key) {
        val text = state.message ?: return@LaunchedEffect
        shown = text
        delay(motion.toastHold)
        state.hide()
    }
    Box(modifier.fillMaxWidth().statusBarsPadding().padding(top = 8.dp), contentAlignment = Alignment.TopCenter) {
        AnimatedVisibility(
            visible = state.message != null,
            enter = slideInVertically(tween(motion.ms(500), easing = motion.spring)) { -it * 2 },
            exit = slideOutVertically(tween(motion.ms(300))) { -it * 2 } + fadeOut(tween(motion.ms(300))),
        ) {
            GlassSurface(shape = Dimens.pill, level = GlassLevel.Strong, role = null) {
                Row(
                    Modifier
                        .padding(horizontal = 16.dp, vertical = 11.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val problem = state.kind == ToastKind.Problem
                    Icon(
                        if (problem) NyamIcons.Alert else NyamIcons.Check,
                        contentDescription = null,
                        tint = if (problem) NyamTheme.colors.bad else NyamTheme.colors.good,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(shown.orEmpty(), style = NyamTheme.type.label, color = NyamTheme.colors.ink)
                }
            }
        }
    }
}
