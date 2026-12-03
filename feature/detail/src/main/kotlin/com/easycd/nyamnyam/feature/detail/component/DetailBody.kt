package com.easycd.nyamnyam.feature.detail.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.easycd.nyamnyam.core.ui.category.label
import com.easycd.nyamnyam.core.ui.component.LocalToastState
import com.easycd.nyamnyam.core.ui.component.PillButton
import com.easycd.nyamnyam.core.ui.component.PlainIconButton
import com.easycd.nyamnyam.core.ui.component.scoreText
import com.easycd.nyamnyam.core.ui.glass.GlassLevel
import com.easycd.nyamnyam.core.ui.glass.GlassSurface
import com.easycd.nyamnyam.core.ui.icon.NyamIcons
import com.easycd.nyamnyam.core.ui.theme.Dimens
import com.easycd.nyamnyam.core.ui.theme.NyamTheme
import com.easycd.nyamnyam.core.ui.util.formatAverage
import com.easycd.nyamnyam.core.ui.util.formatDate
import com.easycd.nyamnyam.domain.model.Parking
import com.easycd.nyamnyam.domain.model.Place
import com.easycd.nyamnyam.domain.model.Rating
import com.easycd.nyamnyam.feature.detail.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.easycd.nyamnyam.core.ui.R as UiR

