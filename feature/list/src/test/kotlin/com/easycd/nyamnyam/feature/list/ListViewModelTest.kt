package com.easycd.nyamnyam.feature.list

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.easycd.nyamnyam.domain.model.Category
import com.easycd.nyamnyam.domain.model.PlaceId
import com.easycd.nyamnyam.domain.model.PlaceSort
import com.easycd.nyamnyam.domain.model.Rating
import com.easycd.nyamnyam.domain.model.RegionFilter
import com.easycd.nyamnyam.domain.state.PlaceFilterHolder
import com.easycd.nyamnyam.domain.usecase.ObservePlaces
import com.easycd.nyamnyam.domain.usecase.ObserveRegionChips
import com.easycd.nyamnyam.testing.BUSAN
import com.easycd.nyamnyam.testing.FakePlaceRepository
import com.easycd.nyamnyam.testing.MAPO_YEONNAM
import com.easycd.nyamnyam.testing.MainDispatcherExtension
import com.easycd.nyamnyam.testing.SEONGDONG
import com.easycd.nyamnyam.testing.T0
import com.easycd.nyamnyam.testing.place
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ListViewModelTest {
    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val sample =
        listOf(
            place(1, "골목 손칼국수", Category.KOREAN, MAPO_YEONNAM, rating = Rating(3, 3, 3), createdAt = T0),
            place(2, "성수 양꼬치", Category.CHINESE, SEONGDONG, rating = Rating(5, 5, 5), createdAt = T0.plusSeconds(10)),
            place(3, "광안 바다횟집", Category.ETC, BUSAN, rating = Rating(4, 4, 4), createdAt = T0.plusSeconds(20)),
        )

    private fun viewModel(
        repo: FakePlaceRepository = FakePlaceRepository(sample),
        filter: PlaceFilterHolder = PlaceFilterHolder(),
        handle: SavedStateHandle = SavedStateHandle(),
    ) = ListViewModel(ObservePlaces(repo), ObserveRegionChips(repo), filter, handle)

    @Test
    @DisplayName("처음엔 전체를 최신순으로 보여 준다")
    fun newestFirst() =
        runTest {
            viewModel().state.test {
                val state = expectMostRecentItem()
                assertEquals(listOf("광안 바다횟집", "성수 양꼬치", "골목 손칼국수"), state.places.map { it.name })
                assertTrue(state.hasAnyPlace)
                assertFalse(state.showEmpty)
            }
        }

    @Test
    @DisplayName("지역과 종류를 함께 걸고, 정렬을 바꾸면 평균 높은 순이 된다")
    fun filters() =
        runTest {
            val vm = viewModel()
            vm.state.test {
                vm.onEvent(ListEvent.RegionPicked(RegionFilter.Sido("서울")))
                vm.onEvent(ListEvent.CategoryPicked(Category.CHINESE))
                assertEquals(listOf("성수 양꼬치"), expectMostRecentItem().places.map { it.name })

                vm.onEvent(ListEvent.FilterCleared)
                vm.onEvent(ListEvent.SortToggled)
                val sorted = expectMostRecentItem()
                assertEquals(PlaceSort.TOP_RATED, sorted.filter.sort)
                assertEquals(listOf("성수 양꼬치", "광안 바다횟집", "골목 손칼국수"), sorted.places.map { it.name })
            }
        }

    @Test
    @DisplayName("조건에 맞는 곳이 없으면 '조건에 맞는 맛집이 없어요'를 보여 준다")
    fun noResult() =
        runTest {
            val vm = viewModel()
            vm.state.test {
                vm.onEvent(ListEvent.RegionPicked(RegionFilter.Sido("서울")))
                vm.onEvent(ListEvent.CategoryPicked(Category.WESTERN))
                val state = expectMostRecentItem()
                assertTrue(state.showNoResult)
                assertFalse(state.showEmpty)
            }
        }

    @Test
    @DisplayName("저장한 곳이 없으면 '첫 맛집 추가' 안내만 보여 준다")
    fun empty() =
        runTest {
            viewModel(repo = FakePlaceRepository()).state.test {
                val state = expectMostRecentItem()
                assertTrue(state.showEmpty)
                assertFalse(state.showNoResult)
            }
        }

    @Test
    @DisplayName("찾기에서 고른 지역은 칩 맨 앞에 붙는다")
    fun selectedRegionChip() =
        runTest {
            val filter = PlaceFilterHolder().apply { setRegion(RegionFilter.Dong("서울", "마포구", "연남동")) }
            viewModel(filter = filter).state.test {
                assertEquals(RegionFilter.Dong("서울", "마포구", "연남동"), expectMostRecentItem().regionChips.first())
            }
        }

    @Test
    @DisplayName("새로 저장한 맛집이 조건에 걸려 안 보이면 조건을 풀고 반짝인 뒤 지운다")
    fun highlight() =
        runTest {
            val filter = PlaceFilterHolder().apply { setCategory(Category.ETC) }
            val handle = SavedStateHandle(mapOf(ListViewModel.HIGHLIGHT_KEY to 2L))
            val repo =
                FakePlaceRepository(
                    sample.map {
                        if (it.id.value ==
                            2L
                        ) {
                            it.copy(createdAt = T0.plusSeconds(99))
                        } else {
                            it
                        }
                    },
                )
            val vm = viewModel(repo = repo, filter = filter, handle = handle)
            vm.state.test {
                val state = expectMostRecentItem()
                assertEquals(PlaceId(2), state.highlight)
                assertEquals(PlaceId(2), state.places.first().id)
                assertNull(state.filter.category)

                vm.onEvent(ListEvent.HighlightShown)
                assertNull(expectMostRecentItem().highlight)
            }
        }
}
