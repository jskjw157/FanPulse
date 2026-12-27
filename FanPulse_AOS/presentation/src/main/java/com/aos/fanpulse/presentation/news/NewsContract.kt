package com.aos.fanpulse.presentation.news

import com.aos.fanpulse.domain.model.NewsDetail

object NewsContract {
    data class NewsState(
        val isLoading: Boolean = true,
        val errorMessage: String? = null,

        val newsItem: List<NewsDetail> = emptyList(),
    )

    sealed interface SideEffect {
        data class ShowToast(val message: String) : SideEffect
        data class NavigateNewsDetail(val newsId: String) : SideEffect
        object NavigateHome : SideEffect
    }
}
