package com.aos.fanpulse.data.repository

import com.aos.fanpulse.data.remote.apiservice.NewsApiService
import com.aos.fanpulse.domain.usecase.GetNewsListUseCase
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class NewsRepositoryImplTest {
    @get:Rule
    val server = MockWebServer()

    private val repository by lazy {
        val api = Retrofit.Builder()
            .baseUrl(server.url("/api/v1/"))
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(NewsApiService::class.java)
        NewsRepositoryImpl(api)
    }

    private val page = """
        {"success":true,"data":{
            "content":[{"id":"article-1","artistId":"artist-1","title":"공연 소식",
                "thumbnailUrl":null,"sourceName":"FanPulse","category":"TOUR",
                "publishedAt":"2026-12-20T00:00:00Z"}],
            "totalElements":3,"page":1,"size":1,"totalPages":3
        }}
    """.trimIndent()

    @Test
    fun listReadsWrappedArticlesAndPagination() = runBlocking {
        reply(page)
        val result = repository.getNewsList(artistId = "artist-1", page = 1, size = 1)
        assertEquals("공연 소식", result.content.single().title)
        assertNull(result.content.single().thumbnailUrl)
        assertEquals(3, result.totalElements)
        assertEquals(1, result.page)
        assertEquals(1, result.size)
        assertEquals(3, result.totalPages)
        assertEquals("artist-1", server.takeRequest().requestUrl?.queryParameter("artistId"))
    }

    @Test
    fun searchReadsWrappedArticles() = runBlocking {
        reply(page)
        val result = repository.searchNews("공연", page = 1, size = 1)
        assertEquals("article-1", result.content.single().id)
        val url = server.takeRequest().requestUrl
        assertEquals("/api/v1/news/search", url?.encodedPath)
        assertEquals("공연", url?.queryParameter("q"))
    }

    @Test
    fun emptyPageIsSuccessful() = runBlocking {
        reply("""{"success":true,"data":{"content":[],"page":0,"size":20,"totalElements":0,"totalPages":0}}""")
        assertTrue(GetNewsListUseCase(repository)().getOrThrow().content.isEmpty())
    }

    @Test
    fun invalidPagesAreReportedAsFailuresInsteadOfEmptyResults() = runBlocking {
        val getNews = GetNewsListUseCase(repository)
        for (body in listOf(
            """{"success":false,"data":{"content":[]}}""",
            """{"success":true,"data":null}""",
            """{"success":true,"data":{}}"""
        )) {
            reply(body)
            assertTrue(getNews().exceptionOrNull() is IllegalStateException)
        }
    }

    @Test
    fun httpErrorPreservesStatusCode() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(503))
        val error = GetNewsListUseCase(repository)().exceptionOrNull()
        assertEquals(503, (error as HttpException).code())
    }

    @Test
    fun latestNewsDistinguishesApiFailureFromEmptyList() = runBlocking {
        reply("""{"success":false,"data":[]}""")
        val error = runCatching { repository.getLatestNews() }.exceptionOrNull()
        assertTrue(error is IllegalStateException)
        reply("""{"success":true,"data":[]}""")
        assertTrue(repository.getLatestNews().data.isEmpty())
    }

    private fun reply(body: String) {
        server.enqueue(MockResponse().setHeader("Content-Type", "application/json").setBody(body))
    }
}
