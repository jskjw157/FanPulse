package com.aos.fanpulse.data.repository

import com.aos.fanpulse.data.remote.apiservice.ArtistsApiService
import com.aos.fanpulse.data.remote.apiservice.WikipediaService
import com.aos.fanpulse.domain.model.ArtistCategory
import com.aos.fanpulse.domain.model.ArtistDetail
import com.aos.fanpulse.domain.usecase.GetArtistDetailUseCase
import com.aos.fanpulse.domain.usecase.GetArtistUseCase
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class ArtistsRepositoryImplTest {
    @get:Rule val server = MockWebServer()
    private val repository by lazy {
        val retrofit = Retrofit.Builder().baseUrl(server.url("/"))
            .addConverterFactory(GsonConverterFactory.create()).build()
        ArtistsRepositoryImpl(retrofit.create(ArtistsApiService::class.java), retrofit.create(WikipediaService::class.java))
    }

    private fun page(index: Int, id: String, name: String) = MockResponse().setBody(
        """{"success":true,"data":{"content":[{"id":"$id","name":"$name","isGroup":false}],
           "totalElements":2,"page":$index,"size":1,"totalPages":2}}"""
    )

    @Test fun loadsSubsequentPagesAndDoesNotTreatMissingGroupDataAsSolo() = runBlocking {
        server.enqueue(page(0, "a", "aespa"))
        server.enqueue(page(1, "b", "TXT"))
        val artists = GetArtistUseCase(repository).allActive().getOrThrow()
        assertEquals(listOf("a", "b"), artists.map { it.id })
        assertEquals(ArtistCategory.GIRL_GROUP, artists.first().label?.category)
        assertEquals("투모로우바이투게더", artists.last().label?.koreanName)
        assertEquals("0", server.takeRequest().requestUrl?.queryParameter("page"))
        assertEquals("1", server.takeRequest().requestUrl?.queryParameter("page"))
    }

    @Test fun doesNotSilentlyShowPartialResultsOnFailure() = runBlocking {
        server.enqueue(page(0, "a", "aespa"))
        server.enqueue(MockResponse().setResponseCode(503))
        assertTrue(GetArtistUseCase(repository).allActive().isFailure)
    }

    @Test fun missingMembersAndDescriptionCanUseVerifiedPublicIntro() = runBlocking {
        server.enqueue(MockResponse().setBody(
            """{"success":true,"data":{"id":"a","name":"aespa","members":null,"description":" "}}"""
        ))
        server.enqueue(MockResponse().setBody(
            """{"type":"standard","wikibase_item":"Q100877982","extract":"공개 소개"}"""
        ))
        val useCase = GetArtistDetailUseCase(repository)
        val artist = useCase("a").data
        assertTrue(artist.members.isEmpty())
        val introduction = useCase.introductionFor(artist)
        assertEquals("공개 소개", introduction?.text)
        assertEquals("https://ko.wikipedia.org/wiki/Aespa", introduction?.sourceUrl)
        server.takeRequest()
        val request = server.takeRequest()
        assertEquals("/page/summary/Aespa", request.path)
        assertNull(request.getHeader("Authorization"))
        assertTrue(request.getHeader("User-Agent").orEmpty().startsWith("FanPulseAndroid/"))
    }

    @Test fun serverDescriptionUnknownNamesAndLabelChannelsNeverRequestWikipedia() = runBlocking {
        val useCase = GetArtistDetailUseCase(repository)
        val artist = ArtistDetail.EMPTY
        assertNull(useCase.introductionFor(artist.copy(name = "aespa", description = "팬펄스 소개")))
        assertNull(useCase.introductionFor(artist.copy(name = "IU cover")))
        assertNull(useCase.introductionFor(artist.copy(name = "HYBE LABELS")))
        assertEquals(0, server.requestCount)
    }

    @Test fun rejectsWrongEntityDisambiguationOrEmptySummary() = runBlocking {
        listOf(
            """{"type":"standard","wikibase_item":"Q253711","extract":"다른 인물"}""",
            """{"type":"disambiguation","wikibase_item":"Q41949104","extract":"동음이의어"}""",
            """{"type":"standard","wikibase_item":"Q41949104","extract":"  "}"""
        ).forEach { body ->
            server.enqueue(MockResponse().setBody(body))
            assertNull(repository.getPublicIntroduction("THE BOYZ"))
        }
    }
}
