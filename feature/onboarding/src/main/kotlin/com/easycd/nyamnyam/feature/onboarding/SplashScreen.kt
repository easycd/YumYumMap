package com.easycd.nyamnyam.feature.onboarding

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.easycd.nyamnyam.core.ui.theme.NyamTheme
import kotlinx.coroutines.delay
import com.easycd.nyamnyam.core.ui.R as UiR

/** S00 시작 화면: 가운데 앱 아이콘이 튕기며 나타나고, 조금 늦게 아래쪽에 앱 이름이 떠오른다. */
@Composable
fun SplashRoute(
    onFinished: (SplashNext) -> Unit,
    viewModel: SplashViewModel = hiltViewModel(),
) {
    val next by viewModel.next.collectAsStateWithLifecycle()
    LaunchedEffect(next) { next?.let(onFinished) }
    SplashScreen()
}

@Composable
fun SplashScreen() {
    val motion = NyamTheme.motion
    val icon = remember { Animatable(if (motion.reduced) 1f else .55f) }
    val name = remember { Animatable(if (motion.reduced) 1f else 0f) }
    LaunchedEffect(Unit) {
        icon.animateTo(1f, tween(motion.ms(500), easing = motion.spring))
    }
    LaunchedEffect(Unit) {
        delay(motion.ms(350).toLong())
        name.animateTo(1f, tween(motion.ms(500), easing = motion.ease))
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Image(
            painter = painterResource(R.drawable.splash_icon),
            contentDescription = null,
            modifier =
                Modifier
                    .size(108.dp)
                    .graphicsLayer {
                        scaleX = icon.value
                        scaleY = icon.value
                        alpha = icon.value.coerceIn(0f, 1f)
                    }.shadow(14.dp, RoundedCornerShape(26.dp), ambientColor = NyamTheme.colors.glassShadow)
                    .clip(RoundedCornerShape(26.dp)),
        )
        Text(
            stringResource(UiR.string.app_name_label),
            style = NyamTheme.type.display,
            color = NyamTheme.colors.ink,
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 72.dp)
                    .graphicsLayer {
                        alpha = name.value
                        translationY = (1f - name.value) * 12.dp.toPx()
                    },
        )
    }
}
