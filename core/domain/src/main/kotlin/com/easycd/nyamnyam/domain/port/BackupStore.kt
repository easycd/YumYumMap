package com.easycd.nyamnyam.domain.port

import com.easycd.nyamnyam.domain.common.Outcome
import com.easycd.nyamnyam.domain.model.BackupInfo
import com.easycd.nyamnyam.domain.model.BackupLocation
import com.easycd.nyamnyam.domain.model.Place

/** 백업 파일 쓰기와 읽기. */
interface BackupStore {
    suspend fun write(
        target: BackupLocation,
        places: List<Place>,
    ): Outcome<Unit>

    /** 파일이 우리 것인지, 깨지지 않았는지, 읽을 수 있는 버전인지 확인한다. */
    suspend fun inspect(source: BackupLocation): Outcome<BackupInfo>

    /** 맛집과 사진을 읽어 들인다. 사진은 앱 전용 폴더로 복사된 상태로 돌려준다. */
    suspend fun read(source: BackupLocation): Outcome<List<Place>>

    /** 사용자가 저장 창에서 정한 파일 이름(확장자 포함). 알 수 없으면 null. */
    suspend fun displayName(location: BackupLocation): String? = null
}
