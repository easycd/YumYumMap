package com.easycd.nyamnyam.feature.search

import app.cash.turbine.test
import com.easycd.nyamnyam.domain.model.Category
import com.easycd.nyamnyam.domain.model.RegionFilter
import com.easycd.nyamnyam.domain.state.PlaceFilterHolder
import com.easycd.nyamnyam.domain.usecase.ObserveCategoryCounts
import com.easycd.nyamnyam.domain.usecase.ObserveRegionTree
import com.easycd.nyamnyam.domain.usecase.SearchPlacesByName
import com.easycd.nyamnyam.testing.BUSAN
import com.easycd.nyamnyam.testing.FakePlaceRepository
import com.easycd.nyamnyam.testing.MAPO_SEOGYO
import com.easycd.nyamnyam.testing.MAPO_YEONNAM
import com.easycd.nyamnyam.testing.MainDispatcherExtension
import com.easycd.nyamnyam.testing.SEONGDONG
import com.easycd.nyamnyam.testing.place
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SearchViewModelTest {
    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val repo =
        FakePlaceRepository(
            listOf(
                place(1, "골목 손칼국수", Category.KOREAN, MAPO_YEONNAM),
                place(2, "화덕피자 온도", Category.WESTERN, MAPO_SEOGYO),
                place(3, "성수 양꼬치", Category.CHINESE, SEONGDONG),
                place(4, "광안 바다횟집", Category.ETC, BUSAN),
            ),
        )
    private val filter = PlaceFilterHolder()

    private fun viewModel() =
        SearchViewModel(ObserveRegionTree(repo), SearchPlacesByName(repo), ObserveCategoryCounts(repo), filter)

    @Test
    @DisplayName("지역: 시·도 → 시·군·구로 들어가고 동을 누르면 그 동으로 거르고 닫힌다")
    fun regionDrill() =
        runTest {
            val vm = viewModel()
            vm.state.test {
                val seoul = expectMostRecentItem().levelNodes.first { it.name == "서울" }
                assertFalse(vm.onEvent(SearchEvent.NodeClicked(seoul)))
                val mapo = expectMostRecentItem().levelNodes.first { it.name == "마포구" }
                assertFalse(vm.onEvent(SearchEvent.NodeClicked(mapo)))
                val dong = expectMostRecentItem().levelNodes.first { it.name == "연남동" }
                assertTrue(vm.onEvent(SearchEvent.NodeClicked(dong)))
                assertEquals(RegionFilter.Dong("서울", "마포구", "연남동"), filter.flow.value.region)
            }
        }

    @Test
    @DisplayName("지역 이름 일부만 적어도 맞는 지역이 남는다")
    fun regionQuery() =
        runTest {
            val vm = viewModel()
            vm.state.test {
                vm.onEvent(SearchEvent.QueryChanged("성수"))
                assertEquals(listOf("성수동"), expectMostRecentItem().regionMatches.map { it.name })
            }
        }

    @Test
    @DisplayName("가게 이름으로 찾고, 음식 종류는 맛집이 있는 종류만 나온다")
    fun nameAndCategory() =
        runTest {
            val vm = viewModel()
            vm.state.test {
                vm.onEvent(SearchEvent.ModePicked(SearchMode.NAME))
                vm.onEvent(SearchEvent.QueryChanged("칼국수"))
                assertEquals(listOf("골목 손칼국수"), expectMostRecentItem().names.map { it.name })
                vm.onEvent(SearchEvent.ModePicked(SearchMode.CATEGORY))
                assertEquals(4, expectMostRecentItem().categories.size)
            }
            assertTrue(vm.onEvent(SearchEvent.CategoryChosen(Category.CHINESE)))
            assertEquals(Category.CHINESE, filter.flow.value.category)
        }
}
