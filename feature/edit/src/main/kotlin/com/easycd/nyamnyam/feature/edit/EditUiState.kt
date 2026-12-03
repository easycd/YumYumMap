package com.easycd.nyamnyam.feature.edit

import androidx.compose.runtime.Immutable
import com.easycd.nyamnyam.core.ui.notice.Notice
import com.easycd.nyamnyam.core.ui.notice.NoticeAction
import com.easycd.nyamnyam.domain.model.AppPermission
import com.easycd.nyamnyam.domain.model.Category
import com.easycd.nyamnyam.domain.model.GeoPoint
import com.easycd.nyamnyam.domain.model.Parking
import com.easycd.nyamnyam.domain.model.PlaceDraft
import com.easycd.nyamnyam.domain.model.PlaceId
import com.easycd.nyamnyam.domain.model.ResolvedAddress

/** S02 추가·수정 화면에 필요한 값 전부. */
@Immutable
data class EditUiState(
    val loaded: Boolean = false,
    val draft: PlaceDraft = PlaceDraft(),
    /** GPS로 현재 위치를 찾는 중 */
    val finding: Boolean = false,
    val nameError: Boolean = false,
    val addressError: Boolean = false,
    /** 빠진 칸을 흔들 때마다 1씩 늘어난다. 같은 오류를 다시 저장해도 다시 흔들린다. */
    val shake: Int = 0,
    val saving: Boolean = false,
    val notice: Notice? = null,
) {
    val isNew: Boolean get() = draft.isNew
}

/** 별점 세 가지. */
enum class RatingKind { TASTE, CLEAN, MOOD }

sealed interface EditEvent {
    data class NameChanged(
        val name: String,
    ) : EditEvent

    data class CategoryPicked(
        val category: Category,
    ) : EditEvent

    data class AddressChanged(
        val address: String,
    ) : EditEvent

    /** 위치 권한 창에 답했다. 허용했으면 현재 위치를 찾는다. */
    data class LocationPermissionResult(
        val granted: Boolean,
    ) : EditEvent

    /** GPS 버튼: 현재 위치로 다시 찾기 */
    data object LocateRequested : EditEvent

    data object PickOnMapRequested : EditEvent

    /** 위치 정하기(S09)에서 자리를 정하고 돌아왔다. */
    data class LocationPicked(
        val picked: ResolvedAddress,
    ) : EditEvent

    data class RatingChanged(
        val kind: RatingKind,
        val value: Int,
    ) : EditEvent

    data class ParkingPicked(
        val parking: Parking,
    ) : EditEvent

    data class HoursChanged(
        val hours: String,
    ) : EditEvent

    data class MemoChanged(
        val memo: String,
    ) : EditEvent

    /** 앨범에서 고르거나 찍은 사진. 앞에서부터 남은 칸만큼 넣는다. */
    data class PhotosPicked(
        val uris: List<String>,
    ) : EditEvent

    data class PhotoRemoved(
        val index: Int,
    ) : EditEvent

    data class PhotoMoved(
        val from: Int,
        val to: Int,
    ) : EditEvent

    /** 카메라나 사진 권한을 다시 거절했다. */
    data class PermissionDenied(
        val permission: AppPermission,
    ) : EditEvent

    data object CloseRequested : EditEvent

    data object SaveClicked : EditEvent

    data class NoticeAnswered(
        val action: NoticeAction,
    ) : EditEvent
}

/** 상태에 넣지 않는 한 번짜리 일. */
sealed interface EditEffect {
    /** 위치 권한을 확인하고 없으면 권한 창을 띄워 달라. 결과는 [EditEvent.LocationPermissionResult]로. */
    data object RequestLocationPermission : EditEffect

    /** 위치 정하기(S09)를 연다. 핀 모양은 고른 종류를, 처음 자리는 지금 아는 좌표를 쓴다. */
    data class OpenPickLocation(
        val category: Category,
        val location: GeoPoint?,
    ) : EditEffect

    data object Close : EditEffect

    data class Saved(
        val id: PlaceId,
    ) : EditEffect
}
