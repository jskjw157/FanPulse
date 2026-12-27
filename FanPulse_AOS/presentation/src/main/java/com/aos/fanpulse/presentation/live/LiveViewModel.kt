package com.aos.fanpulse.presentation.live

import androidx.lifecycle.ViewModel
import com.aos.fanpulse.domain.usecase.GetLiveEventsUseCase
import com.aos.fanpulse.domain.usecase.GetScheduledEventsUseCase
import com.aos.fanpulse.domain.usecase.GetStreamingEventsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import org.orbitmvi.orbit.Container
import org.orbitmvi.orbit.ContainerHost
import org.orbitmvi.orbit.viewmodel.container
import javax.inject.Inject

@HiltViewModel
class LiveViewModel@Inject constructor(
    private val getScheduledEventsUseCase: GetScheduledEventsUseCase,
    private val getStreamingEventsUseCase: GetStreamingEventsUseCase,
    private val getLiveEventsUseCase: GetLiveEventsUseCase,
): ContainerHost<LiveContract.LiveState, LiveContract.SideEffect>, ViewModel() {
    override val container: Container<LiveContract.LiveState, LiveContract.SideEffect> =
        container(
            initialState = LiveContract.LiveState()
        ) {
            getEvents()
        }

    fun getEvents() = intent {
        reduce {
            state.copy(
                isLoading = true,
                errorMessage = null
            )
        }

        coroutineScope {
            val streamEvents = async { getStreamingEventsUseCase() }
            val scheduledEvents = async { getScheduledEventsUseCase() }
            val liveEvents = async { getLiveEventsUseCase() }

            val streamResult = streamEvents.await()
            val scheduledResult = scheduledEvents.await()
            val liveResult = liveEvents.await()
            val hasVisibleError = streamResult.isFailure || liveResult.isFailure

            reduce {
                state.copy(
                    isLoading = false,
                    streamingEventItem = streamResult.getOrNull()?.data?.items ?: state.streamingEventItem,
                    scheduledItem = scheduledResult.getOrNull()?.content ?: state.scheduledItem,
                    liveItem = liveResult.getOrNull()?.content ?: state.liveItem,
                    errorMessage = if (hasVisibleError) "일부 방송 정보를 불러오지 못했습니다." else null
                )
            }
        }
    }

    fun goLiveDetailScreen(liveId: String) = intent {
        postSideEffect(LiveContract.SideEffect.NavigateLiveDetail(liveId))
    }
}