/** 사진 아래 유리 판: 이름, 주소와 복사, 종류·지역·주차, 평균과 별점 막대, 메모, 네이버 버튼, 저장한 날. */
@Composable
fun DetailBody(
    place: Place,
    onNaver: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = NyamTheme.colors
    GlassSurface(modifier, shape = RoundedCornerShape(Dimens.heroRadius), level = GlassLevel.Strong, role = null) {
        Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 20.dp)) {
            Text(
                place.name,
                style = NyamTheme.type.sheetTitle,
                color = c.ink,
                modifier = Modifier.semantics { heading() },
            )
            AddressRow(place.address)
            if (!place.hours.isBlank) HoursRow(place.hours)
            Tags(place)
            ScoreBlock(place.rating)
            if (place.memo.isNotBlank()) Memo(place.memo)
            PillButton(
                stringResource(R.string.detail_naver),
                onNaver,
                icon = NyamIcons.Search,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                stringResource(R.string.detail_saved_on, formatDate(place.createdAt)),
                style = NyamTheme.type.caption,
                color = c.ink3,
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** 메모는 별점 아래에 옅은 바탕으로. */
@Composable
private fun Memo(memo: String) {
    val c = NyamTheme.colors
    Text(
        memo,
        style = NyamTheme.type.body,
        color = c.ink,
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(c.line)
                .padding(14.dp),
    )
}

/** 주소 옆 복사 버튼. 누르면 잠깐 체크로 바뀌고 "주소를 복사했어요" 알림이 뜬다. */
@Composable
private fun AddressRow(address: String) {
    val c = NyamTheme.colors
    val clipboard = LocalClipboard.current
    val toast = LocalToastState.current
    val scope = rememberCoroutineScope()
    val copied = stringResource(UiR.string.toast_address_copied)
    var done by remember { mutableStateOf(false) }
    LaunchedEffect(done) {
        if (done) {
            delay(1_600)
            done = false
        }
    }
    Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(NyamIcons.Pin, contentDescription = null, tint = c.ink2, modifier = Modifier.size(16.dp))
        Text(
            address,
            style = NyamTheme.type.caption,
            color = c.ink2,
            modifier = Modifier.weight(1f).padding(start = 4.dp),
        )
        PlainIconButton(
            icon = if (done) NyamIcons.Check else NyamIcons.Copy,
            contentDescription = stringResource(UiR.string.cd_copy_address),
            onClick = {
                scope.launch {
                    clipboard.setClipEntry(
                        ClipEntry(android.content.ClipData.newPlainText(address, address)),
                    )
                }
                done = true
                toast.show(copied)
            },
            tint = if (done) c.good else c.ink,
            iconSize = 18.dp,
        )
    }
}

@Composable
private fun Tags(place: Place) {
    val c = NyamTheme.colors
    val parkingColor =
        when (place.parking) {
            Parking.AVAILABLE -> c.good
            Parking.UNAVAILABLE -> c.bad
            Parking.UNKNOWN -> c.ink
        }
    // 큰 글씨나 좁은 화면에서 한 줄에 안 들어가면 다음 줄로 내린다(주차 정보가 화면 밖으로 밀리지 않게).
    FlowRow(
        Modifier.padding(top = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Tag(place.category.label(), c.ink)
        if (place.region.fullLabel.isNotBlank()) Tag(place.region.fullLabel, c.ink)
        Tag(place.parking.label(), parkingColor)
    }
}

@Composable
private fun Tag(
    text: String,
    color: androidx.compose.ui.graphics.Color,
) {
    Text(
        text,
        style = NyamTheme.type.fieldLabel,
        color = color,
        maxLines = 1,
        modifier =
            Modifier
                .clip(
                    RoundedCornerShape(14.dp),
                ).background(NyamTheme.colors.line)
                .padding(horizontal = 10.dp, vertical = 5.dp),
    )
}

/** 큰 평균과 별점 막대 셋. 막대는 화면이 열릴 때 차오른다. */
@Composable
private fun ScoreBlock(rating: Rating) {
    val c = NyamTheme.colors
    Row(
        Modifier.fillMaxWidth().padding(vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(formatAverage(rating.average), style = NyamTheme.type.bigNumber, color = c.ink)
            Text(stringResource(R.string.detail_average), style = NyamTheme.type.tiny, color = c.ink2)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ScoreBar(stringResource(UiR.string.rating_taste), rating.taste)
            ScoreBar(stringResource(UiR.string.rating_clean), rating.clean)
            ScoreBar(stringResource(UiR.string.rating_mood), rating.mood)
        }
    }
}

@Composable
private fun ScoreBar(
    label: String,
    score: Int,
) {
    val c = NyamTheme.colors
    val motion = NyamTheme.motion
    val fill = remember { Animatable(if (motion.reduced) score / 5f else 0f) }
    LaunchedEffect(score) {
        delay(motion.ms(200).toLong())
        fill.animateTo(score / 5f, tween(motion.ms(500), easing = motion.ease))
    }
    // 이름 칸과 점수 칸은 글자 크기를 따라 넓어진다. 고정 dp면 큰 글씨에서 '분/위/기'처럼 한 글자씩 꺾인다.
    val density = LocalDensity.current
    // 글자 크기를 먼저 dp로 바꾼 뒤 곱한다. Android 14부터는 큰 sp일수록 덜 커지므로(비선형) sp끼리 곱하면 모자란다.
    val labelWidth =
        with(density) {
            NyamTheme.type.fieldLabel.fontSize
                .toDp()
        } * LABEL_EMS
    val scoreWidth = with(density) { SCORE_WIDTH.toDp() }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            label,
            style = NyamTheme.type.fieldLabel,
            color = c.ink,
            maxLines = 1,
            modifier = Modifier.width(labelWidth),
        )
        Box(
            Modifier
                .weight(1f)
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(c.line),
        ) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fill.value)
                    .clip(RoundedCornerShape(4.dp))
                    .background(c.star),
            )
        }
        Text(scoreText(score), style = NyamTheme.type.fieldLabel, color = c.ink, modifier = Modifier.width(scoreWidth))
    }
}

/** 별점 막대 앞 이름 칸의 폭: 가장 긴 이름('분위기', 세 글자)이 들어가는 글자 수. 글자 크기를 따른다. */
private const val LABEL_EMS = 3.4f

/** 뒤 점수 칸의 폭. 글자 크기 설정을 따르도록 sp로 둔다. */
private val SCORE_WIDTH = 14.sp
