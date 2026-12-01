package com.easycd.nyamnyam.feature.detail

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.easycd.nyamnyam.core.ui.notice.Notice
import com.easycd.nyamnyam.core.ui.notice.NoticeAction
import com.easycd.nyamnyam.domain.model.Photo
import com.easycd.nyamnyam.domain.usecase.DeletePlace
import com.easycd.nyamnyam.domain.usecase.ObservePlace
import com.easycd.nyamnyam.domain.usecase.OpenNaverSearch
import com.easycd.nyamnyam.testing.FakeExternalLinks
import com.easycd.nyamnyam.testing.FakePhotoStore
import com.easycd.nyamnyam.testing.FakePlaceRepository
import com.easycd.nyamnyam.testing.MainDispatcherExtension
import com.easycd.nyamnyam.testing.place
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DetailViewModelTest {
    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val repo = FakePlaceRepository(listOf(place(id = 5, photos = listOf(Photo("a.jpg")))))
    private val photos = FakePhotoStore()
    private val links = FakeExternalLinks()

    private fun viewModel() =
        DetailViewModel(
            SavedStateHandle(mapOf(DetailViewModel.PLACE_ID_KEY to 5L)),
            ObservePlace(repo),
            DeletePlace(repo, photos),
            OpenNaverSearch(links),
        )

    @Test
    @DisplayName("주소로 맛집을 읽어 보여 준다")
    fun shows() =
        runTest {
            viewModel().state.test { assertEquals("골목 손칼국수", expectMostRecentItem().place?.name) }
        }

    @Test
    @DisplayName("삭제는 '이 맛집을 지울까요?'로 묻고, 지우기를 누르면 사진까지 지우고 알린다")
    fun delete() =
        runTest {
            val vm = viewModel()
            vm.state.test {
                vm.onEvent(DetailEvent.DeleteClicked)
                assertEquals(Notice.DeletePlace, expectMostRecentItem().notice)
                vm.onEvent(DetailEvent.NoticeAnswered(NoticeAction.Confirm))
                assertNull(expectMostRecentItem().notice)
            }
            vm.effects.test { assertEquals(DetailEffect.Deleted, awaitItem()) }
            assertTrue(repo.current.isEmpty())
            assertEquals(listOf(Photo("a.jpg")), photos.deleted)
        }

    @Test
    @DisplayName("취소하면 지우지 않는다")
    fun cancelDelete() =
        runTest {
            val vm = viewModel()
            vm.onEvent(DetailEvent.DeleteClicked)
            vm.onEvent(DetailEvent.NoticeAnswered(NoticeAction.Dismiss))
            assertEquals(1, repo.current.size)
        }

    @Test
    @DisplayName("네이버에서 가게 찾기는 이 맛집으로 네이버 검색을 연다")
    fun naver() =
        runTest {
            val vm = viewModel()
            vm.state.test {
                expectMostRecentItem()
                vm.onEvent(DetailEvent.NaverSearchClicked)
                assertEquals(listOf("골목 손칼국수"), links.searched.map { it.name })
            }
        }
}
