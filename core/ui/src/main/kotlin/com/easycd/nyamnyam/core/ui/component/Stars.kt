package com.easycd.nyamnyam.core.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.easycd.nyamnyam.core.ui.R
import com.easycd.nyamnyam.core.ui.icon.NyamIcons
import com.easycd.nyamnyam.core.ui.theme.Dimens
import com.easycd.nyamnyam.core.ui.theme.NyamTheme
import com.easycd.nyamnyam.core.ui.util.formatAverage
import com.easycd.nyamnyam.domain.model.Rating
import kotlinx.coroutines.delay

/**
 * 별 다섯 개로 점수를 매기는 줄. 누른 별까지 하나씩 튀어 오르며 채워지고 짧게 진동한다.
 * 이미 매긴 점수의 별을 다시 누르면 점수를 지운다.
 */
@Composable
fun StarRatingInput(
    label: String,
    value: Int,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        (1..Rating.MAX).forEach { n ->
            val starLabel = stringResource(R.string.rating_star_cd, label, n)
            Box(
                Modifier
                    .size(Dimens.touch)
                    .selectable(n == value, role = Role.RadioButton) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onChange(if (value == n) 0 else n)
                    },
                contentAlignment = Alignment.Center,
            ) {
                PoppingStar(on = n <= value, order = n, size = 26.dp, contentDescription = starLabel)
            }
        }
    }
}

@Composable
private fun PoppingStar(
    on: Boolean,
    order: Int,
    size: Dp,
    contentDescription: String,
) {
    val c = NyamTheme.colors
    val motion = NyamTheme.motion
    val scale = remember { Animatable(1f) }
    LaunchedEffect(on) {
        if (on && !motion.reduced) {
            delay((order * motion.starStagger).toLong())
            scale.snapTo(.3f)
            scale.animateTo(
                1f,
                keyframes {
                    durationMillis = 450
                    1.35f at 270
                },
            )
        }
    }
    Icon(
        NyamIcons.Star,
        contentDescription = contentDescription,
        tint = if (on) c.star else c.line2,
        modifier =
            Modifier.size(size).graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            },
    )
}

/** 별 하나와 평균 점수. 예: ★ 4.3 */
@Composable
fun AverageBadge(
    rating: Rating,
    modifier: Modifier = Modifier,
    starSize: Dp = 15.dp,
) {
    val text = formatAverage(rating.average)
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Icon(
            NyamIcons.Star,
            contentDescription = null,
            tint = NyamTheme.colors.star,
            modifier = Modifier.size(starSize),
        )
        Text(
            text,
            style = NyamTheme.type.placeName,
            color = NyamTheme.colors.ink,
            modifier = Modifier,
        )
    }
}

/** "맛 5 · 청결 4 · 분위기 4". 안 매긴 별점은 –로 쓴다. */
@Composable
fun ratingLine(rating: Rating): String =
    stringResource(
        R.string.rating_line,
        scoreText(rating.taste),
        scoreText(rating.clean),
        scoreText(rating.mood),
    )

@Composable
fun scoreText(score: Int): String = if (score > 0) score.toString() else stringResource(R.string.rating_none)
