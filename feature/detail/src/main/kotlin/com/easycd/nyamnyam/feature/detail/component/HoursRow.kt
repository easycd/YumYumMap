package com.easycd.nyamnyam.feature.detail.component

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.easycd.nyamnyam.core.ui.theme.NyamTheme
import com.easycd.nyamnyam.domain.model.OpeningHours
import com.easycd.nyamnyam.feature.detail.R

/**
 * 주소 아래 "운영시간 매일 11:00~21:00, 월 휴무". 적은 곳만 나온다.
 * 이름과 값을 한 글로 이어 써서, 큰 글씨에서도 이름이 꺾이지 않고 값이 다음 줄로 흐른다.
 */
@Composable
internal fun HoursRow(hours: OpeningHours) {
    val c = NyamTheme.colors
    val label = stringResource(R.string.detail_hours)
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = c.ink)) { append(label) }
            append("  ")
            append(hours.text)
        },
        style = NyamTheme.type.caption,
        color = c.ink2,
        modifier = Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 2.dp),
    )
}
