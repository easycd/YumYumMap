package com.easycd.nyamnyam.feature.settings

import app.cash.turbine.test
import com.easycd.nyamnyam.core.ui.notice.Notice
import com.easycd.nyamnyam.core.ui.notice.NoticeAction
import com.easycd.nyamnyam.domain.common.AppError
import com.easycd.nyamnyam.domain.common.Outcome
import com.easycd.nyamnyam.domain.model.RestoreMode
import com.easycd.nyamnyam.domain.model.RestoreResult
import com.easycd.nyamnyam.domain.model.ThemeMode
import com.easycd.nyamnyam.domain.usecase.CreateBackup
import com.easycd.nyamnyam.domain.usecase.InspectBackup
import com.easycd.nyamnyam.domain.usecase.ObservePlaces
import com.easycd.nyamnyam.domain.usecase.ObserveSettings
import com.easycd.nyamnyam.domain.usecase.OpenStorePage
import com.easycd.nyamnyam.domain.usecase.RestoreBackup
import com.easycd.nyamnyam.domain.usecase.SetThemeMode
import com.easycd.nyamnyam.testing.BUSAN
import com.easycd.nyamnyam.testing.FakeBackupStore
import com.easycd.nyamnyam.testing.FakeExternalLinks
import com.easycd.nyamnyam.testing.FakePhotoStore
import com.easycd.nyamnyam.testing.FakePlaceRepository
import com.easycd.nyamnyam.testing.FakeSettingsStore
import com.easycd.nyamnyam.testing.FixedTime
import com.easycd.nyamnyam.testing.MainDispatcherExtension
import com.easycd.nyamnyam.testing.T0
import com.easycd.nyamnyam.testing.place
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import kotlin.test.assertEquals

class SettingsViewModelTest {
    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val repo = FakePlaceRepository(listOf(place(1)))
    private val settings = FakeSettingsStore()
    private val backups = FakeBackupStore(readResult = Outcome.Ok(listOf(place(name = "백업 속 맛집", region = BUSAN))))
    private val links = FakeExternalLinks()

    private fun viewModel() =
        SettingsViewModel(
            ObserveSettings(settings),
            ObservePlaces(repo),
            SetThemeMode(settings),
            CreateBackup(repo, backups, settings, FixedTime()),
            InspectBackup(backups),
            RestoreBackup(repo, backups, FakePhotoStore()),
            OpenStorePage(links),
        )

    @Test
    @DisplayName("화면 모드를 고르면 바로 저장된다")
    fun theme() =
        runTest {
            viewModel().onEvent(SettingsEvent.ThemePicked(ThemeMode.DARK))
            assertEquals(ThemeMode.DARK, settings.current.themeMode)
        }

    @Test
    @DisplayName("백업 파일을 만들면 마지막 백업 날짜가 기록되고 알린다")
    fun create() =
        runTest {
            val vm = viewModel()
            vm.effects.test {
                vm.onEvent(SettingsEvent.BackupTargetPicked("content://backup"))
                assertEquals(SettingsEffect.BackupCreated, awaitItem())
            }
            assertEquals(T0, settings.current.lastBackupAt)
            vm.state.test { assertEquals(BackupPhase.Done, expectMostRecentItem().creating) }
        }

    @Test
    @DisplayName("불러오기는 합치기와 바꾸기 중에 고르고, 합치면 더한 수를 알린다")
    fun restoreMerge() =
        runTest {
            val vm = viewModel()
            vm.state.test {
                vm.onEvent(SettingsEvent.RestoreSourcePicked("content://file"))
                assertEquals(Notice.RestoreChoice, expectMostRecentItem().notice)
                cancelAndIgnoreRemainingEvents()
            }
            vm.effects.test {
                vm.onEvent(SettingsEvent.NoticeAnswered(NoticeAction.Confirm))
                assertEquals(SettingsEffect.Restored(RestoreMode.MERGE, RestoreResult(1, 0)), awaitItem())
            }
            assertEquals(2, repo.current.size)
        }

    @Test
    @DisplayName("바꾸기를 고르면 지금 목록이 백업 내용으로 바뀐다")
    fun restoreReplace() =
        runTest {
            val vm = viewModel()
            vm.onEvent(SettingsEvent.RestoreSourcePicked("content://file"))
            vm.onEvent(SettingsEvent.NoticeAnswered(NoticeAction.Alternate))
            assertEquals(listOf("백업 속 맛집"), repo.current.map { it.name })
        }

    @Test
    @DisplayName("더 새 버전의 파일이면 '앱을 업데이트해 주세요', 업데이트를 누르면 스토어를 연다")
    fun newer() =
        runTest {
            backups.readResult = Outcome.Fail(AppError.Backup.NewerVersion)
            val vm = viewModel()
            vm.state.test {
                vm.onEvent(SettingsEvent.RestoreSourcePicked("content://file"))
                assertEquals(Notice.BackupNewer, expectMostRecentItem().notice)
                vm.onEvent(SettingsEvent.NoticeAnswered(NoticeAction.Confirm))
                cancelAndIgnoreRemainingEvents()
            }
            assertEquals(1, links.storeOpened)
            assertEquals(1, repo.current.size)
        }

    @Test
    @DisplayName("불러오다 저장 공간이 모자라면 알리고 지금 목록은 그대로 둔다")
    fun restoreStorageFull() =
        runTest {
            backups.readResult = Outcome.Fail(AppError.StorageFull)
            val vm = viewModel()
            vm.state.test {
                vm.onEvent(SettingsEvent.RestoreSourcePicked("content://file"))
                assertEquals(Notice.StorageFull, expectMostRecentItem().notice)
                cancelAndIgnoreRemainingEvents()
            }
            assertEquals(listOf(place(1).name), repo.current.map { it.name })
        }

    @Test
    @DisplayName("저장 창에서 파일 이름을 바꿨으면 그 이름으로 '저장했어요'를 보여 준다")
    fun savedName() =
        runTest {
            backups.savedName = "우리집 맛집.nyam"
            val vm = viewModel()
            vm.state.test {
                vm.onEvent(SettingsEvent.BackupTargetPicked("content://backup"))
                assertEquals("우리집 맛집", expectMostRecentItem().savedName)
                cancelAndIgnoreRemainingEvents()
            }
        }
}
