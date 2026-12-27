package com.aos.fanpulse.presentation.community

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.aos.fanpulse.domain.model.Comment
import com.aos.fanpulse.domain.model.Post
import com.aos.fanpulse.domain.model.User
import com.aos.fanpulse.presentation.ui.theme.FanPulseTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PostContrastTest {
    @get:Rule val compose = createComposeRule()

    private val post = Post(
        id = "post", author = User("user", null, "작성자", null),
        targetArtist = "All", content = "게시글 본문입니다", imageUrls = emptyList(),
        tags = emptyList(), createdAt = 0L, likeCount = 12, commentCount = 3,
        shareCount = 4, isLikedByMe = false, isBookmarkedByMe = false
    )

    @Test fun darkMode() = checkPost(dark = true)
    @Test fun lightMode() = checkPost(dark = false)

    private fun checkPost(dark: Boolean) {
        compose.setContent {
            FanPulseTheme(darkTheme = dark, dynamicColor = false) {
                Surface {
                    Column(Modifier.background(Color.White)) {
                        CommunityItem(post, {}, {}, {})
                    }
                }
            }
        }
        assertReadable(post.content)
        assertReadable(post.author.nickname)
        assertReadable("12")
    }

    @Test fun detailAndCommentInDarkMode() {
        val comment = Comment("1", post.id, "user", "댓글 내용", "APPROVED", null, "2026-01-01")
        compose.setContent {
            FanPulseTheme(darkTheme = true, dynamicColor = true) {
                CommunityDetailContent(
                    state = CommunityDetailContract.State(
                        post = post, comments = listOf(comment), commentInput = "댓글 초안"
                    ),
                    onCommentChange = {}, onSendComment = {}, topBar = {}
                )
            }
        }
        assertReadable(post.content)
        assertReadable("댓글 1")
        assertReadable(comment.content)
        assertReadable("댓글 초안")
    }

    // A semantics-only check also passes for white text drawn on white.
    private fun assertReadable(text: String) {
        val pixels = compose.onNodeWithText(text, useUnmergedTree = true)
            .captureToImage().toPixelMap()
        var darkest = 1f
        var lightest = 0f
        // Ignore the outline of editable fields when checking their text.
        val inset = pixels.height / 5
        val sideInset = minOf(inset, pixels.width / 8)
        for (y in inset until pixels.height - inset) {
            for (x in sideInset until pixels.width - sideInset) {
                val luminance = pixels[x, y].luminance()
                darkest = minOf(darkest, luminance)
                lightest = maxOf(lightest, luminance)
            }
        }
        val contrast = (lightest + 0.05f) / (darkest + 0.05f)
        assertTrue("Insufficient contrast for '$text' ($contrast)", contrast >= 4.5f)
    }
}
