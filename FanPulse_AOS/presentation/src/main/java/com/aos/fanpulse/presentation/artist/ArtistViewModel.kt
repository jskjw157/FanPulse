package com.aos.fanpulse.presentation.artist

import androidx.lifecycle.ViewModel
import com.aos.fanpulse.domain.usecase.GetArtistUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import org.orbitmvi.orbit.ContainerHost
import org.orbitmvi.orbit.viewmodel.container
import javax.inject.Inject

@HiltViewModel
class ArtistViewModel @Inject constructor(
    private val getArtistUseCase: GetArtistUseCase
) : ContainerHost<ArtistContract.ArtistState, Nothing>, ViewModel() {
    override val container = container<ArtistContract.ArtistState, Nothing>(ArtistContract.ArtistState(isLoading = true)) {
        getArtists()
    }

    fun getArtists() = intent {
        reduce { state.copy(isLoading = true, errorMessage = null) }
        val result = getArtistUseCase.allActive()
        reduce {
            ArtistContract.ArtistState(
                artists = result.getOrDefault(emptyList()),
                errorMessage = if (result.isFailure) "아티스트 목록을 불러오지 못했어요." else null
            )
        }
    }
}
