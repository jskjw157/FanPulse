package com.aos.fanpulse.presentation.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.aos.fanpulse.domain.model.NewsDetail
import com.aos.fanpulse.domain.model.Post
import com.aos.fanpulse.domain.model.User
import com.aos.fanpulse.presentation.common.MediaArtwork
import com.aos.fanpulse.presentation.community.PostArtwork
import com.aos.fanpulse.presentation.ui.theme.FanPulseTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class HeadlineCardTest {
    @get:Rule val compose = createComposeRule()

    @Test fun longTitleIsVisibleAndCardOpensArticle() {
        val article = NewsDetail(
            "news", "artist", "연말 콘서트에서 공개한 새로운 무대와 팬들의 이야기", "",
            null, "FanPulse", null, "TOUR", 0, "2026-12-25", ""
        )
        var opened = false
        compose.setContent {
            FanPulseTheme(darkTheme = true) {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.4f)) {
                    Box(Modifier.width(320.dp)) { HeadlineCard(article) { opened = true } }
                }
            }
        }
        val title = compose.onNodeWithText(article.title, useUnmergedTree = true)
        title.assertIsDisplayed()
        compose.onNodeWithText("주요 뉴스").performClick()
        compose.runOnIdle { assertTrue(opened) }
    }

    @Test fun postWithoutPhotosUsesTheNewsCover() {
        val post = Post(
            "post", User("author", null, "작성자", null), "All", "본문",
            emptyList(), emptyList(), 0L, 0, 0, 0, false, false
        )
        val showPost = mutableStateOf(false)
        compose.setContent {
            Box(Modifier.width(280.dp)) {
                if (showPost.value) PostArtwork(post, Modifier.testTag("post"))
                else MediaArtwork(null, Modifier.width(280.dp).height(96.dp).testTag("news"))
            }
        }
        val news = compose.onNodeWithTag("news").captureToImage().toPixelMap()
        compose.runOnIdle { showPost.value = true }
        val cover = compose.onNodeWithTag("post").captureToImage().toPixelMap()
        assertEquals(news.width, cover.width)
        assertEquals(news.height, cover.height)
        assertTrue(cover[8, 8] != cover[cover.width - 8, cover.height - 8])
        for (y in 0 until cover.height step 8) {
            for (x in 0 until cover.width step 8) {
                assertEquals("Artwork at ($x, $y)", news[x, y], cover[x, y])
            }
        }
    }
}
