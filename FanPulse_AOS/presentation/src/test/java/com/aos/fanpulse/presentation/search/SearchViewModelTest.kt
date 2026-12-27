package com.aos.fanpulse.presentation.search

import androidx.lifecycle.ViewModelStore
import com.aos.fanpulse.domain.model.LiveSearchSection
import com.aos.fanpulse.domain.model.NewsSearchSection
import com.aos.fanpulse.domain.model.SearchNewsItem
import com.aos.fanpulse.domain.model.SearchResponse
import com.aos.fanpulse.domain.repository.SearchRepository
import com.aos.fanpulse.domain.usecase.SearchAllUseCase
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import org.orbitmvi.orbit.test.test

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val store = ViewModelStore()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        store.clear()
        Dispatchers.resetMain()
    }

    @Test
    fun failedRequestShowsErrorAndClearsPreviousResults() = runTest(dispatcher) {
        val viewModel = viewModel { query ->
            if (query == "failed") throw IOException()
            resultFor(query)
        }

        viewModel.test(this) {
            containerHost.getSearchResult("BTS")
            var state = awaitState()
            while (state.isLoading) state = awaitState()
            assertEquals("BTS", state.newsItems.single().title)

            containerHost.getSearchResult("failed")
            state = awaitState()
            while (state.isLoading) state = awaitState()
            assertFalse(state.isLoading)
            assertEquals("검색 결과를 불러오지 못했습니다.", state.errorMessage)
            assertEquals(emptyList<SearchNewsItem>(), state.newsItems)
        }
    }

    @Test
    fun slowPreviousSearchCannotReplaceNewerResults() = runTest(dispatcher) {
        val viewModel = viewModel { query ->
            if (query == "slow") delay(1000)
            resultFor(query)
        }

        viewModel.test(this) {
            containerHost.getSearchResult("slow")
            assertEquals("slow", awaitState().query)
            containerHost.getSearchResult("fast")
            var state = awaitState()
            while (state.isLoading) state = awaitState()
            assertFalse(state.isLoading)
            assertEquals("fast", state.query)
            assertEquals("fast", state.newsItems.single().title)
            assertEquals(null, state.errorMessage)
        }
    }

    private fun viewModel(search: suspend (String) -> SearchResponse): SearchViewModel {
        val repository = object : SearchRepository {
            override suspend fun searchAll(query: String, limit: Int): SearchResponse = search(query)
        }
        return SearchViewModel(SearchAllUseCase(repository)).also { store.put("search", it) }
    }

    private fun resultFor(query: String) = SearchResponse(
        live = LiveSearchSection(emptyList(), 0),
        news = NewsSearchSection(
            items = listOf(SearchNewsItem(query, query, null, null, "2026-12-20T00:00:00Z")),
            totalCount = 1
        )
    )
}
