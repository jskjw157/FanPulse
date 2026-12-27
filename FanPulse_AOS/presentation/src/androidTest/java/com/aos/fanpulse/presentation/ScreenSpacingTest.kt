package com.aos.fanpulse.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.aos.fanpulse.domain.model.SearchLiveItem
import com.aos.fanpulse.domain.model.SearchNewsItem
import com.aos.fanpulse.presentation.common.CommonTopAppBar
import com.aos.fanpulse.presentation.common.ScreenPadding
import com.aos.fanpulse.presentation.home.HomeSectionHeader
import com.aos.fanpulse.presentation.search.SearchContent
import com.aos.fanpulse.presentation.search.SearchContract
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ScreenSpacingTest {
    @get:Rule
    val compose = createComposeRule()

    private fun assertDp(expected: Dp, actual: Dp) =
        assertEquals(expected.value, actual.value, 1f)

    @Test
    fun logoAndSectionShareStartAndActionEndsAtContentEdge() {
        compose.setContent {
            Column(Modifier.width(320.dp).testTag("screen")) {
                CommonTopAppBar(
                    isActiveLeftImage = true, isActiveRightSearch = true,
                    isActiveRightNotification = true, isActiveRightMenu = true
                )
                Box(Modifier.padding(horizontal = ScreenPadding)) {
                    HomeSectionHeader("한국 인기 차트", "전체보기") {}
                }
            }
        }
        val screen = compose.onNodeWithTag("screen").getUnclippedBoundsInRoot()
        val logo = compose.onNodeWithContentDescription("FanPulse").getUnclippedBoundsInRoot()
        val title = compose.onNodeWithText("한국 인기 차트").getUnclippedBoundsInRoot()
        val action = compose.onNodeWithText("전체보기").getUnclippedBoundsInRoot()
        assertDp(16.dp, logo.left - screen.left)
        assertDp(logo.left, title.left)
        assertDp(16.dp, screen.right - action.right)
    }

    @Test
    fun detailTitleIsCenteredWithOnlyBackButton() {
        compose.setContent {
            Box(Modifier.width(320.dp).testTag("screen")) {
                CommonTopAppBar(
                    isActiveLeftBack = true,
                    isActiveCenterTextTitle = true,
                    centerTextTitle = "설정"
                )
            }
        }
        val screen = compose.onNodeWithTag("screen").getUnclippedBoundsInRoot()
        val title = compose.onNodeWithText("설정").getUnclippedBoundsInRoot()
        assertDp(title.left - screen.left, screen.right - title.right)
    }

    @Test
    fun searchCardsHaveOneOuterMarginAndOneGap() {
        val news = SearchNewsItem("1", "첫 기사", null, "뉴스룸", "2026-01-01T00:00:00Z")
        compose.setContent {
            Box(Modifier.width(320.dp).testTag("screen")) {
                SearchContent(
                    state = SearchContract.SearchState(
                        query = "기사",
                        newsItems = listOf(news, news.copy(id = "2", title = "다음 기사")),
                        liveItems = listOf(
                            SearchLiveItem("3", "팬미팅", "1", "아티스트", null, "LIVE", null)
                        )
                    ),
                    onBackClick = {}, onSearch = {}, onSearchCleared = {},
                    onDeleteAll = {}, onDeleteTag = {}, goNewsScreen = {}, goLiveScreen = {}
                )
            }
        }
        val screen = compose.onNodeWithTag("screen").getUnclippedBoundsInRoot()
        val heading = compose.onNodeWithText("뉴스").getUnclippedBoundsInRoot()
        val first = compose.onNodeWithText("첫 기사").getUnclippedBoundsInRoot()
        val next = compose.onNodeWithText("다음 기사").getUnclippedBoundsInRoot()
        val field = compose.onNode(hasSetTextAction()).getUnclippedBoundsInRoot()
        assertDp(first.right, field.right)
        assertDp(16.dp, first.left - screen.left)
        assertDp(16.dp, screen.right - first.right)
        assertDp(heading.left, first.left)
        assertDp(12.dp, next.top - first.bottom)
        compose.onNodeWithText("아티스트").assertExists()
        compose.onNodeWithText("null", substring = true).assertDoesNotExist()
    }
}
