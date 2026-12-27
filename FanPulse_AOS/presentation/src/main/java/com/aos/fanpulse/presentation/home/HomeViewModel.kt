package com.aos.fanpulse.presentation.home

import androidx.annotation.DrawableRes
import androidx.lifecycle.ViewModel
import com.aos.fanpulse.domain.usecase.GetCurrentUserIdUseCase
import com.aos.fanpulse.domain.usecase.GetKoreaTopTracksUseCase
import com.aos.fanpulse.domain.usecase.GetNewsLatestUseCase
import com.aos.fanpulse.domain.usecase.GetPostsUseCase
import com.aos.fanpulse.domain.usecase.GetScheduledEventsUseCase
import com.aos.fanpulse.domain.usecase.GetStreamingEventsUseCase
import com.aos.fanpulse.presentation.R
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import kotlinx.coroutines.coroutineScope
import org.orbitmvi.orbit.Container
import org.orbitmvi.orbit.ContainerHost
import org.orbitmvi.orbit.viewmodel.container
import javax.inject.Inject

@HiltViewModel
class HomeViewModel@Inject constructor(
    private val getUserIdUseCase: GetCurrentUserIdUseCase,
    private val getScheduledEventsUseCase: GetScheduledEventsUseCase,
    private val getStreamingEventsUseCase: GetStreamingEventsUseCase,
    private val getNewsLatestUseCase: GetNewsLatestUseCase,
    private val getPostsUseCase: GetPostsUseCase,
    private val getKoreaTopTracksUseCase: GetKoreaTopTracksUseCase,
): ContainerHost<HomeContract.HomeState, HomeContract.SideEffect>, ViewModel() {

    data class MenuItem(
        val id: String,
        val text: String,
        @DrawableRes val iconRes: Int
    )

    fun setDrawerMenuItems() = listOf(
        MenuItem("artist", "아티스트", R.drawable.icon_menu_item_artist),
        MenuItem("chart", "차트", R.drawable.icon_menu_item_chart),
        MenuItem("news", "뉴스", R.drawable.icon_menu_item_news),
        MenuItem("favorites", "즐겨찾기", R.drawable.icon_menu_item_favorites),
        MenuItem("saved", "저장됨", R.drawable.icon_menu_item_saved),
        MenuItem("settings", "설정", R.drawable.icon_menu_item_settings),
        MenuItem("customer_service", "고객센터", R.drawable.icon_menu_item_customer_service),
    )

    override val container: Container<HomeContract.HomeState, HomeContract.SideEffect> =
        container(
            initialState = HomeContract.HomeState()
        ) {
            getHomeItems()
        }

    fun getHomeItems() = intent {
        if (state.isLoading) return@intent
        reduce { state.copy(isLoading = true, errorMessage = null, chartUnavailable = false) }

        // A slow or unavailable provider must not hold back the other sections.
        coroutineScope {
            launch {
                val news = getNewsLatestUseCase(3).getOrNull()?.data
                reduce {
                    state.copy(
                        newsItem = news ?: state.newsItem,
                        errorMessage = if (news == null) PARTIAL_ERROR else state.errorMessage
                    )
                }
            }
            launch {
                val streams = getStreamingEventsUseCase().getOrNull()?.data?.items
                reduce {
                    state.copy(
                        streamingEventItem = streams ?: state.streamingEventItem,
                        errorMessage = if (streams == null) PARTIAL_ERROR else state.errorMessage
                    )
                }
            }
            launch {
                val scheduled = getScheduledEventsUseCase().getOrNull()?.content
                reduce { state.copy(scheduledItem = scheduled ?: state.scheduledItem) }
            }
            launch {
                val chart = getKoreaTopTracksUseCase(limit = 5).getOrNull()
                reduce {
                    state.copy(
                        chartTracks = chart ?: state.chartTracks,
                        chartUnavailable = chart == null
                    )
                }
            }
            refreshPosts().join()
        }
        reduce { state.copy(isLoading = false) }
    }

    fun refreshPosts() = intent {
        val uid = getUserIdUseCase()
        if (uid.isNullOrBlank()) {
            reduce { state.copy(posts = emptyList()) }
            return@intent
        }
        val posts = getPostsUseCase(null, uid).getOrNull()
        if (uid != getUserIdUseCase()) return@intent
        reduce {
            state.copy(
                posts = posts ?: state.posts,
                errorMessage = if (posts == null) PARTIAL_ERROR else state.errorMessage
            )
        }
    }

    private companion object {
        const val PARTIAL_ERROR = "일부 소식을 불러오지 못했습니다. 아래로 당겨 다시 시도해 주세요."
    }

    /**
    * 화면 이동
    * */
    fun goSearchScreen() = intent {
        postSideEffect(HomeContract.SideEffect.NavigateSearch)
    }

    fun goNotificationScreen() = intent {
        postSideEffect(HomeContract.SideEffect.NavigateNotification)
    }

    fun goArtistScreen() = intent {
        postSideEffect(HomeContract.SideEffect.NavigateArtist)
    }

    fun goCommunityScreen() = intent {
        postSideEffect(HomeContract.SideEffect.NavigateCommunity)
    }

    fun goCommunityDetailScreen(postId: String) = intent {
        postSideEffect(HomeContract.SideEffect.NavigateCommunityDetail(postId))
    }

    fun goChartScreen() = intent {
        postSideEffect(HomeContract.SideEffect.NavigateChart)
    }

    fun goNewsScreen() = intent {
        postSideEffect(HomeContract.SideEffect.NavigateNews)
    }
    fun goNewsDetailScreen(newsId: String) = intent {
        postSideEffect(HomeContract.SideEffect.NavigateNewsDetail(newsId))
    }

    fun goConcertScreen() = intent {
        postSideEffect(HomeContract.SideEffect.NavigateConcert)
    }

    fun goTicketsScreen() = intent {
        postSideEffect(HomeContract.SideEffect.NavigateTickets)
    }

    fun goMembershipScreen() = intent {
        postSideEffect(HomeContract.SideEffect.NavigateMembership)
    }

    fun goAdsScreen() = intent {
        postSideEffect(HomeContract.SideEffect.NavigateAds)
    }

    fun goFavoritesScreen() = intent {
        postSideEffect(HomeContract.SideEffect.NavigateFavorites)
    }

    fun goSavedScreen() = intent {
        postSideEffect(HomeContract.SideEffect.NavigateSaved)
    }

    fun goSettingsScreen() = intent {
        postSideEffect(HomeContract.SideEffect.NavigateSettings)
    }

    fun goSupportScreen() = intent {
        postSideEffect(HomeContract.SideEffect.NavigateSupport)
    }

    fun goLiveScreen() = intent {
        postSideEffect(HomeContract.SideEffect.NavigateLive)
    }

    fun goLiveDetailScreen(liveId: String) = intent {
        postSideEffect(HomeContract.SideEffect.NavigateLiveDetail(liveId))
    }
}
