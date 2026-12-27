package com.aos.fanpulse.presentation.news

import androidx.lifecycle.ViewModel
import com.aos.fanpulse.domain.usecase.GetNewsLatestUseCase
import com.aos.fanpulse.presentation.common.FilterRadioButtonItem
import dagger.hilt.android.lifecycle.HiltViewModel
import org.orbitmvi.orbit.Container
import org.orbitmvi.orbit.ContainerHost
import org.orbitmvi.orbit.viewmodel.container
import javax.inject.Inject

@HiltViewModel
class NewsViewModel@Inject constructor(
    private val getNewsLatestUseCase: GetNewsLatestUseCase,
): ContainerHost<NewsContract.NewsState, NewsContract.SideEffect>, ViewModel() {

    override val container: Container<NewsContract.NewsState, NewsContract.SideEffect> =
        container(initialState = NewsContract.NewsState()){
            getNewsItems()
        }

    fun setFilterRadioButtonItems() = listOf(
        FilterRadioButtonItem("전체", null, true),
        FilterRadioButtonItem("뉴스",null, false),
        FilterRadioButtonItem("공연",null, false),
        FilterRadioButtonItem("차트",null, false),
        FilterRadioButtonItem("발매",null, false),
    )

    fun goNewsDetail(newsId: String) = intent {
        postSideEffect(NewsContract.SideEffect.NavigateNewsDetail(newsId))
    }

    fun getNewsItems() = intent {
        reduce { state.copy(isLoading = true, errorMessage = null) }

        val result = getNewsLatestUseCase(3)
        reduce {
            state.copy(
                isLoading = false,
                newsItem = result.getOrNull()?.data.orEmpty(),
                errorMessage = if (result.isFailure) "뉴스 데이터를 불러오지 못했습니다." else null
            )
        }
    }
}
