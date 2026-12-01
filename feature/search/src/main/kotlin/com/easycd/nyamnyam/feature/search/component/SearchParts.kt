package com.easycd.nyamnyam.feature.search.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.easycd.nyamnyam.core.ui.glass.GlassSurface
import com.easycd.nyamnyam.core.ui.icon.NyamIcons
import com.easycd.nyamnyam.core.ui.theme.Dimens
import com.easycd.nyamnyam.core.ui.theme.NyamTheme
import com.easycd.nyamnyam.feature.search.R
import com.easycd.nyamnyam.feature.search.SearchMode
import kotlinx.coroutines.delay

/** 검색창. 지역은 '성수', 가게 이름은 '칼국수'처럼 일부만 적어도 된다. */
@Composable
fun SearchField(
    mode: SearchMode,
    query: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = NyamTheme.colors
    val hint = stringResource(if (mode == SearchMode.NAME) R.string.search_hint_name else R.string.search_hint_region)
    val label = stringResource(R.string.search_input_cd)
    GlassSurface(modifier.fillMaxWidth(), shape = Dimens.fieldShape, elevation = 4.dp, role = null) {
        Row(
            Modifier.heightIn(min = 50.dp).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(NyamIcons.Search, null, tint = c.ink2, modifier = Modifier.size(18.dp))
            BasicTextField(
                value = query,
                onValueChange = onChange,
                singleLine = true,
                textStyle = NyamTheme.type.body.copy(color = c.ink),
                cursorBrush = SolidColor(c.accent),
                modifier = Modifier.weight(1f).padding(start = 8.dp).semantics { contentDescription = label },
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) Text(hint, style = NyamTheme.type.body, color = c.ink3)
                        inner()
                    }
                },
            )
        }
    }
}

/** 결과 한 줄. 위에서부터 한 줄씩 나타난다. */
@Composable
fun ResultRow(
    order: Int,
    text: String,
    trailing: String,
    onClick: () -> Unit,
    sub: String? = null,
    more: Boolean = false,
    leading: @Composable () -> Unit,
) {
    val c = NyamTheme.colors
    val motion = NyamTheme.motion
    val enter = remember { Animatable(if (motion.reduced) 1f else 0f) }
    LaunchedEffect(Unit) {
        delay((order.coerceAtMost(10) * 45L + 140).takeUnless { motion.reduced } ?: 0)
        enter.animateTo(1f, tween(motion.ms(320), easing = motion.ease))
    }
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .graphicsLayer {
                alpha = enter.value
                translationY = (1f - enter.value) * -12.dp.toPx()
            }.clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        leading()
        Text(
            text,
            style = NyamTheme.type.label,
            color = c.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (sub != null) Text(sub, style = NyamTheme.type.caption, color = c.ink2, maxLines = 1)
        Text(trailing, style = NyamTheme.type.caption, color = c.ink2)
        if (more) Icon(NyamIcons.Next, null, tint = c.ink2, modifier = Modifier.size(14.dp))
    }
}
