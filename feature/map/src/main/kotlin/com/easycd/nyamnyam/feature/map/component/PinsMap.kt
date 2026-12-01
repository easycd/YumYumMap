package com.easycd.nyamnyam.feature.map.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.easycd.nyamnyam.core.ui.map.PinBitmaps
import com.easycd.nyamnyam.core.ui.theme.NyamTheme
import com.easycd.nyamnyam.domain.model.GeoPoint
import com.easycd.nyamnyam.domain.model.MapPin
import com.easycd.nyamnyam.domain.model.PlaceId
import com.easycd.nyamnyam.feature.map.MapEvent
import com.easycd.nyamnyam.feature.map.MapUiState
import com.naver.maps.geometry.LatLng
import com.naver.maps.geometry.LatLngBounds
import com.naver.maps.map.CameraPosition
import com.naver.maps.map.CameraUpdate
import com.naver.maps.map.compose.CameraPositionState
import com.naver.maps.map.compose.ExperimentalNaverMapApi
import com.naver.maps.map.compose.LocationOverlay
import com.naver.maps.map.compose.MapProperties
import com.naver.maps.map.compose.MapUiSettings
import com.naver.maps.map.compose.Marker
import com.naver.maps.map.compose.MarkerState
import com.naver.maps.map.compose.NaverMap
import com.naver.maps.map.compose.rememberCameraPositionState
import com.naver.maps.map.overlay.OverlayImage
import kotlinx.coroutines.flow.Flow
import java.util.Locale
import kotlin.math.roundToInt

/** 서울시청. 저장한 맛집이 없을 때 처음 보여 주는 자리. */
private val SEOUL = LatLng(37.5666, 126.9784)
private val POPUP_WIDTH = 248.dp

/**
 * 네이버 지도와 핀. 핀 아래에 가게 이름을 쓰고, 이름이 겹치면 별점 높은 쪽만 보인다.
 * 고른 핀은 1.3배로 커지고 그 위에 말풍선 카드가 뜬다.
 */
@OptIn(ExperimentalNaverMapApi::class)
@Composable
fun PinsMap(
    state: MapUiState,
    onEvent: (MapEvent) -> Unit,
    onOpenPlace: (PlaceId) -> Unit,
    moveRequests: () -> Flow<GeoPoint>,
    modifier: Modifier = Modifier,
) {
    val camera = rememberCameraPositionState { position = CameraPosition(SEOUL, 11.0) }
    var size by remember { mutableStateOf(IntSize.Zero) }
    val reduced = NyamTheme.motion.reduced
    LaunchedEffect(state.filter.region, state.filter.category, state.pins.isNotEmpty()) {
        fitTo(camera, state.pins, reduced)
    }
    LaunchedEffect(Unit) { moveRequests().collect { camera.go(CameraUpdate.scrollTo(it.latLng()), reduced) } }
    Box(modifier.onSizeChanged { size = it }) {
        NaverMap(
            cameraPositionState = camera,
            properties = MapProperties(isNightModeEnabled = NyamTheme.colors.isDark),
            // 기기 언어와 상관없이 지명은 한국어로. 앱이 한국어만 쓴다.
            locale = Locale.KOREA,
            uiSettings =
                MapUiSettings(
                    isZoomControlEnabled = false,
                    isScaleBarEnabled = false,
                    isCompassEnabled = false,
                ),
            onMapClick = { _, _ -> onEvent(MapEvent.MapTapped) },
        ) {
            state.me?.let { LocationOverlay(position = it.latLng()) }
            state.pins.forEach { pin ->
                PinMarker(pin, pin.location == state.selected, state.pins.size <= DROP_LIMIT) {
                    onEvent(MapEvent.PinTapped(pin))
                }
            }
        }
        state.selectedPin?.let { pin -> PinPopupAnchor(pin, camera, size, onEvent, onOpenPlace) }
    }
}

@OptIn(ExperimentalNaverMapApi::class)
@Composable
private fun PinMarker(
    pin: MapPin,
    selected: Boolean,
    animateDrop: Boolean,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val lead = pin.lead
    val icon =
        remember(lead.category, pin.places.size, selected) {
            OverlayImage.fromBitmap(
                PinBitmaps.create(context, lead.category, pin.places.size, if (selected) 1.3f else 1f),
            )
        }
    val ink = NyamTheme.colors.ink
    val drop = rememberPinDrop(pin.location, animateDrop)
    Marker(
        state = remember(pin.location) { MarkerState(position = pin.location.latLng()) },
        icon = icon,
        // 아래 끝이 기준점. 기준점을 1보다 크게 두면 핀이 위에 그려지고, 1로 돌아오며 떨어진다.
        anchor = Offset(.5f, 1f + (1f - drop) * DROP_HEIGHT),
        alpha = drop.coerceIn(0f, 1f),
        captionText = lead.name,
        captionColor = ink,
        captionHaloColor = if (NyamTheme.colors.isDark) Color.Black else Color.White,
        captionRequestedWidth = 86.dp,
        isHideCollidedCaptions = true,
        zIndex = if (selected) 1000 else ((pin.places.maxOf { it.rating.average ?: 0.0 }) * 100).roundToInt(),
        onClick = {
            onClick()
            true
        },
    )
}

