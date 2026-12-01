package com.easycd.nyamnyam.core.ui.notice

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.res.stringResource
import com.easycd.nyamnyam.core.ui.R
import com.easycd.nyamnyam.core.ui.category.label
import com.easycd.nyamnyam.domain.common.AppError
import com.easycd.nyamnyam.domain.model.AppPermission
import com.easycd.nyamnyam.domain.model.Category

/** 안내 창에서 누른 버튼의 뜻. */
enum class NoticeAction {
    /** 닫기, 취소, 확인처럼 창만 닫는 버튼. 바깥을 눌러 닫아도 이것이다. */
    Dismiss,

    /** 창이 권하는 동작. 예: 그래도 저장, 지우기, 설정 열기 */
    Confirm,

    /** 두 번째 동작. 예: 백업 불러오기의 '바꾸기' */
    Alternate,
}

/** 버튼 하나. [primary]는 강조색으로 그린다. */
@Immutable
data class NoticeButton(
    @StringRes val label: Int,
    val action: NoticeAction,
    val primary: Boolean = false,
)

/**
 * 화면설계서 '안내와 예외'의 창. 제목, 본문, 버튼이 모두 여기에만 있어서 문구를 바꿀 때 이 파일과 strings.xml만 고친다.
 * 화면은 UiState에 종류만 담고 [NoticeDialog]가 그린다.
 */
@Immutable
sealed interface Notice {
    @get:StringRes val title: Int
    val buttons: List<NoticeButton>

    @Composable
    fun body(): String

    /** 인터넷이나 GPS가 꺼져 주소를 자동으로 못 채움 */
    data object AddressManual : Notice by simple(R.string.notice_no_address_title, R.string.notice_no_address_body, ok)

    /** 고친 주소를 지도에서 못 찾음 */
    data object LocationNotFound : Notice by simple(
        R.string.notice_not_found_title,
        R.string.notice_not_found_body,
        listOf(
            NoticeButton(R.string.btn_later, NoticeAction.Dismiss),
            NoticeButton(R.string.btn_pick_location, NoticeAction.Confirm, primary = true),
        ),
    )

    /** 권한을 다시 거절함. 설정 열기로 기기의 앱 권한 화면에 간다. */
    data class PermissionDenied(
        val permission: AppPermission,
    ) : Notice by simple(
            when (permission) {
                AppPermission.LOCATION -> R.string.notice_location_denied_title
                AppPermission.CAMERA -> R.string.notice_camera_denied_title
                AppPermission.PHOTOS -> R.string.notice_photos_denied_title
            },
            when (permission) {
                AppPermission.LOCATION -> R.string.notice_location_denied_body
                AppPermission.CAMERA -> R.string.notice_camera_denied_body
                AppPermission.PHOTOS -> R.string.notice_photos_denied_body
            },
            listOf(
                NoticeButton(R.string.btn_close, NoticeAction.Dismiss),
                NoticeButton(R.string.btn_open_settings, NoticeAction.Confirm, primary = true),
            ),
        )

    /** 이름, 시, 동, 종류가 모두 같은 가게가 있음 */
    data class Duplicate(
        val name: String,
        val area: String,
        val category: Category,
    ) : Notice {
        override val title = R.string.notice_duplicate_title
        override val buttons =
            listOf(
                NoticeButton(R.string.btn_cancel, NoticeAction.Dismiss),
                NoticeButton(R.string.btn_save_anyway, NoticeAction.Confirm, primary = true),
            )

        @Composable
        override fun body() = stringResource(R.string.notice_duplicate_body, name, area, category.label())
    }

    /** 카카오톡이 깔려 있지 않음 */
    data object KakaoTalkMissing : Notice by simple(
        R.string.notice_no_kakao_title,
        R.string.notice_no_kakao_body,
        listOf(
            NoticeButton(R.string.btn_close, NoticeAction.Dismiss),
            NoticeButton(R.string.btn_copy_as_text, NoticeAction.Confirm, primary = true),
        ),
    )

