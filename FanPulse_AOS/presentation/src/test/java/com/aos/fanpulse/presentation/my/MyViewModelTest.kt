package com.aos.fanpulse.presentation.my

import androidx.lifecycle.ViewModelStore
import com.aos.fanpulse.domain.model.*
import com.aos.fanpulse.domain.repository.AuthenticationRepository
import com.aos.fanpulse.domain.repository.PostRepository
import com.aos.fanpulse.domain.repository.UserProfileRepository
import com.aos.fanpulse.domain.usecase.*
import io.mockk.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.*
import org.junit.Assert.*
import org.orbitmvi.orbit.test.test

@OptIn(ExperimentalCoroutinesApi::class)
class MyViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val store = ViewModelStore()
    private val auth = mockk<AuthenticationRepository>()
    private val profiles = mockk<UserProfileRepository>()
    private val posts = mockk<PostRepository>()
    private val profile = MyProfile("api-id", "a@example.org", "현재 이름", false, "2025-01-01")
    private val post = Post(
        "post", User("a", null, "예전 이름", null), "All", "본문", emptyList(),
        emptyList(), 0, 0, 0, 0, false, false
    )

    @Before fun setup() {
        Dispatchers.setMain(dispatcher)
        every { auth.getCurrentUserId() } returns "a"
        every { auth.getCurrentUserEmail() } returns profile.email
        every { auth.getCurrentUserPhotoUrl() } returns "photo"
        coEvery { profiles.getMyProfile() } returns profile
        coEvery { posts.fetchMyPosts("a") } returns Result.success(listOf(post))
    }

    @After fun teardown() {
        store.clear()
        Dispatchers.resetMain()
    }

    private fun model(): MyViewModel {
        val getProfile = GetMyProfileUseCase(profiles, auth)
        return MyViewModel(
            GetCurrentUserIdUseCase(auth), GetCurrentUserEmailUseCase(auth), GetCurrentUserPhotoUrlUseCase(auth),
            getProfile, GetPostsUseCase(posts, getProfile), UpdateProfileUseCase(profiles),
            ToggleLikeUseCase(mockk()), ToggleBookmarkUseCase(mockk())
        ).also { store.put("my", it) }
    }

    @Test fun settingsLoadOnlyTheVerifiedProfile() = runTest(dispatcher) {
        model().test(this) {
            containerHost.initMyData(includePosts = false)
            var state = awaitState()
            while (state.isLoading) state = awaitState()
            assertEquals("현재 이름", state.userNickname)
            assertTrue(state.posts.isEmpty())
        }
        coVerify(exactly = 0) { posts.fetchMyPosts(any()) }
    }

    @Test fun nicknameEditUpdatesProfileAndPostsWithoutRewritingFirestore() = runTest(dispatcher) {
        coEvery { profiles.updateProfile(any()) } returns profile.copy(username = "변경된 이름")
        model().test(this) {
            containerHost.initMyData()
            var state = awaitState()
            while (state.isLoading) state = awaitState()
            assertEquals("현재 이름", state.posts.single().author.nickname)
            assertEquals("photo", state.posts.single().author.profileImageUrl)
            containerHost.updateProfile("변경된 이름")
            state = awaitState()
            while (state.isLoading) state = awaitState()
            assertEquals("변경된 이름", state.userNickname)
            assertEquals("변경된 이름", state.posts.single().author.nickname)
            assertEquals(MyContract.SideEffect.NavigateBack, awaitSideEffect())
        }
        coVerify(exactly = 1) { profiles.getMyProfile() }
        coVerify(exactly = 1) { posts.fetchMyPosts("a") }
        confirmVerified(posts)
    }

    @Test fun logoutClearsThePreviousAccountsPosts() = runTest(dispatcher) {
        model().test(this) {
            containerHost.initMyData()
            var state = awaitState()
            while (state.isLoading) state = awaitState()
            assertEquals(1, state.posts.size)
            every { auth.getCurrentUserId() } returns null
            containerHost.initMyData()
            assertEquals(MyContract.State(), awaitState())
            assertTrue(awaitSideEffect() is MyContract.SideEffect.ShowToast)
        }
    }
}
