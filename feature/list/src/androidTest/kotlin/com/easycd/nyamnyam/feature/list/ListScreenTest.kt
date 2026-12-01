package com.easycd.nyamnyam.feature.list

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.easycd.nyamnyam.core.ui.theme.NyamTheme
import com.easycd.nyamnyam.domain.model.PlaceId
import com.easycd.nyamnyam.testing.place
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** 기기 화면 테스트: 목록 화면을 상태만 넣어 그리고 눌러 본다. */
@RunWith(AndroidJUnit4::class)
class ListScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val events = mutableListOf<ListEvent>()
    private val opened = mutableListOf<PlaceId>()
    private var added = 0

    private val actions =
        ListActions(
            openPlace = { opened += it },
            share = {},
            settings = {},
            search = {},
            add = { added++ },
        )

    private fun show(state: ListUiState) =
        rule.setContent {
            NyamTheme { ListScreen(state, onEvent = { events += it }, actions = actions) }
        }

    @Test
    fun emptyListShowsGuideAndAddButton() {
        show(ListUiState(loading = false, hasAnyPlace = false))

        rule.onNodeWithText(context.getString(R.string.list_empty_title)).assertExists()
        rule.onNodeWithText(context.getString(R.string.list_empty_add)).performClick()

        assertEquals(1, added)
    }

    @Test
    fun tappingCardOpensThatPlace() {
        val first = place(id = 7, name = "Card One")
        show(ListUiState(loading = false, hasAnyPlace = true, places = listOf(first, place(id = 8, name = "Card Two"))))

        rule.onNodeWithText("Card One", useUnmergedTree = true).performClick()

        assertEquals(listOf(PlaceId(7)), opened)
    }

    @Test
    fun sortButtonAsksToToggle() {
        show(ListUiState(loading = false, hasAnyPlace = true, places = listOf(place(id = 1, name = "Only"))))

        rule.onNodeWithText(context.getString(R.string.list_sort_newest), useUnmergedTree = true).performClick()

        assertTrue(ListEvent.SortToggled in events)
    }

    @Test
    fun noResultOffersToClearFilter() {
        show(ListUiState(loading = false, hasAnyPlace = true, places = emptyList()))

        rule.onNodeWithText(context.getString(R.string.list_no_result_title)).assertExists()
        rule.onNodeWithText(context.getString(R.string.list_clear_filter), useUnmergedTree = true).performClick()

        assertTrue(ListEvent.FilterCleared in events)
    }
}
