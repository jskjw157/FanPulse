package com.aos.fanpulse.presentation.chart

import androidx.lifecycle.ViewModel
import com.aos.fanpulse.domain.usecase.GetKoreaTopTracksUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import org.orbitmvi.orbit.Container
import org.orbitmvi.orbit.ContainerHost
import org.orbitmvi.orbit.viewmodel.container
import javax.inject.Inject

@HiltViewModel
class ChartViewModel @Inject constructor(
    private val getKoreaTopTracksUseCase: GetKoreaTopTracksUseCase,
) : ContainerHost<ChartContract.ChartState, ChartContract.SideEffect>, ViewModel() {
    override val container: Container<ChartContract.ChartState, ChartContract.SideEffect> =
        container(
            initialState = ChartContract.ChartState()
        ) {
            getChartItems()
        }

    fun getChartItems() = intent {
        if (state.isLoading) return@intent
        reduce { state.copy(isLoading = true, errorMessage = null) }
        val result = getKoreaTopTracksUseCase()
        reduce {
            state.copy(
                isLoading = false,
                chartTracks = result.getOrNull() ?: state.chartTracks,
                errorMessage = if (result.isFailure) "지금은 차트를 불러올 수 없습니다." else null
            )
        }
    }
}
