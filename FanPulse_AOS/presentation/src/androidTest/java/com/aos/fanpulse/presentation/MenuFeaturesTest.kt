package com.aos.fanpulse.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.aos.fanpulse.domain.model.Artist
import com.aos.fanpulse.domain.model.Post
import com.aos.fanpulse.domain.model.User
import com.aos.fanpulse.presentation.artist.ArtistContract
import com.aos.fanpulse.presentation.artist.ArtistList
import com.aos.fanpulse.presentation.community.CommunityDetailContent
import com.aos.fanpulse.presentation.community.CommunityDetailContract
import com.aos.fanpulse.presentation.saved.SavedContent
import com.aos.fanpulse.presentation.saved.SavedState
import com.aos.fanpulse.presentation.settings.SettingsContent
import com.aos.fanpulse.presentation.support.SupportScreen
import com.aos.fanpulse.presentation.ui.theme.FanPulseTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MenuFeaturesTest {
    @get:Rule val compose = createComposeRule()
    private fun tap(text: String) = compose.onNodeWithText(text).performScrollTo().performClick()

    @Test fun savedSearchAndUnsaveDoNotNavigateToWrongPost() {
        val post = Post("a", User("author", null, "fan", null), "ALL", "First post", emptyList(),
            emptyList(), 0, 0, 0, 0, false, true)
        var opened = ""
        var removed = ""
        compose.setContent {
            FanPulseTheme(darkTheme = true) {
                SavedContent(SavedState(listOf(post, post.copy(id = "b", content = "Other")), false),
                    {}, { opened = it }, {}, {}) { item, remove -> if (remove) removed = item.id }
            }
        }
        compose.onNode(hasSetTextAction()).performTextInput("OTHER")
        compose.onNodeWithText("First post").assertDoesNotExist()
        compose.onNodeWithContentDescription("저장 취소").performClick()
        assertEquals("b", removed)
        assertEquals("", opened)
        compose.onNodeWithText("Other").performClick()
        assertEquals("b", opened)
    }

    @Test fun detailAllowsBookmarkingAndRemovingInEnglish() {
        val post = Post("post", User("other", null, "fan", null), "ALL", "A post", emptyList(),
            emptyList(), 0, 0, 0, 0, false, false)
        compose.setContent {
            var current by remember { mutableStateOf(post) }
            FanPulseTheme(english = true) {
                CommunityDetailContent(CommunityDetailContract.State(post = current), {}, {},
                    onBookmark = { current = current.copy(isBookmarkedByMe = !current.isBookmarkedByMe) },
                    topBar = {})
            }
        }
        compose.onNodeWithContentDescription("Save").performClick()
        compose.onNodeWithContentDescription("Remove bookmark").performClick()
        compose.onNodeWithContentDescription("Save").assertExists()
    }

    @Test fun heartTogglesWithoutOpeningArtist() {
        val artist = Artist("a", "Artist", null, null, null, false, null)
        var opened = ""
        compose.setContent {
            var ids by remember { mutableStateOf(emptySet<String>()) }
            FanPulseTheme {
                Column {
                    ArtistList(ArtistContract.ArtistState(listOf(artist)), {}, { opened = it }, ids) {
                        ids = if (it in ids) ids - it else ids + it
                    }
                }
            }
        }
        compose.onNodeWithContentDescription("즐겨찾기 추가").performClick()
        compose.onNodeWithContentDescription("즐겨찾기 해제").performClick()
        compose.onNodeWithContentDescription("즐겨찾기 추가").assertExists()
        assertEquals("", opened)
    }

    @Test fun settingsActionsChangeThemeLanguageAndRespectConfirmation() {
        var dark by mutableStateOf<Boolean?>(null)
        var english by mutableStateOf(false)
        var push by mutableStateOf(false)
        var destination = ""
        compose.setContent {
            FanPulseTheme(darkTheme = dark ?: false, english = english) {
                SettingsContent({}, false, false, false, push, true, dark == null,
                    { push = it }, { destination = if (it) "system" else "permissions" },
                    { destination = "history" }, { dark = it }, { english = it },
                    { destination = "help" }, { destination = "logout" }, {})
            }
        }
        tap("개인정보 보호")
        compose.onNodeWithText("앱 권한 관리").performClick()
        assertEquals("permissions", destination)
        compose.onNodeWithText("닫기").performClick()
        tap("푸시 알림")
        compose.onNodeWithText("푸시 알림").assertIsOn()
        tap("알림 설정")
        assertEquals("system", destination)
        tap("알림 내역")
        assertEquals("history", destination)
        tap("다크 모드")
        compose.onNodeWithText("다크 모드").assertIsOn()
        tap("기기 테마 사용")
        compose.onNodeWithText("다크 모드").assertIsOff()
        tap("언어")
        compose.onNodeWithText("English").performClick()
        compose.onNodeWithText("Settings").assertIsDisplayed()
        tap("Help center")
        assertEquals("help", destination)
        tap("About FanPulse")
        compose.onNodeWithText("OK").performClick()
        tap("Sign out")
        compose.onNodeWithText("Cancel").performClick()
        assertEquals("help", destination)
        tap("Delete account")
        compose.onNodeWithText("Account deletion request").assertIsDisplayed()
        compose.onNodeWithText("Close").performClick()
        assertEquals("help", destination)
        tap("Sign out")
        compose.onNode(hasText("Sign out") and hasClickAction() and hasAnyAncestor(isDialog())).performClick()
        assertEquals("logout", destination)
    }

    @Test fun helpSearchAndDraftDoNotClaimToSend() {
        compose.setContent { FanPulseTheme { SupportScreen {} } }
        compose.onNode(hasSetTextAction()).performTextInput("닉네임")
        tap("닉네임을 바꾸고 싶어요.")
        compose.onNodeWithText("설정에서 프로필 수정을", substring = true).assertExists()
        tap("문의 초안 작성")
        compose.onNodeWithText("초안 공유").assertIsNotEnabled()
        compose.onNode(hasSetTextAction() and hasAnyAncestor(isDialog())).performTextInput("Question")
        compose.onNodeWithText("초안 공유").assertIsEnabled()
        compose.onNodeWithText("닫기").performClick()
    }
}
