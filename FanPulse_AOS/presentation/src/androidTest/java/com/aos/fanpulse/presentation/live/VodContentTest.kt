package com.aos.fanpulse.presentation.live

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.aos.fanpulse.domain.model.StreamingEventDetail
import com.aos.fanpulse.domain.model.StreamingEventItem
import com.aos.fanpulse.presentation.ui.theme.FanPulseTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class VodContentTest {
    @get:Rule val compose = createComposeRule()

    private val first = StreamingEventItem(
        "1", "첫 영상", "a", "아티스트", null, "ENDED", "2026-11-26T10:01:13Z", null, 472514
    )

    @Test fun narrowListKeepsTitleSpaceAndOpensCorrectVideo() {
        val next = first.copy(id = "2", title = "두 번째 무대 영상과 콘서트 비하인드", viewerCount = 402332)
        var opened = ""
        compose.setContent {
            FanPulseTheme(darkTheme = true) {
                Box(Modifier.width(320.dp)) {
                    VodContent(
                        LiveContract.LiveState(streamingEventItem = listOf(first, next)),
                        onSearch = {}, onNotifications = {}, onRetry = {}, onOpen = { opened = it }
                    )
                }
            }
        }
        compose.onAllNodesWithText(first.title).assertCountEquals(1)
        compose.onNodeWithText(first.scheduledAt, substring = true).assertDoesNotExist()
        compose.onNodeWithText("402,332").assertIsDisplayed()
        val title = compose.onNodeWithText(next.title, useUnmergedTree = true)
        val bounds = title.getUnclippedBoundsInRoot()
        assertTrue(bounds.right - bounds.left > 120.dp)
        compose.onNodeWithText(next.title).performClick()
        compose.runOnIdle { assertEquals(next.id, opened) }
    }

    @Test fun endedVideoShowsDescriptionWithoutLiveChatOrNullText() {
        val detail = StreamingEventDetail(
            first.id, first.title, "공연 소개", first.artistId, first.artistName, null, null,
            first.status, first.scheduledAt, null, null, first.viewerCount, first.scheduledAt
        )
        compose.setContent {
            FanPulseTheme(darkTheme = false) {
                VodDetailContent(
                    LiveDetailContract.LiveDetailState(streamingEventDetailItem = detail),
                    onBackClick = {}, onRetry = {}
                )
            }
        }
        compose.onNodeWithText(first.title).assertIsDisplayed()
        compose.onNodeWithText("공연 소개").assertIsDisplayed()
        compose.onNodeWithText("실시간 채팅").assertDoesNotExist()
        compose.onNodeWithText("null", substring = true).assertDoesNotExist()
    }
}
