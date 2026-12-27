package com.aos.fanpulse.presentation.news

import androidx.lifecycle.ViewModelStore
import com.aos.fanpulse.domain.model.BaseResponse
import com.aos.fanpulse.domain.repository.NewsRepository
import com.aos.fanpulse.domain.usecase.GetNewsLatestUseCase
import io.mockk.coEvery
import io.mockk.mockk
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.orbitmvi.orbit.test.test

@OptIn(ExperimentalCoroutinesApi::class)
class NewsViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val store = ViewModelStore()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() {
        store.clear()
        Dispatchers.resetMain()
    }

    @Test
    fun retryClearsErrorWhenServerReturnsAnEmptyList() = runTest(dispatcher) {
        val repository = mockk<NewsRepository>()
        coEvery { repository.getLatestNews(any()) } throws IOException() andThen
            BaseResponse(success = true, data = emptyList())
        val model = NewsViewModel(GetNewsLatestUseCase(repository))
        store.put("news", model)
        model.test(this) {
            runOnCreate()
            val failed = awaitState()
            assertFalse(failed.isLoading)
            assertNotNull(failed.errorMessage)

            containerHost.getNewsItems()
            assertTrue(awaitState().isLoading)
            val empty = awaitState()
            assertFalse(empty.isLoading)
            assertNull(empty.errorMessage)
            assertTrue(empty.newsItem.isEmpty())
        }
    }
}
