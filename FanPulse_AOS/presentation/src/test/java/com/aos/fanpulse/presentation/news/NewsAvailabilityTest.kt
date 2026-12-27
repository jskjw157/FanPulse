package com.aos.fanpulse.presentation.news

import com.aos.fanpulse.domain.model.BaseResponse
import com.aos.fanpulse.domain.model.NewsDetail
import com.aos.fanpulse.domain.repository.CommentsUnavailableException
import com.aos.fanpulse.domain.usecase.CreateCommentUseCase
import com.aos.fanpulse.domain.usecase.GetCommentsUseCase
import com.aos.fanpulse.domain.usecase.GetCurrentUserIdUseCase
import com.aos.fanpulse.domain.usecase.GetKoreaTopTracksUseCase
import com.aos.fanpulse.domain.usecase.GetNewsDetailUseCase
import com.aos.fanpulse.domain.usecase.GetNewsLatestUseCase
import com.aos.fanpulse.domain.usecase.GetNewsListUseCase
import com.aos.fanpulse.domain.usecase.GetScheduledEventsUseCase
import com.aos.fanpulse.domain.usecase.GetStreamingEventsUseCase
import com.aos.fanpulse.presentation.home.HomeViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.orbitmvi.orbit.test.test

@OptIn(ExperimentalCoroutinesApi::class)
class NewsAvailabilityTest {
    private val dispatcher = StandardTestDispatcher()
    private val article = NewsDetail(
        "news", "artist", "title", "body", null, null, null, "GENERAL", 0,
        "2026-12-20T00:00:00Z", "2026-12-20T00:00:00Z"
    )

    @Before fun setUp() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun newsRemainsVisibleWhenChartsAndStreamsFail() = runTest(dispatcher) {
        val user = mockk<GetCurrentUserIdUseCase>()
        val news = mockk<GetNewsLatestUseCase>()
        val chart = mockk<GetKoreaTopTracksUseCase>()
        val scheduled = mockk<GetScheduledEventsUseCase>()
        val streams = mockk<GetStreamingEventsUseCase>()
        every { user() } returns null
        coEvery { news(3) } returns Result.success(BaseResponse(true, listOf(article)))
        coEvery { chart(5) } returns Result.failure(IOException())
        coEvery { scheduled() } returns Result.failure(IOException())
        coEvery { streams() } returns Result.failure(IOException())

        HomeViewModel(user, scheduled, streams, news, mockk(), chart).test(this) {
            runOnCreate()
            var state = awaitState()
            while (state.isLoading) state = awaitState()
            assertEquals(listOf(article), state.newsItem)
            assertTrue(state.chartUnavailable)
        }
    }

    @Test
    fun unavailableCommentsKeepArticleVisibleAndPreventSubmission() = runTest(dispatcher) {
        val detail = mockk<GetNewsDetailUseCase>()
        val related = mockk<GetNewsListUseCase>()
        val comments = mockk<GetCommentsUseCase>()
        val create = mockk<CreateCommentUseCase>()
        coEvery { detail("news") } returns Result.success(article)
        coEvery { comments("news") } returns Result.failure(CommentsUnavailableException())
        coEvery { related("artist") } returns Result.failure(IOException())
        NewsDetailViewModel(detail, related, comments, create).test(this) {
            containerHost.getNewsDetail("news").join()
            val state = containerHost.container.stateFlow.value
            assertEquals(article, state.newsDetail)
            assertFalse(state.isLoading)
            assertTrue(state.commentsUnavailable)
            containerHost.updateCommentInput("draft").join()
            containerHost.submitComment("news").join()
            coVerify(exactly = 0) { create(any(), any()) }
            cancelAndIgnoreRemainingItems()
        }
    }
}
