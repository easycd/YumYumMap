package com.easycd.nyamnyam.core.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.easycd.nyamnyam.domain.model.ThemeMode

val LocalNyamColors = staticCompositionLocalOf { LightColors }

/** 화면에서 색, 글자, 움직임을 꺼내 쓰는 곳. 예: NyamTheme.colors.accent */
object NyamTheme {
    val colors: NyamColors
        @Composable @ReadOnlyComposable
        get() = LocalNyamColors.current

    val type: NyamType
        @Composable @ReadOnlyComposable
        get() = LocalNyamType.current

    val motion: Motion
        @Composable @ReadOnlyComposable
        get() = LocalMotion.current
}

@Composable
fun ThemeMode.isDark(): Boolean =
    when (this) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

/**
 * 앱 테마. 모드를 바꾸면 배경과 글자색이 0.5초에 걸쳐 서서히 바뀐다(화면설계서 '움직임').
 */
@Composable
fun NyamTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val dark = themeMode.isDark()
    val target = if (dark) DarkColors else LightColors
    val motion = rememberMotion()
    val bg by animateColorAsState(target.bg, tween(motion.modeSwitch), label = "bg")
    val ink by animateColorAsState(target.ink, tween(motion.modeSwitch), label = "ink")
    val colors = target.copy(bg = bg, ink = ink)
    val scheme = materialScheme(colors)
    CompositionLocalProvider(
        LocalNyamColors provides colors,
        LocalNyamType provides DefaultType,
        LocalMotion provides motion,
    ) {
        MaterialTheme(colorScheme = scheme, typography = DefaultType.material) {
            content()
        }
    }
}

private fun materialScheme(c: NyamColors) =
    if (c.isDark) {
        darkColorScheme(
            primary = c.accent,
            onPrimary = c.accentInk,
            background = c.bg,
            onBackground = c.ink,
            surface = c.bg,
            onSurface = c.ink,
            onSurfaceVariant = c.ink2,
            outline = c.line2,
            error = c.bad,
            surfaceTint = Color.Transparent,
        )
    } else {
        lightColorScheme(
            primary = c.accent,
            onPrimary = c.accentInk,
            background = c.bg,
            onBackground = c.ink,
            surface = c.bg,
            onSurface = c.ink,
            onSurfaceVariant = c.ink2,
            outline = c.line2,
            error = c.bad,
            surfaceTint = Color.Transparent,
        )
    }
