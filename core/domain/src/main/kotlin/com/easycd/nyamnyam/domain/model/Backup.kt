package com.easycd.nyamnyam.domain.model

import java.time.Instant

/** 사용자가 고른 백업 파일의 위치. Android에서는 content URI 문자열이다. */
@JvmInline
value class BackupLocation(
    val uri: String,
)

/** 백업 파일을 열어 확인한 내용. */
data class BackupInfo(
    val placeCount: Int,
    val createdAt: Instant,
    val appVersion: String,
)

enum class RestoreMode {
    /** 지금 목록에 더한다. 같은 가게는 건너뛴다. */
    MERGE,

    /** 지금 목록을 지우고 백업 내용으로 바꾼다. */
    REPLACE,
}

data class RestoreResult(
    val added: Int,
    val skipped: Int,
)
