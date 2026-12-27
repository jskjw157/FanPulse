package com.aos.fanpulse.data.repository

import com.aos.fanpulse.data.mapper.toDomain
import com.aos.fanpulse.data.remote.PostRemoteDataSource
import com.aos.fanpulse.data.remote.apiservice.ChartsApiService
import com.aos.fanpulse.data.remote.apiservice.CommentsApiService
import com.aos.fanpulse.data.remote.apiservice.StreamingEventsApiService
import com.aos.fanpulse.data.remote.dto.PostDto
import com.aos.fanpulse.domain.repository.CommentsUnavailableException
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.just
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class ServerResponseTest {
    @get:Rule val server = MockWebServer()
    private val retrofit by lazy {
        Retrofit.Builder().baseUrl(server.url("/api/v1/"))
            .addConverterFactory(GsonConverterFactory.create()).build()
    }

    private fun reply(body: String) {
        server.enqueue(MockResponse().setBody(body))
    }

    @Test
    fun chartEndpointsReadWrappedDetailAndHistory() = runBlocking {
        val charts = ChartsRepositoryImpl(retrofit.create(ChartsApiService::class.java))
        repeat(3) {
            reply("""{"success":true,"data":{"id":"chart","chartType":"MELON","chartDate":"2026-12-20","entries":[],"createdAt":"2026-12-20T00:00:00Z"}}""")
        }
        reply("""{"success":true,"data":{"content":[{"id":"chart","chartType":"MELON","chartDate":"2026-12-20","entryCount":0}]}}""")
        assertEquals("chart", charts.getLatestChart("MELON").id)
        assertEquals("chart", charts.getChartDetail("chart").id)
        assertEquals("chart", charts.getChartByDate("MELON", "2026-12-20").id)
        assertEquals("chart", charts.getChartHistory("MELON", "2026-12-01", "2026-12-20").content.single().id)
    }

    @Test
    fun missingImagesAndPlatformDoNotDropStreams() = runBlocking {
        val events = StreamingEventsRepositoryImpl(retrofit.create(StreamingEventsApiService::class.java))
        val item = """{"id":"v","title":"show","artistId":"a","artistName":"artist","status":"LIVE",
            "scheduledAt":"2026-12-20T00:00:00Z","createdAt":"2026-12-20T00:00:00Z","platform":null,"thumbnailUrl":null}"""
        reply("""{"success":true,"data":{"items":[$item],"hasMore":false}}""")
        reply("""{"success":true,"data":$item}""")
        reply("""{"content":[$item],"size":1,"page":0,"totalElements":1,"totalPages":1}""")
        assertNull(events.getStreamingEvents().data.items.single().thumbnailUrl)
        assertNull(events.getStreamingEventById("v").data.thumbnailUrl)
        assertNull(events.getScheduledEvents().content.single().platform)
    }

    @Test
    fun missingCommentTargetIsNotAnEmptyThread() = runBlocking {
        val comments = CommentsRepositoryImpl(retrofit.create(CommentsApiService::class.java))
        server.enqueue(MockResponse().setResponseCode(404))
        val error = runCatching { comments.getComments("article") }.exceptionOrNull()
        assertTrue(error is CommentsUnavailableException)
    }

    @Test
    fun postUsesReadableProfileFieldAndStillReadsOldPosts() = runBlocking {
        val source = mockk<PostRemoteDataSource>()
        val fields = slot<Map<String, Any?>>()
        coEvery { source.createPost(capture(fields)) } just Runs
        PostRepositoryImpl(source).createPost(
            "id", "artist", "content", emptyList(), emptyList(), "me", "name", "photo", null
        ).getOrThrow()
        assertEquals("photo", fields.captured["authorProfileImageUrl"])
        val oldPost = PostDto(authorProfileUrl = "old")
        assertEquals("old", oldPost.toDomain(false, false).author.profileImageUrl)
        assertEquals("photo", oldPost.copy(authorProfileImageUrl = "photo").toDomain(false, false).author.profileImageUrl)
    }
}
