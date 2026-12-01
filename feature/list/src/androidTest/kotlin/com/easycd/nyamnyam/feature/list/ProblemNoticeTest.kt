package com.easycd.nyamnyam.feature.list

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.easycd.nyamnyam.core.ui.component.LocalToastState
import com.easycd.nyamnyam.core.ui.component.ToastHost
import com.easycd.nyamnyam.core.ui.component.ToastKind
import com.easycd.nyamnyam.core.ui.component.ToastState
import com.easycd.nyamnyam.core.ui.notice.Notice
import com.easycd.nyamnyam.core.ui.notice.NoticeAction
import com.easycd.nyamnyam.core.ui.notice.NoticeDialog
import com.easycd.nyamnyam.core.ui.theme.NyamTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.easycd.nyamnyam.core.ui.R as UiR

/** 기기 테스트: 예상하지 못한 오류는 창이 아니라 위에서 뜨는 '문제' 알림으로 보인다(기술서 9장). */
@RunWith(AndroidJUnit4::class)
class ProblemNoticeTest {
    @get:Rule
    val rule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun unexpectedErrorShowsProblemToastInsteadOfDialog() {
        val toast = ToastState()
        val answers = mutableListOf<NoticeAction>()
        rule.setContent {
            NyamTheme {
                CompositionLocalProvider(LocalToastState provides remember { toast }) {
                    Box {
                        NoticeDialog(Notice.Error) { answers += it }
                        ToastHost(toast)
                    }
                }
            }
        }

        rule.onNodeWithText(context.getString(UiR.string.error_unknown)).assertExists()
        rule.onNodeWithText(context.getString(UiR.string.notice_error_title)).assertDoesNotExist()
        assertEquals(ToastKind.Problem, toast.kind)
        assertEquals(listOf(NoticeAction.Dismiss), answers)
    }
}
