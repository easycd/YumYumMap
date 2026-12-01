package com.easycd.nyamnyam.feature.share

import app.cash.turbine.test
import com.easycd.nyamnyam.core.ui.notice.Notice
import com.easycd.nyamnyam.core.ui.notice.NoticeAction
import com.easycd.nyamnyam.domain.model.Category
import com.easycd.nyamnyam.domain.model.RegionFilter
import com.easycd.nyamnyam.domain.model.ShareContent
import com.easycd.nyamnyam.domain.port.ShareIds
import com.easycd.nyamnyam.domain.state.PlaceFilterHolder
import com.easycd.nyamnyam.domain.usecase.BuildShareList
import com.easycd.nyamnyam.domain.usecase.FormatShare
import com.easycd.nyamnyam.domain.usecase.ObserveRegionTree
import com.easycd.nyamnyam.domain.usecase.ObserveSettings
import com.easycd.nyamnyam.domain.usecase.RememberShareFormat
import com.easycd.nyamnyam.domain.usecase.SendShare
import com.easycd.nyamnyam.testing.FakeChannel
import com.easycd.nyamnyam.testing.FakePlaceRepository
import com.easycd.nyamnyam.testing.FakeSettingsStore
import com.easycd.nyamnyam.testing.FakeTextFormatter
import com.easycd.nyamnyam.testing.MAPO_YEONNAM
import com.easycd.nyamnyam.testing.MainDispatcherExtension
import com.easycd.nyamnyam.testing.T0
import com.easycd.nyamnyam.testing.place
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class ShareViewModelTest {
    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val many =
        (1..53L).map {
            place(
                it,
                "맛집 $it",
                Category.KOREAN,
                MAPO_YEONNAM,
                createdAt = T0.plusSeconds(it),
            )
        }
    private val kakao = FakeChannel(ShareIds.CHANNEL_KAKAOTALK, available = false)
    private val clipboard = FakeChannel(ShareIds.CHANNEL_CLIPBOARD)
    private val settings = FakeSettingsStore()
    private val filter = PlaceFilterHolder()

    private fun viewModel(repo: FakePlaceRepository = FakePlaceRepository(many)): ShareViewModel {
        val format = FormatShare(setOf(FakeTextFormatter(ShareIds.FORMAT_TEXT)))
        return ShareViewModel(
            ObserveRegionTree(repo),
            BuildShareList(repo),
            format,
            SendShare(setOf(kakao, clipboard), format),
            ObserveSettings(settings),
            RememberShareFormat(settings),
            filter,
        )
    }

    @Test
    @DisplayName("목록에서 보던 지역이 미리 골라져 있고 미리보기가 만들어진다")
    fun preselected() =
        runTest {
            filter.setRegion(RegionFilter.Sigungu("서울", "마포구"))
            val state = viewModel().state.value
            assertEquals(RegionFilter.Sigungu("서울", "마포구"), state.region)
            assertEquals(53, state.total)
            assertIs<ShareContent.Text>(state.preview)
        }

    @Test
    @DisplayName("50곳을 넘으면 묻고, 50곳 보내기를 누르면 최신순 50곳만 글로 복사한다")
    fun overLimit() =
        runTest {
            val vm = viewModel()
            vm.onEvent(ShareEvent.WholeClicked(RegionFilter.Sido("서울")))
            vm.onEvent(ShareEvent.CopyText)
            assertEquals(Notice.OverLimit(53), vm.state.value.notice)
            vm.effects.test {
                vm.onEvent(ShareEvent.NoticeAnswered(NoticeAction.Confirm))
                assertEquals(ShareEffect.Copied, awaitItem())
            }
            val text = (clipboard.sent.single() as ShareContent.Text).text
            assertEquals(50, text.lines().size)
            assertTrue(text.startsWith("맛집 53"))
        }

    @Test
    @DisplayName("카카오톡이 없으면 '카카오톡이 없어요', 글로 복사를 누르면 복사한다")
    fun noKakao() =
        runTest {
            val vm = viewModel(FakePlaceRepository(many.take(3)))
            vm.onEvent(ShareEvent.WholeClicked(RegionFilter.Sido("서울")))
            vm.onEvent(ShareEvent.SendKakao)
            assertEquals(Notice.KakaoTalkMissing, vm.state.value.notice)
            vm.onEvent(ShareEvent.NoticeAnswered(NoticeAction.Confirm))
            assertEquals(1, clipboard.sent.size)
        }

    @Test
    @DisplayName("지역 목록은 시·도 → 시·군·구로 들어가고, 동을 누르면 고른다")
    fun drill() =
        runTest {
            val vm = viewModel()
            vm.onEvent(ShareEvent.RegionRowClicked)
            val sido =
                vm.state.value.levelNodes
                    .single()
            vm.onEvent(ShareEvent.NodeClicked(sido))
            val sigungu =
                vm.state.value.levelNodes
                    .single()
            vm.onEvent(ShareEvent.NodeClicked(sigungu))
            vm.onEvent(
                ShareEvent.NodeClicked(
                    vm.state.value.levelNodes
                        .single(),
                ),
            )
            assertEquals(RegionFilter.Dong("서울", "마포구", "연남동"), vm.state.value.region)
        }

    @Test
    @DisplayName("고른 모양은 다음에 열 때 먼저 골라져 있다")
    fun remembersFormat() =
        runTest {
            viewModel().onEvent(ShareEvent.FormatPicked(ShareIds.FORMAT_CARD_IMAGE))
            assertEquals(ShareIds.FORMAT_CARD_IMAGE, settings.current.lastShareFormat)
            assertEquals(ShareIds.FORMAT_CARD_IMAGE, viewModel().state.value.format)
        }
}
