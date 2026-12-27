package com.aos.fanpulse.presentation.artist

import androidx.lifecycle.ViewModel
import com.aos.fanpulse.domain.usecase.GetArtistDetailUseCase
import com.aos.fanpulse.domain.usecase.GetNewsListUseCase
import com.aos.fanpulse.presentation.artist.ArtistDetailContract.ArtistDetailState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import org.orbitmvi.orbit.ContainerHost
import org.orbitmvi.orbit.viewmodel.container
import javax.inject.Inject

@HiltViewModel
class ArtistDetailViewModel @Inject constructor(
    private val getArtistDetailUseCase: GetArtistDetailUseCase,
    private val getNewsListUseCase: GetNewsListUseCase
) : ContainerHost<ArtistDetailState, Nothing>, ViewModel() {
    override val container = container<ArtistDetailState, Nothing>(ArtistDetailState(isLoading = true))

    fun getArtistDetail(artistId: String) = intent {
        if (state.artistDetail?.id == artistId) return@intent
        reduce { ArtistDetailState(isLoading = true) }
        val artist = try {
            val response = getArtistDetailUseCase(artistId)
            check(response.success && response.data.id == artistId)
            response.data
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            reduce { ArtistDetailState(errorMessage = "아티스트 정보를 불러오지 못했어요.") }
            return@intent
        }
        reduce { ArtistDetailState(artistDetail = artist, loadingIntroduction = artist.description.isNullOrBlank()) }
        if (artist.description.isNullOrBlank()) loadIntroduction()
    }

    fun loadIntroduction() = intent {
        val artist = state.artistDetail ?: return@intent
        reduce { state.copy(loadingIntroduction = true, introductionFailed = false) }
        try {
            val intro = getArtistDetailUseCase.introductionFor(artist)
            reduce {
                if (state.artistDetail?.id != artist.id) state
                else state.copy(introduction = intro, loadingIntroduction = false)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            reduce {
                if (state.artistDetail?.id != artist.id) state
                else state.copy(loadingIntroduction = false, introductionFailed = true)
            }
        }
    }

    fun loadNews() = intent {
        val id = state.artistDetail?.id ?: return@intent
        if (state.newsItems != null) return@intent
        reduce { state.copy(newsFailed = false) }
        val result = getNewsListUseCase(artistId = id)
        result.exceptionOrNull()?.let { if (it is CancellationException) throw it }
        reduce {
            if (state.artistDetail?.id != id) state
            else state.copy(
                newsItems = result.getOrNull()?.content?.filter { it.artistId == id }?.distinctBy { it.id },
                newsFailed = result.isFailure
            )
        }
    }
}