    /** 고른 지역의 맛집이 50곳을 넘음 */
    data class OverLimit(
        val total: Int,
    ) : Notice {
        override val title = R.string.notice_over_limit_title
        override val buttons =
            listOf(
                NoticeButton(R.string.btn_pick_region_again, NoticeAction.Dismiss),
                NoticeButton(R.string.btn_send_fifty, NoticeAction.Confirm, primary = true),
            )

        @Composable
        override fun body() = stringResource(R.string.notice_over_limit_body, total)
    }

    /** 백업 파일을 고름: 합치기(Confirm), 바꾸기(Alternate), 취소 */
    data object RestoreChoice : Notice by simple(
        R.string.notice_restore_choice_title,
        R.string.notice_restore_choice_body,
        listOf(
            NoticeButton(R.string.btn_merge, NoticeAction.Confirm, primary = true),
            NoticeButton(R.string.btn_replace, NoticeAction.Alternate),
            NoticeButton(R.string.btn_cancel, NoticeAction.Dismiss),
        ),
    )

    data object BackupNotOurs : Notice by simple(
        R.string.notice_backup_not_ours_title,
        R.string.notice_backup_not_ours_body,
        ok,
    )

    data object BackupCorrupted : Notice by simple(
        R.string.notice_backup_corrupted_title,
        R.string.notice_backup_corrupted_body,
        ok,
    )

    /** 더 새 버전에서 만든 백업. 업데이트는 스토어의 앱 화면을 연다. */
    data object BackupNewer : Notice by simple(
        R.string.notice_backup_newer_title,
        R.string.notice_backup_newer_body,
        listOf(
            NoticeButton(R.string.btn_close, NoticeAction.Dismiss),
            NoticeButton(R.string.btn_update, NoticeAction.Confirm, primary = true),
        ),
    )

    data object StorageFull : Notice by simple(
        R.string.notice_storage_full_title,
        R.string.notice_storage_full_body,
        ok,
    )

    /** 적던 내용을 두고 추가 화면을 닫음 */
    data object LeaveEditing : Notice by simple(
        R.string.notice_leave_title,
        R.string.notice_leave_body,
        listOf(
            NoticeButton(R.string.btn_keep_writing, NoticeAction.Dismiss),
            NoticeButton(R.string.btn_leave, NoticeAction.Confirm, primary = true),
        ),
    )

    /** 맛집을 지움 */
    data object DeletePlace : Notice by simple(
        R.string.notice_delete_title,
        R.string.notice_delete_body,
        listOf(
            NoticeButton(R.string.btn_cancel, NoticeAction.Dismiss),
            NoticeButton(R.string.btn_delete, NoticeAction.Confirm, primary = true),
        ),
    )

    /** 예상하지 못한 오류 */
    data object Error : Notice by simple(R.string.notice_error_title, R.string.notice_error_body, ok)
}

private val ok = listOf(NoticeButton(R.string.btn_ok, NoticeAction.Dismiss, primary = true))

private fun simple(
    @StringRes title: Int,
    @StringRes body: Int,
    buttons: List<NoticeButton>,
): Notice = SimpleNotice(title, body, buttons)

private class SimpleNotice(
    override val title: Int,
    @StringRes private val bodyRes: Int,
    override val buttons: List<NoticeButton>,
) : Notice {
    @Composable
    override fun body() = stringResource(bodyRes)
}

/** 도메인 오류를 띄울 창으로 바꾼다. when에 else가 없어서 오류 종류가 늘면 컴파일러가 알려 준다. */
fun AppError.toNotice(): Notice =
    when (this) {
        AppError.NoNetwork, AppError.LocationOff -> Notice.AddressManual
        AppError.AddressNotFound -> Notice.LocationNotFound
        is AppError.PermissionDenied -> Notice.PermissionDenied(permission)
        AppError.KakaoTalkMissing -> Notice.KakaoTalkMissing
        AppError.StorageFull -> Notice.StorageFull
        AppError.Backup.NotOurs -> Notice.BackupNotOurs
        AppError.Backup.Corrupted -> Notice.BackupCorrupted
        AppError.Backup.NewerVersion -> Notice.BackupNewer
        is AppError.Unknown -> Notice.Error
    }
