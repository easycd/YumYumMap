package com.easycd.nyamnyam.feature.list.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.easycd.nyamnyam.core.ui.category.label
import com.easycd.nyamnyam.core.ui.component.AverageBadge
import com.easycd.nyamnyam.core.ui.component.PlacePhoto
import com.easycd.nyamnyam.core.ui.component.ratingLine
import com.easycd.nyamnyam.core.ui.glass.GlassSurface
import com.easycd.nyamnyam.core.ui.theme.Dimens
import com.easycd.nyamnyam.core.ui.theme.NyamTheme
import com.easycd.nyamnyam.core.ui.util.formatAverage
import com.easycd.nyamnyam.domain.model.Parking
import com.easycd.nyamnyam.domain.model.Place
import com.easycd.nyamnyam.feature.list.R
import kotlinx.coroutines.delay

/** 카드가 차례로 떠오를 때 이보다 뒤의 카드는 기다리지 않고 함께 나온다. */
private const val MAX_STAGGER = 12

/**
 * 맛집 카드: 사진, 이름, 종류, 지역, 주차, 별점 3개, 평균. 위에서부터 차례로 떠오른다.
 * [compact]이면(폭 340dp 미만) 별점 3개 줄을 숨기고 평균만 보여 준다.
 */
@Composable
fun PlaceCard(
    place: Place,
    order: Int,
    compact: Boolean,
    highlighted: Boolean,
    selected: Boolean,
    onHighlightShown: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = NyamTheme.colors
    val motion = NyamTheme.motion
    val enter = remember { Animatable(if (motion.reduced) 1f else 0f) }
    LaunchedEffect(Unit) {
        delay((order.coerceAtMost(MAX_STAGGER) * motion.cardStagger + 60).toLong())
        enter.animateTo(1f, tween(motion.ms(500), easing = motion.spring))
    }
    val glow = remember { Animatable(0f) }
    LaunchedEffect(highlighted) {
        if (!highlighted) return@LaunchedEffect
        delay(motion.ms(500).toLong())
        glow.snapTo(1f)
        glow.animateTo(0f, tween(motion.ms(500).coerceAtLeast(1)))
        onHighlightShown()
    }
    val description = cardDescription(place)
    GlassSurface(
        modifier =
            modifier
                .fillMaxWidth()
                .graphicsLayer {
                    alpha = enter.value.coerceIn(0f, 1f)
                    translationY = (1f - enter.value) * 20.dp.toPx()
                    val s = .96f + .04f * enter.value
                    scaleX = s
                    scaleY = s
                }.drawBehind {
                    if (glow.value > 0f) {
                        val spread = (1f - glow.value) * 14.dp.toPx()
                        drawRoundRect(
                            color = c.accent.copy(alpha = glow.value),
                            topLeft = Offset(-spread, -spread),
                            size = size.copy(width = size.width + spread * 2, height = size.height + spread * 2),
                            cornerRadius = CornerRadius(Dimens.cardRadius.toPx() + spread),
                            style = Stroke(3.dp.toPx()),
                        )
                    }
                }.then(if (selected) Modifier.border(2.dp, c.accent, Dimens.cardShape) else Modifier)
                .semantics { contentDescription = description },
        shape = Dimens.cardShape,
        onClick = onClick,
    ) {
        CardContent(place, compact)
    }
}

@Composable
private fun CardContent(
    place: Place,
    compact: Boolean,
) {
    Row(
        Modifier.padding(start = 10.dp, end = 14.dp, top = 10.dp, bottom = 10.dp).clearAndSetSemantics { },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PlacePhoto(
            photo = place.photos.firstOrNull(),
            category = place.category,
            modifier = Modifier.size(64.dp).clip(RoundedCornerShape(18.dp)),
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            NameRow(place, compact)
            RegionParkingLine(place)
            if (!compact) {
                Text(
                    ratingLine(place.rating),
                    style = NyamTheme.type.caption,
                    color = NyamTheme.colors.ink2,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        AverageBadge(place.rating)
    }
}

/** 가게 이름과 종류. 좁은 칸(큰 글씨, 플립)에서는 별점 줄 대신 이름을 두 줄까지 보여 준다. */
@Composable
private fun NameRow(
    place: Place,
    compact: Boolean,
) {
    val c = NyamTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            if (compact) keepWords(place.name) else place.name,
            style = NyamTheme.type.placeName.copy(lineBreak = LineBreak.Heading),
            color = c.ink,
            maxLines = if (compact) 2 else 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        Text(
            place.category.label(),
            style = NyamTheme.type.tiny,
            color = c.ink2,
            modifier =
                Modifier
                    .clip(
                        RoundedCornerShape(9.dp),
                    ).background(c.line)
                    .padding(horizontal = 7.dp, vertical = 1.dp),
        )
    }
}

@Composable
private fun RegionParkingLine(place: Place) {
    val c = NyamTheme.colors
    val parkingColor =
        when (place.parking) {
            Parking.AVAILABLE -> c.good
            Parking.UNAVAILABLE -> c.bad
            Parking.UNKNOWN -> c.ink2
        }
    val parking = place.parking.label()
    val region = place.region.sigunguLabel.ifBlank { place.address }
    Text(
        buildAnnotatedString {
            append(region)
            append(" · ")
            withStyle(
                NyamTheme.type.caption
                    .toSpanStyle()
                    .copy(color = parkingColor, fontWeight = FontWeight.Bold),
            ) {
                append(parking)
            }
        },
        style = NyamTheme.type.caption,
        color = c.ink2,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun cardDescription(place: Place): String =
    stringResource(
        R.string.list_card_cd,
        place.name,
        place.category.label(),
        place.region.sigunguLabel.ifBlank { place.address },
        place.parking.label(),
        formatAverage(place.rating.average),
    )

/**
 * 두 줄로 나눌 때 '성수 파/스타'처럼 낱말 가운데서 끊지 않도록, 낱말 안 글자 사이에 보이지 않는
 * 이음표(U+2060)를 넣는다. 띄어쓰기에서만 줄이 바뀐다. 한 낱말이 한 줄보다 길면 그때는 어쩔 수 없이 끊긴다.
 */
internal fun keepWords(text: String): String =
    text.split(' ').joinToString(" ") { word -> word.toList().joinToString(WORD_JOINER) }

private const val WORD_JOINER = "⁠"
