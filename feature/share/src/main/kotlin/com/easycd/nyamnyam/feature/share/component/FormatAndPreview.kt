package com.easycd.nyamnyam.feature.share.component

import androidx.annotation.StringRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.easycd.nyamnyam.core.ui.component.keepWords
import com.easycd.nyamnyam.core.ui.glass.GlassSurface
import com.easycd.nyamnyam.core.ui.icon.NyamIcons
import com.easycd.nyamnyam.core.ui.theme.NyamTheme
import com.easycd.nyamnyam.domain.model.ShareContent
import com.easycd.nyamnyam.domain.port.ShareIds
import com.easycd.nyamnyam.feature.share.R
import com.easycd.nyamnyam.feature.share.ShareUiState
import java.io.File

private data class FormatOption(
    val id: String,
    val icon: ImageVector,
    @StringRes val title: Int,
    @StringRes val hint: Int,
)

private val options =
    listOf(
        FormatOption(ShareIds.FORMAT_TEXT, NyamIcons.Text, R.string.share_format_text, R.string.share_format_text_hint),
        FormatOption(
            ShareIds.FORMAT_CARD_IMAGE,
            NyamIcons.Image,
            R.string.share_format_card,
            R.string.share_format_card_hint,
        ),
    )

/** 텍스트 목록과 카드 이미지 중 보낼 때마다 고른다. 고른 쪽은 테두리와 체크로 함께 표시한다. */
@Composable
fun FormatCards(
    selected: String,
    onPick: (String) -> Unit,
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { option ->
            FormatCard(option, option.id == selected, Modifier.weight(1f)) { onPick(option.id) }
        }
    }
}

@Composable
private fun FormatCard(
    option: FormatOption,
    on: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val c = NyamTheme.colors
    val check by animateFloatAsState(
        if (on) 1f else 0f,
        tween(NyamTheme.motion.ms(300), easing = NyamTheme.motion.spring),
        label = "check",
    )
    GlassSurface(
        modifier =
            modifier
                .then(if (on) Modifier.border(1.5.dp, c.accent, RoundedCornerShape(20.dp)) else Modifier)
                .semantics { selected = on },
        shape = RoundedCornerShape(20.dp),
        elevation = 4.dp,
        onClick = onClick,
        role = Role.RadioButton,
    ) {
        Column(Modifier.fillMaxWidth().padding(12.dp)) {
            Icon(option.icon, null, tint = if (on) c.accent else c.ink, modifier = Modifier.size(22.dp))
            Text(
                keepWords(stringResource(option.title)),
                style = NyamTheme.type.bodyBold,
                color = c.ink,
                modifier = Modifier.padding(top = 6.dp),
            )
            Text(keepWords(stringResource(option.hint)), style = NyamTheme.type.caption, color = c.ink2)
        }
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp)
                .size(22.dp)
                .graphicsLayer {
                    scaleX = check
                    scaleY = check
                }.clip(CircleShape)
                .background(c.accent),
            contentAlignment = Alignment.Center,
        ) {
            Icon(NyamIcons.Check, null, tint = c.accentInk, modifier = Modifier.size(13.dp))
        }
    }
}

/** 고른 지역과 모양대로 바로 바뀌는 미리보기. 보낼 때와 같은 결과를 쓴다. */
@Composable
fun Preview(
    state: ShareUiState,
    modifier: Modifier = Modifier,
) {
    val c = NyamTheme.colors
    val shape = RoundedCornerShape(topStart = 6.dp, topEnd = 20.dp, bottomEnd = 20.dp, bottomStart = 20.dp)
    Box(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(c.bg)
            .border(1.dp, c.line, shape)
            .padding(12.dp),
    ) {
        when (val p = state.preview) {
            null -> Text(stringResource(R.string.share_preview_empty), style = NyamTheme.type.caption, color = c.ink3)
            is ShareContent.Text ->
                Column {
                    Text(p.text, style = NyamTheme.type.caption, color = c.ink)
                    val rest = state.places.size - 2
                    if (rest >
                        0
                    ) {
                        Text(
                            stringResource(R.string.share_preview_more, rest),
                            style = NyamTheme.type.caption,
                            color = c.ink3,
                        )
                    }
                }
            is ShareContent.Image ->
                AsyncImage(
                    model = File(p.filePath),
                    contentDescription = null,
                    contentScale = ContentScale.FillWidth,
                    alignment = Alignment.TopCenter,
                    modifier = Modifier.fillMaxWidth().heightIn(max = 240.dp).clip(RoundedCornerShape(12.dp)),
                )
        }
    }
}
