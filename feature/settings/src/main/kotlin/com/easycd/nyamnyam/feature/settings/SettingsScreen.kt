package com.easycd.nyamnyam.feature.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.easycd.nyamnyam.core.ui.component.CenterTopBar
import com.easycd.nyamnyam.core.ui.component.GlassIconButton
import com.easycd.nyamnyam.core.ui.component.GroupLabel
import com.easycd.nyamnyam.core.ui.component.LocalToastState
import com.easycd.nyamnyam.core.ui.component.SegmentedControl
import com.easycd.nyamnyam.core.ui.component.readableScreen
import com.easycd.nyamnyam.core.ui.icon.NyamIcons
import com.easycd.nyamnyam.core.ui.notice.NoticeDialog
import com.easycd.nyamnyam.core.ui.theme.Dimens
import com.easycd.nyamnyam.core.ui.theme.NyamTheme
import com.easycd.nyamnyam.core.ui.util.formatDate
import com.easycd.nyamnyam.domain.model.RestoreMode
import com.easycd.nyamnyam.domain.model.ThemeMode
import com.easycd.nyamnyam.feature.settings.component.AboutRows
import com.easycd.nyamnyam.feature.settings.component.BackupRows
import java.time.LocalDate
import com.easycd.nyamnyam.core.ui.R as UiR

/** S06 설정. */
@Composable
fun SettingsRoute(
    onBack: () -> Unit,
    onPrivacy: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val toast = LocalToastState.current
    val created = stringResource(R.string.toast_backup_created)
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                SettingsEffect.BackupCreated -> toast.show(created)
                is SettingsEffect.Restored -> toast.show(restoredMessage(context, effect))
            }
        }
    }
    val createFile =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
            uri?.let { viewModel.onEvent(SettingsEvent.BackupTargetPicked(it.toString())) }
        }
    val openFile =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            uri?.let { viewModel.onEvent(SettingsEvent.RestoreSourcePicked(it.toString())) }
        }
    val fileName = backupName()
    SettingsScreen(
        state = state,
        onEvent = viewModel::onEvent,
        onBack = onBack,
        onCreateBackup = { createFile.launch(fileName) },
        onRestore = { openFile.launch(arrayOf("*/*")) },
        onPrivacy = onPrivacy,
    )
    state.notice?.let { NoticeDialog(it) { action -> viewModel.onEvent(SettingsEvent.NoticeAnswered(action)) } }
}

private fun restoredMessage(
    context: android.content.Context,
    effect: SettingsEffect.Restored,
): String =
    when {
        effect.mode == RestoreMode.REPLACE -> context.getString(R.string.toast_restore_replaced, effect.result.added)
        effect.result.added == 0 -> context.getString(R.string.toast_restore_nothing)
        else -> context.getString(R.string.toast_restore_added, effect.result.added)
    }

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    onBack: () -> Unit,
    onCreateBackup: () -> Unit,
    onRestore: () -> Unit,
    onPrivacy: () -> Unit,
) {
    Column(
        Modifier
            .readableScreen()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = Dimens.screenPadding, vertical = 8.dp),
    ) {
        CenterTopBar(stringResource(R.string.settings_title)) {
            GlassIconButton(NyamIcons.Back, stringResource(UiR.string.cd_back), onBack)
        }
        GroupLabel(stringResource(R.string.settings_theme))
        SegmentedControl(ThemeMode.entries, state.themeMode, {
            stringResource(it.label())
        }, { onEvent(SettingsEvent.ThemePicked(it)) })
        GroupLabel(stringResource(R.string.settings_backup))
        BackupRows(state, state.savedName ?: backupName().substringBeforeLast("."), onCreateBackup, onRestore)
        state.lastBackupAt?.let {
            Text(
                stringResource(R.string.settings_last_backup, formatDate(it)),
                style = NyamTheme.type.caption,
                color = NyamTheme.colors.ink3,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
            )
        }
        GroupLabel(stringResource(R.string.settings_about))
        AboutRows(onPrivacy)
    }
}

/** 백업 파일 이름. 예: 냠냠지도_백업_2026-12-01.nyam */
@Composable
private fun backupName(): String = stringResource(R.string.settings_backup_file_name, LocalDate.now().toString())

private fun ThemeMode.label(): Int =
    when (this) {
        ThemeMode.SYSTEM -> R.string.settings_theme_system
        ThemeMode.LIGHT -> R.string.settings_theme_light
        ThemeMode.DARK -> R.string.settings_theme_dark
    }
