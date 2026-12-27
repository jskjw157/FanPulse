package com.aos.fanpulse.presentation.search

import androidx.lifecycle.ViewModel
import com.aos.fanpulse.domain.usecase.SearchAllUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlin.coroutines.coroutineContext
import org.orbitmvi.orbit.Container
import org.orbitmvi.orbit.ContainerHost
import org.orbitmvi.orbit.viewmodel.container
import javax.inject.Inject

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val searchAllUseCase : SearchAllUseCase
): ContainerHost<SearchContract.SearchState, SearchContract.SideEffect>, ViewModel(){
    override val container: Container<SearchContract.SearchState, SearchContract.SideEffect> =
        container(initialState = SearchContract.SearchState()){
            loadInitialData()
        }

    data class RecentSearchTag(
        val text: String,
    )

    data class PopularSearch(
        val rank: Int,
        val text: String
    )
    private fun loadInitialData() = intent {
        reduce {
            state.copy(
                popularSearches = listOf(
                    PopularSearch(1, "BTS 새 앨범"),
                    PopularSearch(2, "BLACKPINK 투어"),
                    PopularSearch(3, "SEVENTEEN"),
                    PopularSearch(4, "NewJeans 뮤비")
                )
            )
        }
    }
    fun deleteAllRecentSearch() = intent {
        reduce {
            state.copy(
                recentSearchTags = emptyList()
            )
        }
    }

    fun deleteRecentSearch(tag: RecentSearchTag) = intent {
        reduce {
            state.copy(
                recentSearchTags = state.recentSearchTags.filterNot { it == tag }
            )
        }
    }

    private var searchJob: Job? = null

    fun clearSearch() {
        searchJob?.cancel()
        intent {
            reduce {
                SearchContract.SearchState(
                    recentSearchTags = state.recentSearchTags,
                    popularSearches = state.popularSearches
                )
            }
        }
    }

    fun getSearchResult(query: String) {
        val trimmedQuery = query.trim()
        searchJob?.cancel()
        searchJob = intent {
            reduce {
                state.copy(
                    query = trimmedQuery,
                    isLoading = true,
                    errorMessage = null,
                    liveItems = emptyList(),
                    newsItems = emptyList(),
                    totalLiveCount = 0,
                    totalNewsCount = 0
                )
            }

            val result = searchAllUseCase(query = trimmedQuery)
            coroutineContext.ensureActive()
            result.onSuccess { response ->
                reduce {
                    state.copy(
                        isLoading = false,
                        liveItems = response.live.items,
                        newsItems = response.news.items,
                        totalLiveCount = response.live.totalCount,
                        totalNewsCount = response.news.totalCount,
                        recentSearchTags = (
                            listOf(RecentSearchTag(trimmedQuery)) + state.recentSearchTags
                        ).distinct().take(10)
                    )
                }
            }.onFailure { error ->
                reduce {
                    state.copy(
                        isLoading = false,
                        errorMessage = if (trimmedQuery.length < 2) {
                            error.message
                        } else {
                            "검색 결과를 불러오지 못했습니다."
                        }
                    )
                }
            }
        }
    }
}
