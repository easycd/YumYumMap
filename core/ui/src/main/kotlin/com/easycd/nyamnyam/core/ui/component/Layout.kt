package com.easycd.nyamnyam.core.ui.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.easycd.nyamnyam.core.ui.category.style
import com.easycd.nyamnyam.core.ui.theme.Dimens
import com.easycd.nyamnyam.core.ui.theme.NyamTheme
import com.easycd.nyamnyam.domain.model.Category

/**
 * 화면 전체를 쓰되 내용은 가운데 [Dimens.readableMax] 폭까지만 넓힌다.
 * 폰에서는 그대로 꽉 차고, 펼친 폴드에서 혼자 뜨는 화면(설정, 권한 안내 등)이 옆으로 늘어지지 않는다.
 */
fun Modifier.readableScreen(): Modifier = fillMaxSize().wrapContentWidth().widthIn(max = Dimens.readableMax)

/** 가운데 제목과 왼쪽 버튼이 있는 윗줄. 예: 맛집 추가, 설정, 개인정보 처리방침 */
@Composable
fun CenterTopBar(
    title: String,
    modifier: Modifier = Modifier,
    leading: @Composable () -> Unit,
) {
    Row(
        modifier.fillMaxWidth().heightIn(min = Dimens.touch),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading()
        Text(
            title,
            style = NyamTheme.type.barTitle,
            color = NyamTheme.colors.ink,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        Spacer(Modifier.size(Dimens.iconButton))
    }
}

/** 입력 칸 위의 이름표. 필수 칸은 오른쪽에 '필수'를 적는다. */
@Composable
fun FieldLabel(
    text: String,
    modifier: Modifier = Modifier,
    trailing: String? = null,
) {
    Row(
        modifier.fillMaxWidth().padding(start = 6.dp, end = 6.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text, style = NyamTheme.type.fieldLabel, color = NyamTheme.colors.ink2)
        if (trailing != null) Text(trailing, style = NyamTheme.type.caption, color = NyamTheme.colors.ink3)
    }
}

/** 시트와 설정의 작은 묶음 제목. */
@Composable
fun GroupLabel(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text,
        style = NyamTheme.type.fieldLabel,
        color = NyamTheme.colors.ink2,
        modifier = modifier.padding(start = 6.dp, end = 6.dp, top = 16.dp, bottom = 6.dp),
    )
}

/** 음식 종류 핀. 지도와 목록 줄에서 같은 그림을 쓴다. */
@Composable
fun CategoryPin(
    category: Category,
    modifier: Modifier = Modifier,
    width: Dp = 32.dp,
) {
    Box(modifier) {
        Image(
            painterResource(category.style().pin),
            contentDescription = null,
            modifier = Modifier.size(width = width, height = width * 38f / 32f),
        )
    }
}
