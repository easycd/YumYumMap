package com.easycd.nyamnyam.domain.common

import com.easycd.nyamnyam.domain.model.AppPermission

/** 앱이 사용자에게 알려야 하는 오류의 종류. 화면은 종류마다 정해진 안내 창을 띄운다. */
sealed interface AppError {
    data object NoNetwork : AppError

    data object LocationOff : AppError

    data class PermissionDenied(
        val permission: AppPermission,
    ) : AppError

    data object AddressNotFound : AppError

    data object KakaoTalkMissing : AppError

    data object StorageFull : AppError

    sealed interface Backup : AppError {
        data object NotOurs : Backup

        data object Corrupted : Backup

        data object NewerVersion : Backup
    }

    /** 예상하지 못한 오류. 앱을 멈추지 않고 "다시 시도해 주세요"로 알린다. */
    data class Unknown(
        val cause: Throwable? = null,
    ) : AppError
}
