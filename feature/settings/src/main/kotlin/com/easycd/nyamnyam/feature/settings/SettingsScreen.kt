package com.easycd.nyamnyam.feature.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.easycd.nyamnyam.core.ui.component.CenterTopBar
import com.easycd.nyamnyam.core.ui.component.GlassIconButton
import com.easycd.nyamnyam.core.ui.component.PillButton
import com.easycd.nyamnyam.core.ui.component.PillStyle
import com.easycd.nyamnyam.core.ui.icon.NyamIcons
import com.easycd.nyamnyam.core.ui.theme.Dimens
import com.easycd.nyamnyam.core.ui.R as UiR

/** 1단계 자리 표시. 6단계에서 실제 화면으로 바꾼다. */
@Composable
fun SettingsRoute(
    onBack: () -> Unit,
    onPrivacy: () -> Unit,
) {
    Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = Dimens.screenPadding)) {
        CenterTopBar(stringResource(R.string.settings_title)) {
            GlassIconButton(NyamIcons.Back, stringResource(UiR.string.cd_back), onBack)
        }
        PillButton(stringResource(R.string.settings_privacy), onPrivacy, style = PillStyle.Ghost)
    }
}
