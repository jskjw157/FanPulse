package com.aos.fanpulse.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.aos.fanpulse.domain.model.Post
import com.aos.fanpulse.domain.model.User
import com.aos.fanpulse.presentation.community.ArtistSelector
import com.aos.fanpulse.presentation.community.CommunityItem
import com.aos.fanpulse.presentation.my.MyContract
import com.aos.fanpulse.presentation.my.ProfileCard
import com.aos.fanpulse.presentation.ui.theme.FanPulseTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FeedAppearanceTest {
    @get:Rule val compose = createComposeRule()

    @Test fun largeTextDoesNotPushBookmarkOffCard() {
        val events = mutableListOf<String>()
        val post = Post(
            "1", User("user", null, "작성자", null), "All", "게시글", emptyList(), emptyList(),
            0L, 123456, 12345, 1234, false, false
        )
        compose.setContent {
            FanPulseTheme(darkTheme = true) {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.4f)) {
                    Box(Modifier.width(320.dp)) {
                        CommunityItem(post, { events.add("open") }, { events.add("like") }, { events.add("save") })
                    }
                }
            }
        }
        compose.onNodeWithContentDescription("저장").assertIsDisplayed().performClick()
        compose.onNodeWithContentDescription("좋아요").performClick()
        compose.onNodeWithText("게시글").performClick()
        compose.runOnIdle { assertEquals(listOf("save", "like", "open"), events) }
    }

    @Test fun missingProfileFieldsDoNotRenderNullOrDisableEditing() {
        var edited = false
        compose.setContent {
            FanPulseTheme(darkTheme = false) {
                ProfileCard(MyContract.State()) { edited = true }
            }
        }
        compose.onNodeWithText("null", substring = true).assertDoesNotExist()
        compose.onNodeWithText("닉네임 설정").performClick()
        compose.runOnIdle { assertEquals(true, edited) }
    }

    @Test fun artistFilterOpensFromItsLabel() {
        var opened = false
        compose.setContent {
            FanPulseTheme(darkTheme = true) {
                ArtistSelector("ALL", 2) { opened = true }
            }
        }
        compose.onNodeWithText("전체 아티스트").performClick()
        compose.runOnIdle { assertEquals(true, opened) }
    }
}
