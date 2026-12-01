package com.easycd.nyamnyam.domain.usecase

import com.easycd.nyamnyam.domain.common.Outcome
import com.easycd.nyamnyam.domain.common.map
import com.easycd.nyamnyam.domain.model.BackupInfo
import com.easycd.nyamnyam.domain.model.BackupLocation
import com.easycd.nyamnyam.domain.model.PlaceId
import com.easycd.nyamnyam.domain.model.RestoreMode
import com.easycd.nyamnyam.domain.model.RestoreResult
import com.easycd.nyamnyam.domain.port.BackupStore
import com.easycd.nyamnyam.domain.port.PhotoStore
import com.easycd.nyamnyam.domain.port.PlaceRepository
import com.easycd.nyamnyam.domain.port.SettingsStore
import com.easycd.nyamnyam.domain.port.TimeProvider
import javax.inject.Inject

/** 맛집과 사진을 파일 하나에 담고 마지막 백업 날짜를 기록한다. */
class CreateBackup
    @Inject
    constructor(
        private val places: PlaceRepository,
        private val backups: BackupStore,
        private val settings: SettingsStore,
        private val time: TimeProvider,
    ) {
        /** 성공하면 실제로 저장된 파일 이름(사용자가 바꿨을 수 있다)을 돌려준다. 알 수 없으면 null. */
        suspend operator fun invoke(target: BackupLocation): Outcome<String?> =
            when (val written = backups.write(target, places.getAll())) {
                is Outcome.Ok -> {
                    settings.setLastBackupAt(time.now())
                    Outcome.Ok(backups.displayName(target))
                }
                is Outcome.Fail -> written
            }
    }

/** 고른 파일을 불러올 수 있는지 확인한다. */
class InspectBackup
    @Inject
    constructor(
        private val backups: BackupStore,
    ) {
        suspend operator fun invoke(source: BackupLocation): Outcome<BackupInfo> = backups.inspect(source)
    }

/**
 * 백업을 불러온다. 파일을 끝까지 읽은 뒤에만 목록을 바꾸므로, 읽다가 실패하면 지금 목록은 그대로다.
 * 합치기는 같은 가게(이름, 시, 동, 종류)를 건너뛴다.
 */
class RestoreBackup
    @Inject
    constructor(
        private val places: PlaceRepository,
        private val backups: BackupStore,
        private val photos: PhotoStore,
    ) {
        suspend operator fun invoke(
            source: BackupLocation,
            mode: RestoreMode,
        ): Outcome<RestoreResult> =
            backups.read(source).map { incoming ->
                val fresh = incoming.map { it.copy(id = PlaceId.NEW) }
                when (mode) {
                    RestoreMode.REPLACE -> {
                        val old = places.getAll()
                        places.replaceAll(fresh)
                        photos.delete(old.flatMap { it.photos })
                        RestoreResult(added = fresh.size, skipped = 0)
                    }
                    RestoreMode.MERGE -> {
                        val have = places.getAll().map { it.duplicateKey }.toSet()
                        val (skipped, added) = fresh.partition { it.duplicateKey in have }
                        places.addAll(added)
                        photos.delete(skipped.flatMap { it.photos })
                        RestoreResult(added = added.size, skipped = skipped.size)
                    }
                }
            }
    }
