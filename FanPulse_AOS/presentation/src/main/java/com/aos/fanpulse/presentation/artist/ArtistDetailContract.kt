package com.aos.fanpulse.presentation.artist

import com.aos.fanpulse.domain.model.ArtistDetail
import com.aos.fanpulse.domain.model.ArtistIntroduction
import com.aos.fanpulse.domain.model.NewsItem

object ArtistDetailContract {
    data class ArtistDetailState(
        val artistDetail: ArtistDetail? = null,
        val introduction: ArtistIntroduction? = null,
        val loadingIntroduction: Boolean = false,
        val introductionFailed: Boolean = false,
        val newsItems: List<NewsItem>? = null,
        val newsFailed: Boolean = false,
        val isLoading: Boolean = false,
        val errorMessage: String? = null
    )
}
