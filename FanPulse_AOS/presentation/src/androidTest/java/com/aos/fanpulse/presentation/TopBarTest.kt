package com.aos.fanpulse.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.aos.fanpulse.presentation.common.CommonTopAppBar
import com.aos.fanpulse.presentation.settings.SettingsLayout
import com.aos.fanpulse.presentation.ui.theme.FanPulseTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class TopBarTest {
    @get:Rule val compose = createComposeRule()

    @Test fun centeredTitleFitsBetweenUnequalActions() {
        val events = mutableListOf<String>()
        compose.setContent {
            FanPulseTheme(darkTheme = true) {
                Box(Modifier.width(320.dp).testTag("bar")) {
                    CommonTopAppBar(
                        isActiveLeftBack = true, onLeftBack = { events.add("back") },
                        isActiveCenterTextTitle = true, centerTextTitle = "아티스트",
                        isActiveRightSearch = true, onRightSearch = { events.add("search") },
                        isActiveRightNotification = true, onRightNotification = { events.add("notifications") }
                    )
                }
            }
        }
        val bar = compose.onNodeWithTag("bar").getUnclippedBoundsInRoot()
        val title = compose.onNodeWithText("아티스트").getUnclippedBoundsInRoot()
        assertEquals((bar.right + bar.left).value, (title.right + title.left).value, 1f)
        listOf("뒤로 가기", "검색", "알림").forEach {
            compose.onNodeWithContentDescription(it).assertWidthIsAtLeast(48.dp)
                .assertHeightIsAtLeast(48.dp).performClick()
        }
        compose.runOnIdle { assertEquals(listOf("back", "search", "notifications"), events) }
    }

    @Test fun largeTypeLeavesRoomForPostActions() {
        val enabled = mutableStateOf(false)
        var sent = false
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.6f)) {
                Box(Modifier.width(320.dp)) {
                    CommonTopAppBar(
                        isActiveLeftTextTitle = true, leftTextTitle = "취소",
                        isActiveCenterTextTitle = true, centerTextTitle = "게시글 작성",
                        isActiveRightTextTitle = true, rightTextTitle = "게시",
                        rightTextEnabled = enabled.value, onRightTextTitle = { sent = true }
                    )
                }
            }
        }
        val title = compose.onNodeWithText("게시글 작성").getUnclippedBoundsInRoot()
        val cancel = compose.onNodeWithText("취소").getUnclippedBoundsInRoot()
        val submit = compose.onNodeWithText("게시").assertIsNotEnabled()
        assertTrue(cancel.right <= title.left && title.right <= submit.getUnclippedBoundsInRoot().left)
        compose.runOnIdle { enabled.value = true }
        submit.assertIsEnabled().performClick()
        compose.runOnIdle { assertTrue(sent) }
    }

    @Test fun searchKeyboardButtonAndClearWorkInDarkMode() {
        val results = mutableListOf<String>()
        compose.setContent {
            FanPulseTheme(darkTheme = true) {
                Box(Modifier.width(320.dp)) {
                    CommonTopAppBar(
                        isActiveLeftBack = true, isActiveSearchFunction = true,
                        onSearchFunction = { results.add(it) }, onSearchCleared = { results.add("clear") }
                    )
                }
            }
        }
        val field = compose.onNode(hasSetTextAction())
        field.performTextInput("아이브")
        field.performImeAction()
        compose.onNodeWithContentDescription("검색").performClick()
        compose.onNodeWithContentDescription("지우기").performClick()
        compose.onNodeWithText("검색어를 입력하세요").assertIsDisplayed()
        compose.runOnIdle { assertEquals(listOf("아이브", "아이브", "clear"), results) }
    }

    @Test fun settingsKeepsBackButtonWhileScrolling() {
        var back = false
        compose.setContent {
            Box(Modifier.size(320.dp)) {
                SettingsLayout({ back = true }) {
                    Spacer(Modifier.height(620.dp))
                    Text("마지막 항목")
                }
            }
        }
        val button = compose.onNodeWithContentDescription("뒤로 가기")
        val before = button.getUnclippedBoundsInRoot()
        compose.onNodeWithText("마지막 항목").performScrollTo().assertIsDisplayed()
        assertEquals(before, button.getUnclippedBoundsInRoot())
        button.performClick()
        compose.runOnIdle { assertTrue(back) }
    }
}
