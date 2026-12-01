package com.easycd.nyamnyam.feature.onboarding

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.easycd.nyamnyam.core.ui.component.PillButton
import com.easycd.nyamnyam.core.ui.component.readableScreen
import com.easycd.nyamnyam.core.ui.glass.GlassSurface
import com.easycd.nyamnyam.core.ui.icon.NyamIcons
import com.easycd.nyamnyam.core.ui.permission.PermissionRequester
import com.easycd.nyamnyam.core.ui.permission.rememberPermissionRequester
import com.easycd.nyamnyam.core.ui.theme.Dimens
import com.easycd.nyamnyam.core.ui.theme.NyamTheme
import com.easycd.nyamnyam.domain.model.AppPermission

private data class PermissionRow(
    val icon: ImageVector,
    @StringRes val name: Int,
    @StringRes val use: Int,
)

private val rows =
    listOf(
        PermissionRow(NyamIcons.Pin, R.string.perm_location, R.string.perm_location_use),
        PermissionRow(NyamIcons.Camera, R.string.perm_camera, R.string.perm_camera_use),
        PermissionRow(NyamIcons.Image, R.string.perm_photos, R.string.perm_photos_use),
    )

/** 확인을 누르면 위치, 카메라, 사진 순서로 안드로이드 권한 창을 하나씩 띄운다. */
private val askOrder = listOf(AppPermission.LOCATION, AppPermission.CAMERA, AppPermission.PHOTOS)

/** S10 권한 안내. 처음 실행할 때 시작 화면 다음에 한 번 나온다. */
@Composable
fun PermissionGuideRoute(
    onDone: () -> Unit,
    viewModel: PermissionGuideViewModel = hiltViewModel(),
) {
    val finished = viewModel.finished.collectAsStateWithLifecycle()
    LaunchedEffect(finished.value) { if (finished.value) onDone() }
    val requester = rememberPermissionRequester()
    PermissionGuideScreen(onConfirm = {
        askInTurn(requester, askOrder) { viewModel.onEvent(PermissionGuideEvent.AllAnswered) }
    })
}

private fun askInTurn(
    requester: PermissionRequester,
    remaining: List<AppPermission>,
    onFinished: () -> Unit,
) {
    val first = remaining.firstOrNull() ?: return onFinished()
    requester.request(first) { askInTurn(requester, remaining.drop(1), onFinished) }
}

@Composable
fun PermissionGuideScreen(onConfirm: () -> Unit) {
    Column(
        Modifier
            .readableScreen()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Dimens.screenPadding),
    ) {
        Text(
            stringResource(R.string.perm_title),
            style = NyamTheme.type.screenTitle,
            color = NyamTheme.colors.ink,
            modifier = Modifier.padding(top = 34.dp, start = 4.dp, bottom = 8.dp).semantics { heading() },
        )
        Text(
            stringResource(R.string.perm_lead),
            style = NyamTheme.type.body,
            color = NyamTheme.colors.ink2,
            modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 16.dp),
        )
        GlassSurface(Modifier.fillMaxWidth(), role = null) {
            Column(Modifier.padding(4.dp)) { rows.forEach { PermissionLine(it) } }
        }
        Text(
            stringResource(R.string.perm_foot),
            style = NyamTheme.type.caption,
            color = NyamTheme.colors.ink3,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
        )
        PillButton(
            text = stringResource(R.string.perm_ok),
            onClick = onConfirm,
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 24.dp),
        )
    }
}

@Composable
private fun PermissionLine(row: PermissionRow) {
    val c = NyamTheme.colors
    Row(
        Modifier.fillMaxWidth().padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(c.line),
            contentAlignment = Alignment.Center,
        ) {
            Icon(row.icon, contentDescription = null, tint = c.ink, modifier = Modifier.size(20.dp))
        }
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(row.name), style = NyamTheme.type.bodyBold, color = c.ink)
                Text(
                    stringResource(R.string.perm_optional),
                    style = NyamTheme.type.tiny,
                    color = c.ink2,
                    modifier =
                        Modifier
                            .clip(
                                RoundedCornerShape(8.dp),
                            ).background(c.line)
                            .padding(horizontal = 7.dp, vertical = 1.dp),
                )
            }
            Text(stringResource(row.use), style = NyamTheme.type.caption, color = c.ink2)
        }
    }
}
