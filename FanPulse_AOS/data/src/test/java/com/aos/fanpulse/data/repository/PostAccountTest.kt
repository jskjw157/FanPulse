package com.aos.fanpulse.data.repository

import com.aos.fanpulse.data.remote.PostRemoteDataSource
import com.aos.fanpulse.data.remote.dto.PostDto
import com.aos.fanpulse.domain.model.MyProfile
import com.aos.fanpulse.domain.repository.AuthenticationRepository
import com.aos.fanpulse.domain.repository.UserProfileRepository
import com.aos.fanpulse.domain.usecase.GetMyProfileUseCase
import com.aos.fanpulse.domain.usecase.GetPostDetailUseCase
import com.aos.fanpulse.domain.usecase.GetPostsUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class PostAccountTest {
    private val source = mockk<PostRemoteDataSource>()
    private val auth = mockk<AuthenticationRepository>()
    private val profiles = mockk<UserProfileRepository>()
    private val profile = MyProfile("api-uuid", "Me@example.org", "새 이름", false, "2025-01-01")
    private val mine = PostDto(id = "one", authorId = "a", authorNickname = "같은 이름", authorProfileImageUrl = "old")
    private val other = mine.copy(id = "two", authorId = "b")
    private val repo = PostRepositoryImpl(source)
    private val getProfile = GetMyProfileUseCase(profiles, auth)
    private val posts = GetPostsUseCase(repo, getProfile)

    @Before fun setUp() {
        every { auth.getCurrentUserId() } returns "a"
        every { auth.getCurrentUserEmail() } returns "me@example.org"
        every { auth.getCurrentUserPhotoUrl() } returns "new"
        coEvery { profiles.getMyProfile() } returns profile
        coEvery { source.getPosts(null) } returns listOf(mine, other)
        coEvery { source.checkIsLiked(any(), any()) } answers { firstArg<String>() == "a" }
        coEvery { source.checkIsBookmarked(any(), any()) } returns false
    }

    @Test fun myPostsUseFirebaseUidBeforeReactionLookupsEvenWithIdenticalNames() = runBlocking {
        coEvery { source.getPostsByAuthor(any()) } returns listOf(mine, other, mine.copy(authorId = ""))
        val a = posts.mine("a").getOrThrow().single()
        val b = posts.mine("b").getOrThrow().single()
        assertEquals("one", a.id)
        assertTrue(a.isLikedByMe)
        assertEquals("two", b.id)
        assertFalse(b.isLikedByMe)
        coVerify(exactly = 0) { source.getPosts(any()) }
        coVerify(exactly = 0) { source.checkIsLiked("a", "two") }
        coVerify(exactly = 0) { source.checkIsBookmarked("b", "one") }
    }

    @Test fun savedPostsKeepOrderSkipDeletedPostsAndUseCurrentProfile() = runBlocking {
        coEvery { source.savedPostIds("a") } returns listOf("two", "deleted", "one")
        coEvery { source.getPostById("deleted") } returns null
        coEvery { source.getPostById("one") } returns mine
        coEvery { source.getPostById("two") } returns other
        val saved = posts.saved("a").getOrThrow()
        assertEquals(listOf("two", "one"), saved.map { it.id })
        assertTrue(saved.all { it.isBookmarkedByMe && it.isLikedByMe })
        assertEquals("새 이름", saved.last().author.nickname)
        coVerify(exactly = 0) { source.checkIsLiked("a", "deleted") }
        coVerify(exactly = 0) { source.getPosts(any()) }
    }

    @Test fun savedPostsDistinguishEmptyAndFailedQueries() = runBlocking {
        coEvery { source.savedPostIds("a") } returns emptyList()
        coEvery { source.savedPostIds("b") } throws java.io.IOException()
        assertTrue(posts.saved("a").getOrThrow().isEmpty())
        assertTrue(posts.saved("b").isFailure)
        assertTrue(posts.saved("").isFailure)
        coVerify(exactly = 0) { source.savedPostIds("") }
    }

    @Test fun noBlankUidQuery() = runBlocking {
        assertTrue(posts.mine("").isFailure)
        coVerify(exactly = 0) { source.getPostsByAuthor(any()) }
    }

    @Test fun feedAndDetailChangeOnlyTheCurrentAuthorsDisplayFields() = runBlocking {
        coEvery { source.getPostById("one") } returns mine
        val feed = posts(null, "a").getOrThrow()
        assertEquals(2, feed.size)
        assertEquals("a", feed[0].author.id)
        assertEquals("새 이름", feed[0].author.nickname)
        assertEquals("new", feed[0].author.profileImageUrl)
        assertEquals("같은 이름", feed[1].author.nickname)
        assertEquals("old", feed[1].author.profileImageUrl)
        assertEquals(feed[0], GetPostDetailUseCase(repo, getProfile)("one", "a").getOrThrow())
    }

    @Test fun mismatchedServerAccountNeverProvidesTheNicknameForWritingOrDisplay() = runBlocking {
        every { auth.getCurrentUserEmail() } returns "other@example.org"
        assertTrue(getProfile("a").isFailure)
        assertEquals("같은 이름", posts(null, "a").getOrThrow().first().author.nickname)
    }

    @Test fun switchWhileLoadingProfileDiscardsLateResult() = runBlocking {
        every { auth.getCurrentUserId() } returnsMany listOf("a", "b")
        assertTrue(getProfile("a").isFailure)
    }

    @Test fun offlineProfileKeepsSavedPostDataAndOtherAuthorsDoNotNeedProfileRequests() = runBlocking {
        coEvery { profiles.getMyProfile() } throws java.io.IOException()
        val feed = posts(null, "a").getOrThrow()
        assertEquals("old", feed.first().author.profileImageUrl)
        coEvery { source.getPostById("two") } returns other
        assertEquals("b", GetPostDetailUseCase(repo, getProfile)("two", "a").getOrThrow().author.id)
        coVerify(exactly = 1) { profiles.getMyProfile() }
    }
}
