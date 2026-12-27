package com.aos.fanpulse.presentation.news

import com.aos.fanpulse.domain.model.Comment
import com.aos.fanpulse.domain.model.NewsDetail
import com.aos.fanpulse.domain.model.NewsItem

object NewsDetailContract {

    data class NewsDetailState(
        val newsDetail: NewsDetail? = null,
        val relatedNewsItem: List<NewsItem> = emptyList(),
        val commentsItem: List<Comment> = emptyList(),
        val commentInput: String = "",

        val isLoading: Boolean = true,
        val isLoadingComments: Boolean = false,
        val commentsUnavailable: Boolean = false,
        val isSubmittingComment: Boolean = false,
        val errorMessage: String? = null
    )

    sealed interface SideEffect {
        data class ShowToast(val message: String) : SideEffect
    }
}