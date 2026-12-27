package com.aos.fanpulse.data.repository

import com.aos.fanpulse.data.remote.apiservice.AppleMusicService
import com.aos.fanpulse.domain.usecase.GetKoreaTopTracksUseCase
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

class AppleMusicRepositoryTest {
    @get:Rule
    val server = MockWebServer()

    private val chart by lazy {
        val service = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(AppleMusicService::class.java)
        GetKoreaTopTracksUseCase(MusicRepositoryImpl(service))
    }

    private fun song(rank: Int) = """
        {"name":" 곡 $rank ","artistName":" 가수 $rank ",
         "artworkUrl100":"https://is1-ssl.mzstatic.com/cover/$rank.jpg"}
    """.trimIndent()

    private fun enqueueSongs(rows: String) {
        server.enqueue(MockResponse().setBody("""{"feed":{"results":[$rows]}}"""))
    }

    @Test
    fun homeAndChartShareOneOrderedKoreanFeedWithoutCredentials() = runBlocking {
        enqueueSongs((1..50).joinToString(",") { song(it) })
        server.enqueue(MockResponse().setResponseCode(503))

        val preview = chart(5).getOrThrow()
        val all = chart().getOrThrow()
        assertEquals((1..50).toList(), all.map { it.rank })
        assertEquals(all.take(5), preview)
        assertEquals("곡 1", preview.first().title)
        assertEquals("가수 1", preview.first().artistName)
        assertEquals("https://is1-ssl.mzstatic.com/cover/1.jpg", preview.first().imageUrl)
        assertEquals(1, server.requestCount)
        val request = server.takeRequest()
        assertEquals("/api/v2/kr/music/most-played/50/songs.json", request.path)
        assertNull(request.getHeader("Authorization"))
        assertNull(request.getHeader("Cookie"))
    }

    @Test
    fun invalidSongsAreSkippedWithoutChangingRanksAndArtworkIsOptional() = runBlocking {
        enqueueSongs("""
            null, {}, {"name":" ","artistName":"가수"}, {"name":"노래"},
            ${song(5).replace("is1-ssl.mzstatic.com", "example.org")},
            {"name":"노래","artistName":"가수","url":"unusable"},
            ${song(7).replace("https:", "http:")}
        """.trimIndent())
        val tracks = chart().getOrThrow()
        assertEquals(listOf(5, 6, 7), tracks.map { it.rank })
        assertTrue(tracks.all { it.imageUrl == null })
    }

    @Test
    fun failedMalformedAndEmptyFeedsDoNotBlockRetry() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(503))
        server.enqueue(MockResponse().setBody("""{"feed":{}}"""))
        enqueueSongs("null, {}")
        enqueueSongs("")
        enqueueSongs(song(1))

        repeat(3) { assertTrue(chart().isFailure) }
        assertTrue(chart().getOrThrow().isEmpty())
        assertEquals("곡 1", chart().getOrThrow().single().title)
        assertEquals(5, server.requestCount)
    }
}
