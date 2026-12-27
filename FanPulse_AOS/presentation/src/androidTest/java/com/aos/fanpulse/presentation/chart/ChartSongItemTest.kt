package com.aos.fanpulse.presentation.chart

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.aos.fanpulse.domain.model.ChartTrack
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ChartSongItemTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun songShowsRankTitleAndArtistWithoutClickActions() {
        val song = ChartTrack(7, "테스트 곡", "가수", null)
        compose.setContent { ChartSongItem(song) }
        compose.onNodeWithText("7").assertIsDisplayed()
        compose.onNodeWithText(song.artistName).assertIsDisplayed()
        compose.onNodeWithText(song.title).assertIsDisplayed()
        compose.onAllNodes(hasClickAction(), useUnmergedTree = true).assertCountEquals(0)
    }
}
