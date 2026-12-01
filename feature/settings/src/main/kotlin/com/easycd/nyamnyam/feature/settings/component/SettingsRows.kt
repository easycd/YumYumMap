package com.easycd.nyamnyam.feature.settings.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.easycd.nyamnyam.core.ui.glass.GlassSurface
import com.easycd.nyamnyam.core.ui.icon.NyamIcons
import com.easycd.nyamnyam.core.ui.theme.NyamTheme
import com.easycd.nyamnyam.feature.settings.BackupPhase
import com.easycd.nyamnyam.feature.settings.R
import com.easycd.nyamnyam.feature.settings.SettingsUiState

private val rowShape = RoundedCornerShape(20.dp)

/** 백업 파일 만들기와 불러오기. 만드는 동안 줄 아래로 진행 막대가 차오르고 끝나면 체크로 바뀐다. */
@Composable
fun BackupRows(
    state: SettingsUiState,
    savedName: String,
    onCreate: () -> Unit,
    onRestore: () -> Unit,
) {
    val createHint =
        when (state.creating) {
            BackupPhase.Working -> stringResource(R.string.settings_backup_create_busy)
            BackupPhase.Done ->
                stringResource(R.string.settings_backup_create_done, savedName)
            BackupPhase.Idle -> stringResource(R.string.settings_backup_create_hint, state.placeCount)
        }
    val restoreHint =
        stringResource(
            if (state.restoring) R.string.settings_backup_restore_busy else R.string.settings_backup_restore_hint,
        )
    GlassSurface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), role = null) {
        Column(Modifier.padding(4.dp)) {
            SettingsRow(
                icon = if (state.creating == BackupPhase.Done) NyamIcons.Check else NyamIcons.Down,
                title = stringResource(R.string.settings_backup_create),
                hint = createHint,
                done = state.creating == BackupPhase.Done,
                busy = state.creating == BackupPhase.Working,
                onClick = onCreate,
            )
            SettingsRow(
                NyamIcons.Up,
                stringResource(R.string.settings_backup_restore),
                restoreHint,
                busy = state.restoring,
                onClick = onRestore,
            )
        }
    }
}

/** 개인정보 처리방침과 버전. 버전은 지금 설치된 앱의 버전이다. */
@Composable
fun AboutRows(onPrivacy: () -> Unit) {
    val context = LocalContext.current
    val version =
        remember(context) {
            runCatching {
                context.packageManager
                    .getPackageInfo(
                        context.packageName,
                        0,
                    ).versionName
            }.getOrNull().orEmpty()
        }
    val c = NyamTheme.colors
    GlassSurface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), role = null) {
        Column(Modifier.padding(4.dp)) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(
                        min = 56.dp,
                    ).clip(rowShape)
                    .clickable(role = Role.Button, onClick = onPrivacy)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.settings_privacy),
                    style = NyamTheme.type.bodyBold,
                    color = c.ink,
                    modifier = Modifier.weight(1f),
                )
                Icon(NyamIcons.Next, null, tint = c.ink2, modifier = Modifier.size(16.dp))
            }
            Row(
                Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.settings_version),
                    style = NyamTheme.type.bodyBold,
                    color = c.ink,
                    modifier = Modifier.weight(1f),
                )
                Text(version, style = NyamTheme.type.body, color = c.ink2)
            }
        }
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    hint: String,
    done: Boolean = false,
    busy: Boolean = false,
    onClick: () -> Unit,
) {
    val c = NyamTheme.colors
    Box(Modifier.fillMaxWidth().clip(rowShape).clickable(enabled = !busy, role = Role.Button, onClick = onClick)) {
        Row(
            Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(if (done) c.good else c.line),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, null, tint = if (done) c.bg else c.ink, modifier = Modifier.size(20.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = NyamTheme.type.bodyBold, color = c.ink)
                Text(hint, style = NyamTheme.type.caption, color = c.ink2)
            }
        }
        if (busy) ProgressLine(Modifier.align(Alignment.BottomStart))
    }
}

/** 줄 아래 진행 막대. 끝을 모르는 일이라 왼쪽부터 차오르기를 되풀이한다. */
@Composable
private fun ProgressLine(modifier: Modifier) {
    val fill = remember { Animatable(0f) }
    val motion = NyamTheme.motion
    LaunchedEffect(motion.reduced) {
        // '애니메이션 줄이기'를 켰으면 움직이지 않는 막대로 보여 준다.
        if (motion.reduced) return@LaunchedEffect fill.snapTo(1f)
        while (true) {
            fill.snapTo(0f)
            fill.animateTo(1f, tween(motion.ms(1400), easing = motion.ease))
        }
    }
    Box(modifier.fillMaxWidth(fill.value).height(3.dp).background(NyamTheme.colors.accent))
}
