package com.easycd.nyamnyam.feature.edit

import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.easycd.nyamnyam.core.ui.theme.NyamTheme
import com.easycd.nyamnyam.domain.model.Photo
import com.easycd.nyamnyam.domain.model.PlaceDraft
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** 기기 화면 테스트: 추가 화면을 상태만 넣어 그리고 눌러 본다. */
@RunWith(AndroidJUnit4::class)
class EditScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val events = mutableListOf<EditEvent>()

    private fun show(state: EditUiState) =
        rule.setContent {
            NyamTheme { EditScreen(state, onEvent = { events += it }, onAddPhoto = {}) }
        }

    @Test
    fun newPlaceShowsAddTitleAndSaves() {
        show(EditUiState(loaded = true))

        rule.onNodeWithText(context.getString(R.string.edit_title_add)).assertExists()
        rule
            .onNodeWithText(
                context.getString(R.string.edit_save),
                useUnmergedTree = true,
            ).performScrollTo()
            .performClick()

        assertTrue(EditEvent.SaveClicked in events)
    }

    @Test
    fun emptyNameShowsError() {
        show(EditUiState(loaded = true, nameError = true, addressError = true))

        rule.onNodeWithText(context.getString(R.string.edit_name_error)).assertExists()
        rule.onNodeWithText(context.getString(R.string.edit_address_error)).assertExists()
    }

    @Test
    fun findingShowsHint() {
        show(EditUiState(loaded = true, finding = true))

        rule.onNodeWithText(context.getString(R.string.edit_hint_finding)).assertExists()
    }

    @Test
    fun closeAsksViewModel() {
        show(EditUiState(loaded = true))

        rule.onNodeWithContentDescription(context.getString(R.string.edit_close_cd)).performClick()

        assertTrue(EditEvent.CloseRequested in events)
    }

    @Test
    fun koreanTextGoesIntoName() {
        show(EditUiState(loaded = true))

        // 맨 위 입력 칸이 가게 이름이다.
        rule.onAllNodes(hasSetTextAction())[0].performTextInput("골목 손칼국수")

        assertTrue(EditEvent.NameChanged("골목 손칼국수") in events)
    }

    @Test
    fun tabletopKeepsPhotosOnTopAndSaveBelow() {
        rule.setContent {
            NyamTheme { TabletopEditScreen(EditUiState(loaded = true), onEvent = { events += it }, onAddPhoto = {}) }
        }

        val photos = rule.onNodeWithText(context.getString(R.string.edit_photos)).fetchSemanticsNode().boundsInRoot
        val name = rule.onNodeWithText(context.getString(R.string.edit_name)).fetchSemanticsNode().boundsInRoot
        assertTrue(photos.top < name.top)
        rule
            .onNodeWithText(
                context.getString(R.string.edit_save),
                useUnmergedTree = true,
            ).performScrollTo()
            .performClick()
        assertTrue(EditEvent.SaveClicked in events)
    }

    @Test
    fun tappingPhotoMakesItCoverInsteadOfDeleting() {
        val photos = listOf(Photo("a.jpg"), Photo("b.jpg"), Photo("c.jpg"))
        show(EditUiState(loaded = true, draft = PlaceDraft(photos = photos)))

        rule
            .onNodeWithContentDescription(context.getString(R.string.edit_photo_cd, 3))
            .performScrollTo()
            .performClick()

        assertTrue(EditEvent.PhotoMoved(2, 0) in events)
        assertTrue(events.none { it is EditEvent.PhotoRemoved })
    }
}
