package com.aos.fanpulse.presentation

import androidx.lifecycle.ViewModelStore
import com.aos.fanpulse.domain.model.Post
import com.aos.fanpulse.domain.model.User
import com.aos.fanpulse.domain.repository.*
import com.aos.fanpulse.domain.usecase.*
import com.aos.fanpulse.presentation.favorites.FavoritesViewModel
import com.aos.fanpulse.presentation.saved.SavedViewModel
import com.aos.fanpulse.presentation.settings.SettingsViewModel
import io.mockk.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.*
import org.junit.*
import org.junit.Assert.*

@OptIn(ExperimentalCoroutinesApi::class)
class MenuViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val store = ViewModelStore()
    private val auth = mockk<AuthenticationRepository>()
    private val settings = mockk<SettingRepository>()
    private val posts = mockk<PostRepository>()
    private val bookmarks = mockk<BookmarkRepository>()
    private val post = Post("p", User("other", null, "Fan", null), "ALL", "hello", emptyList(),
        emptyList(), 0, 0, 0, 0, false, true)
    private var uid = "a"

    @Before fun setup() {
        Dispatchers.setMain(dispatcher)
        every { auth.getCurrentUserId() } answers { uid }
        coEvery { posts.fetchSavedPosts("a") } returns Result.success(listOf(post))
    }

    @After fun teardown() {
        store.clear()
        Dispatchers.resetMain()
    }

    private fun saved() = SavedViewModel(
        GetCurrentUserIdUseCase(auth),
        GetPostsUseCase(posts, GetMyProfileUseCase(mockk(), auth)),
        bookmarks, ToggleLikeUseCase(mockk())
    ).also { store.put("saved", it) }

    @Test fun duplicateRemoveOnlyDeletesOnceAndFailureKeepsThePost() = runTest(dispatcher) {
        val model = saved()
        var revisions = 0
        model.refresh()
        advanceUntilIdle()
        coEvery { bookmarks.removeBookmark("p", "a") } returnsMany listOf(
            Result.failure(IllegalStateException()), Result.success(Unit)
        )
        repeat(2) { model.update(post, true) { revisions++ } }
        advanceUntilIdle()
        assertTrue(model.state.value.actionFailed)
        assertEquals(listOf(post), model.state.value.posts)
        assertEquals(0, revisions)
        model.update(post, true) { revisions++ }
        advanceUntilIdle()
        assertTrue(model.state.value.posts.isEmpty())
        assertEquals(1, revisions)
        coVerify(exactly = 2) { bookmarks.removeBookmark("p", "a") }
        coVerify(exactly = 0) { bookmarks.toggleBookmark(any(), any()) }
    }

    @Test fun accountChangeBlocksOldListAndFavoriteActions() = runTest(dispatcher) {
        every { settings.favoriteArtists("a") } returns flowOf(setOf("artist"))
        val favorites = FavoritesViewModel(GetCurrentUserIdUseCase(auth), settings)
        store.put("favorites", favorites)
        val model = saved()
        model.refresh()
        advanceUntilIdle()
        assertEquals(setOf("artist"), favorites.ids.value)
        uid = "b"
        favorites.toggle("artist")
        assertNull(favorites.ids.value)
        model.update(post, true) { fail() }
        model.refresh()
        advanceUntilIdle()
        assertTrue(model.state.value.posts.isEmpty())
        coVerify(exactly = 0) { bookmarks.removeBookmark(any(), any()) }
        coVerify(exactly = 0) { settings.setFavorite(any(), any(), any()) }
    }

    @Test fun favoritesObserveEditsAndReportStorageFailure() = runTest(dispatcher) {
        val flow = MutableStateFlow(emptySet<String>())
        every { settings.favoriteArtists("a") } returns flow
        coEvery { settings.setFavorite("a", "artist", true) } coAnswers { flow.value = setOf("artist") }
        coEvery { settings.setFavorite("a", "artist", false) } throws java.io.IOException()
        val model = FavoritesViewModel(GetCurrentUserIdUseCase(auth), settings)
        store.put("favorites", model)
        advanceUntilIdle()
        model.toggle("artist")
        advanceUntilIdle()
        assertEquals(setOf("artist"), model.ids.value)
        model.toggle("artist")
        advanceUntilIdle()
        assertTrue(model.failed.value)
        assertEquals(setOf("artist"), model.ids.value)
    }

    @Test fun logoutRejectsDuplicateTapsAndCanRetryFailure() = runTest(dispatcher) {
        every { settings.display } returns flowOf(DisplayPreferences())
        every { settings.isNotificationEnabled } returns flowOf(false)
        coEvery { auth.logout() } returnsMany listOf(Result.failure(IllegalStateException()), Result.success(Unit))
        val model = SettingsViewModel(settings, LogoutUseCase(auth))
        store.put("settings", model)
        repeat(2) { model.logout() }
        advanceUntilIdle()
        assertEquals(SettingsViewModel.LogoutState.FAILED, model.logoutState.value)
        model.logout()
        advanceUntilIdle()
        assertEquals(SettingsViewModel.LogoutState.COMPLETE, model.logoutState.value)
        coVerify(exactly = 2) { auth.logout() }
    }
}