/** 말풍선은 핀 바로 위에 뜬다. 위쪽 자리가 모자라면 카드가 다 보이도록 지도를 내린다. */
@OptIn(ExperimentalNaverMapApi::class)
@Composable
private fun PinPopupAnchor(
    pin: MapPin,
    camera: CameraPositionState,
    size: IntSize,
    onEvent: (MapEvent) -> Unit,
    onOpenPlace: (PlaceId) -> Unit,
) {
    val density = LocalDensity.current
    val reduced = NyamTheme.motion.reduced
    var popupHeight by remember { mutableStateOf(0) }
    // 카메라가 움직일 때마다 다시 그려 핀을 따라간다.
    val point = camera.position.let { camera.projection?.toScreenLocation(pin.location.latLng()) } ?: return
    val pinTop = point.y - with(density) { 52.dp.toPx() }
    LaunchedEffect(pin.location, popupHeight) {
        val room = with(density) { 120.dp.toPx() }
        val needed = popupHeight + room - pinTop
        if (popupHeight > 0 &&
            needed > 0
        ) {
            camera.go(CameraUpdate.scrollBy(android.graphics.PointF(0f, needed)), reduced)
        }
    }
    val widthPx = with(density) { POPUP_WIDTH.toPx() }
    val x =
        (point.x - widthPx / 2).coerceIn(
            with(density) { 8.dp.toPx() },
            (
                size.width - widthPx -
                    with(density) { 8.dp.toPx() }
            ).coerceAtLeast(0f),
        )
    Box(
        Modifier
            .offset { IntOffset(x.roundToInt(), (pinTop - popupHeight).roundToInt()) }
            .width(POPUP_WIDTH)
            .onSizeChanged { popupHeight = it.height }
            .popFromPin(pin.location, pivotX = ((point.x - x) / widthPx).coerceIn(0f, 1f)),
    ) {
        if (pin.isStacked) {
            GroupPopup(pin, onOpenPlace)
        } else {
            PlacePopup(pin.lead, onOpenPlace, onNaver = { onEvent(MapEvent.NaverSearchClicked(pin.lead)) })
        }
    }
}

/**
 * 핀이 처음 나타날 때 위에서 떨어져 한 번 튕긴다(화면설계서 '움직임': 500ms).
 * 0에서 1로 가며, 튕길 때 잠깐 1을 넘는다. 애니메이션 줄이기면 처음부터 1이다.
 * 핀이 많으면(에뮬레이터에서 61곳일 때 버벅이는 프레임이 12%에서 37%로 늘었다) 떨어지지 않고 바로 놓인다.
 */
@Composable
private fun rememberPinDrop(
    key: GeoPoint,
    animate: Boolean,
): Float {
    val motion = NyamTheme.motion
    val drop = remember(key) { Animatable(if (motion.reduced || !animate) 1f else 0f) }
    LaunchedEffect(key) { drop.animateTo(1f, tween(motion.ms(motion.pinDrop), easing = motion.spring)) }
    return drop.value
}

/** 말풍선이 핀 끝에서 커지며 튀어나온다(화면설계서 '움직임': 500ms). 애니메이션 줄이기면 바로 나타난다. */
@Composable
private fun Modifier.popFromPin(
    key: GeoPoint,
    pivotX: Float,
): Modifier {
    val motion = NyamTheme.motion
    val pop = remember(key) { Animatable(if (motion.reduced) 1f else 0f) }
    LaunchedEffect(key) { pop.animateTo(1f, tween(motion.ms(motion.pinDrop), easing = motion.spring)) }
    return graphicsLayer {
        transformOrigin = TransformOrigin(pivotX, 1f)
        scaleX = .6f + .4f * pop.value
        scaleY = .6f + .4f * pop.value
        alpha = pop.value.coerceIn(0f, 1f)
    }
}

/** 고른 지역(과 종류)의 핀이 모두 보이게 지도를 옮긴다. */
@OptIn(ExperimentalNaverMapApi::class)
private suspend fun fitTo(
    camera: CameraPositionState,
    pins: List<MapPin>,
    reduced: Boolean,
) {
    if (pins.isEmpty()) return
    if (pins.size == 1) {
        camera.go(CameraUpdate.scrollAndZoomTo(pins.first().location.latLng(), 15.0), reduced)
        return
    }
    val bounds = LatLngBounds.from(pins.map { it.location.latLng() })
    camera.go(CameraUpdate.fitBounds(bounds, 160), reduced)
}

/** '애니메이션 줄이기'를 켰으면 지도를 미끄러지지 않고 바로 옮긴다. */
@OptIn(ExperimentalNaverMapApi::class)
private suspend fun CameraPositionState.go(
    update: CameraUpdate,
    reduced: Boolean,
) {
    if (reduced) move(update) else animate(update)
}

internal fun GeoPoint.latLng() = LatLng(lat, lng)

/** 떨어지기 시작하는 높이(핀 높이의 배수) */
private const val DROP_HEIGHT = 1.2f

/** 이보다 핀이 많으면 떨어지는 움직임을 생략한다. */
private const val DROP_LIMIT = 30
