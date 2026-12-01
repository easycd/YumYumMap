package com.easycd.nyamnyam.feature.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.easycd.nyamnyam.core.ui.component.CenterTopBar
import com.easycd.nyamnyam.core.ui.component.GlassIconButton
import com.easycd.nyamnyam.core.ui.component.readableScreen
import com.easycd.nyamnyam.core.ui.glass.GlassSurface
import com.easycd.nyamnyam.core.ui.icon.NyamIcons
import com.easycd.nyamnyam.core.ui.theme.Dimens
import com.easycd.nyamnyam.core.ui.theme.NyamTheme
import com.easycd.nyamnyam.core.ui.R as UiR

/** 처리방침의 절 제목과 본문. 순서대로 그린다. */
private val sections =
    listOf(
        R.string.privacy_h1 to R.string.privacy_p1,
        R.string.privacy_h2 to R.string.privacy_p2,
        R.string.privacy_h3 to R.string.privacy_p3,
        R.string.privacy_h4 to R.string.privacy_p4,
        R.string.privacy_h5 to R.string.privacy_p5,
        R.string.privacy_h6 to R.string.privacy_p6,
        R.string.privacy_h7 to R.string.privacy_p7,
        R.string.privacy_h8 to R.string.privacy_p8,
        R.string.privacy_h9 to R.string.privacy_p9,
        R.string.privacy_h10 to R.string.privacy_p10,
        R.string.privacy_h11 to R.string.privacy_p11,
    )

/** S11 개인정보 처리방침. 세로로 넘겨 읽는 고정 글이라 ViewModel이 없다. */
@Composable
fun PrivacyRoute(onBack: () -> Unit) {
    Column(
        Modifier
            .readableScreen()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = Dimens.screenPadding, vertical = 8.dp),
    ) {
        CenterTopBar(stringResource(R.string.privacy_title)) {
            GlassIconButton(NyamIcons.Back, stringResource(UiR.string.cd_back), onBack)
        }
        GlassSurface(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 24.dp), role = null) {
            Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 16.dp)) {
                sections.forEach { (title, body) ->
                    Text(
                        stringResource(title),
                        style = NyamTheme.type.bodyBold,
                        color = NyamTheme.colors.ink,
                        modifier = Modifier.padding(top = 16.dp, bottom = 4.dp).semantics { heading() },
                    )
                    Text(stringResource(body), style = NyamTheme.type.body, color = NyamTheme.colors.ink2)
                }
            }
        }
    }
}
