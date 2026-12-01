package com.easycd.nyamnyam.feature.edit.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.easycd.nyamnyam.core.ui.component.FieldLabel
import com.easycd.nyamnyam.core.ui.glass.GlassSurface
import com.easycd.nyamnyam.core.ui.theme.Dimens
import com.easycd.nyamnyam.core.ui.theme.NyamTheme

/**
 * 이름표가 늘 위에 보이는 입력 칸 묶음. 잘못되면 칸이 흔들리고 바로 아래에 안내가 뜬다.
 */
@Composable
fun FormField(
    label: String,
    modifier: Modifier = Modifier,
    trailingLabel: String? = null,
    error: String? = null,
    shake: Int = 0,
    content: @Composable () -> Unit,
) {
    val motion = NyamTheme.motion
    val offset = remember { Animatable(0f) }
    LaunchedEffect(shake) {
        if (error == null || shake == 0 || motion.reduced) return@LaunchedEffect
        offset.animateTo(
            0f,
            keyframes {
                durationMillis = 400
                -6f at 100
                5f at 200
                -3f at 300
            },
        )
    }
    Column(modifier.fillMaxWidth().padding(top = 14.dp)) {
        FieldLabel(label, trailing = trailingLabel)
        Box(Modifier.graphicsLayer { translationX = offset.value * density }) { content() }
        if (error != null) {
            Text(
                error,
                style = NyamTheme.type.fieldLabel,
                color = NyamTheme.colors.bad,
                modifier = Modifier.padding(start = 6.dp, top = 6.dp),
            )
        }
    }
}

/** 유리 입력 칸. 글자는 16sp, 칸 높이는 52dp 이상. */
@Composable
fun GlassTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    label: String,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    singleLine: Boolean = true,
    minHeight: androidx.compose.ui.unit.Dp = 52.dp,
    errorText: String? = null,
) {
    val c = NyamTheme.colors
    GlassSurface(
        modifier =
            modifier
                .fillMaxWidth()
                .then(if (isError) Modifier.border(1.5.dp, c.bad, Dimens.fieldShape) else Modifier),
        shape = Dimens.fieldShape,
        elevation = 4.dp,
        role = null,
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            textStyle = NyamTheme.type.body.copy(color = c.ink),
            cursorBrush = SolidColor(c.accent),
            keyboardOptions =
                KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    imeAction = if (singleLine) ImeAction.Next else ImeAction.Default,
                ),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = minHeight)
                    .semantics {
                        contentDescription = label
                        if (errorText != null) error(errorText)
                    },
            decorationBox = { inner ->
                Box(
                    Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
                    contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart,
                ) {
                    if (value.isEmpty()) Text(placeholder, style = NyamTheme.type.body, color = c.ink3)
                    inner()
                }
            },
        )
    }
}
