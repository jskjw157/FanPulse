package com.aos.fanpulse.presentation.artist

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.aos.fanpulse.domain.model.*
import com.aos.fanpulse.presentation.artist.ArtistDetailContract.ArtistDetailState
import com.aos.fanpulse.presentation.ui.theme.FanPulseTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ArtistContentTest {
    @get:Rule val compose = createComposeRule()
    private val label = ArtistLabel("에스파", ArtistCategory.GIRL_GROUP)
    private val profile = ArtistDetail.EMPTY.copy(id = "a", name = "aespa", label = label)

    @Test fun filtersAndOpensCorrectArtistWithoutProfilePhotos() {
        var selected = ""
        val first = Artist("a", "aespa", null, null, null, false, label)
        val second = first.copy(id = "b", name = "TXT", label = ArtistLabel("투모로우바이투게더", ArtistCategory.BOY_GROUP))
        compose.setContent {
            FanPulseTheme(darkTheme = true) {
                Box(Modifier.width(320.dp)) {
                    androidx.compose.foundation.layout.Column {
                        ArtistList(ArtistContract.ArtistState(listOf(first, second)), {}, { selected = it })
                    }
                }
            }
        }
        compose.onNodeWithText("보이그룹").performClick()
        compose.onNodeWithText("aespa").assertDoesNotExist()
        compose.onNodeWithText("TXT").performClick()
        assertEquals("b", selected)
    }

    @Test fun missingPhotoAndFailedIntroductionKeepServerFieldsReadableAndRetryable() {
        var retried = false
        val state = ArtistDetailState(
            artistDetail = profile.copy(agency = "소속사 예시", members = listOf("가", "나")),
            introductionFailed = true
        )
        compose.setContent {
            FanPulseTheme(darkTheme = true) {
                ArtistDetailContent(state, {}, { retried = true }, {}, {})
            }
        }
        compose.onNodeWithText("aespa").assertIsDisplayed()
        compose.onNodeWithText("소속사 예시").assertIsDisplayed()
        compose.onNodeWithText("가 · 나").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("데뷔일").assertDoesNotExist()
        compose.onNodeWithText("다시 시도").performScrollTo().performClick()
        assertEquals(true, retried)
    }

    @Test fun publicIntroductionIncludesAttributionAndNewsOpensById() {
        var opened = ""
        val state = ArtistDetailState(
            artistDetail = profile,
            introduction = ArtistIntroduction("공개 소개", "https://ko.wikipedia.org/wiki/Aespa"),
            newsItems = listOf(NewsItem("n", "a", "공연 소식", null, null, "TOUR", "2026-12-20"))
        )
        compose.setContent {
            FanPulseTheme(darkTheme = false) { ArtistDetailContent(state, {}, {}, {}, { opened = it }) }
        }
        compose.onNodeWithText("공개 소개").assertIsDisplayed()
        compose.onNodeWithText("위키백과 원문 및 기여자").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("관련 뉴스").performClick()
        compose.onNodeWithText("공연 소식").performClick()
        assertEquals("n", opened)
    }
}
