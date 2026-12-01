package com.easycd.nyamnyam.feature.edit

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.easycd.nyamnyam.core.ui.category.style
import com.easycd.nyamnyam.core.ui.component.GlassIconButton
import com.easycd.nyamnyam.core.ui.component.LocalToastState
import com.easycd.nyamnyam.core.ui.component.PillButton
import com.easycd.nyamnyam.core.ui.glass.GlassLevel
import com.easycd.nyamnyam.core.ui.glass.GlassSurface
import com.easycd.nyamnyam.core.ui.icon.NyamIcons
import com.easycd.nyamnyam.core.ui.map.LocalMapAvailable
import com.easycd.nyamnyam.core.ui.theme.Dimens
import com.easycd.nyamnyam.core.ui.theme.NyamTheme
import com.easycd.nyamnyam.domain.model.GeoPoint
import com.easycd.nyamnyam.domain.model.ResolvedAddress
import com.naver.maps.geometry.LatLng
import com.naver.maps.map.CameraPosition
import com.naver.maps.map.compose.ExperimentalNaverMapApi
import com.naver.maps.map.compose.MapProperties
import com.naver.maps.map.compose.MapUiSettings
import com.naver.maps.map.compose.NaverMap
import com.naver.maps.map.compose.rememberCameraPositionState
import java.util.Locale
import com.easycd.nyamnyam.core.ui.R as UiR

private val SEOUL = GeoPoint(37.5666, 126.9784)

/** S09 위치 정하기. 추가 화면 주소 칸의 지도 버튼으로 연다. */
@Composable
fun PickLocationRoute(
    onBack: () -> Unit,
    onPicked: (ResolvedAddress) -> Unit,
    viewModel: PickLocationViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val toast = LocalToastState.current
    val picked = stringResource(R.string.toast_location_picked)
    Box(Modifier.fillMaxSize()) {
        if (!LocalMapAvailable.current) {
            Text(
                stringResource(UiR.string.map_key_missing),
                style = NyamTheme.type.body,
                color = NyamTheme.colors.ink2,
                textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.Center).padding(32.dp),
            )
        } else if (state.ready) {
            CenterPinMap(state, viewModel::onEvent)
        }
        PickTopBar(state, onBack)
        PickBottom(
            state = state,
            onConfirm = {
                state.resolved?.let {
                    toast.show(picked)
                    onPicked(it)
                }
            },
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

/** 지도와 가운데 핀. 지도를 끄는 동안 핀이 살짝 떠올랐다가 멈추면 내려앉는다. */
@OptIn(ExperimentalNaverMapApi::class)
@Composable
private fun CenterPinMap(
    state: PickLocationUiState,
    onEvent: (PickLocationEvent) -> Unit,
) {
    val start = state.start ?: SEOUL
    val camera = rememberCameraPositionState { position = CameraPosition(LatLng(start.lat, start.lng), 17.0) }
    LaunchedEffect(camera.isMoving) {
        if (camera.isMoving) {
            onEvent(PickLocationEvent.MapMoving)
        } else {
            val target = camera.position.target
            onEvent(PickLocationEvent.MapStopped(GeoPoint(target.latitude, target.longitude)))
        }
    }
    val lift by animateDpAsState(
        if (camera.isMoving) (-10).dp else 0.dp,
        tween(NyamTheme.motion.ms(250)),
        label = "lift",
    )
    Box(Modifier.fillMaxSize()) {
        NaverMap(
            cameraPositionState = camera,
            properties = MapProperties(isNightModeEnabled = NyamTheme.colors.isDark),
            locale = Locale.KOREA,
            uiSettings =
                MapUiSettings(
                    isZoomControlEnabled = false,
                    isScaleBarEnabled = false,
                    isCompassEnabled = false,
                ),
            modifier = Modifier.fillMaxSize(),
        )
        Image(
            painterResource(state.category.style().pin),
            contentDescription = null,
            modifier =
                Modifier
                    .align(Alignment.Center)
                    .offset {
                        IntOffset(0, ((-22).dp + lift).roundToPx())
                    }.size(width = 44.dp, height = 52.dp),
        )
    }
}

@Composable
private fun PickTopBar(
    state: PickLocationUiState,
    onBack: () -> Unit,
) {
    val c = NyamTheme.colors
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(start = 12.dp, end = 12.dp, top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        GlassIconButton(NyamIcons.Back, stringResource(UiR.string.cd_back), onBack)
        GlassSurface(Modifier.weight(1f), shape = RoundedCornerShape(20.dp), level = GlassLevel.Strong, role = null) {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 9.dp)) {
                Text(stringResource(R.string.pick_address_label), style = NyamTheme.type.tiny, color = c.ink2)
                Text(
                    if (state.busy ||
                        state.resolved == null
                    ) {
                        stringResource(R.string.pick_address_busy)
                    } else {
                        state.resolved.address
                    },
                    style = NyamTheme.type.bodyBold,
                    color = if (state.busy) c.ink3 else c.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun PickBottom(
    state: PickLocationUiState,
    onConfirm: () -> Unit,
    modifier: Modifier,
) {
    Column(
        modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = Dimens.screenPadding, vertical = 24.dp),
    ) {
        GlassSurface(
            Modifier.align(Alignment.CenterHorizontally).padding(bottom = 14.dp),
            shape = Dimens.pill,
            role = null,
        ) {
            Text(
                stringResource(R.string.pick_tip),
                style = NyamTheme.type.label,
                color = NyamTheme.colors.ink,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            )
        }
        PillButton(
            text = stringResource(R.string.pick_confirm),
            onClick = onConfirm,
            enabled = !state.busy && state.resolved != null,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
