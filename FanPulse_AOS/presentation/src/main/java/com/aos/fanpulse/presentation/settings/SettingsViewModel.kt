package com.aos.fanpulse.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aos.fanpulse.domain.repository.SettingRepository
import com.aos.fanpulse.domain.usecase.LogoutUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingRepository: SettingRepository,
    private val logoutUseCase: LogoutUseCase
): ViewModel(){
    enum class LogoutState { IDLE, IN_PROGRESS, COMPLETE, FAILED }

    private val _logoutState = MutableStateFlow(LogoutState.IDLE)
    val logoutState = _logoutState.asStateFlow()

    fun logout() {
        if (_logoutState.value == LogoutState.IN_PROGRESS || _logoutState.value == LogoutState.COMPLETE) return
        _logoutState.value = LogoutState.IN_PROGRESS
        viewModelScope.launch {
            _logoutState.value = if (logoutUseCase().isSuccess) LogoutState.COMPLETE else LogoutState.FAILED
        }
    }

    val isNotificationEnabled = settingRepository.isNotificationEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val display = settingRepository.display
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _saveFailed = MutableStateFlow(false)
    val saveFailed = _saveFailed.asStateFlow()

    private fun save(write: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                write()
                _saveFailed.value = false
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _saveFailed.value = true
            }
        }
    }

    fun setDarkTheme(value: Boolean?) = save { settingRepository.setDarkTheme(value) }
    fun setEnglish(value: Boolean) = save { settingRepository.setEnglish(value) }

    fun toggleNotification(enabled: Boolean) = save {
        settingRepository.setNotificationEnabled(enabled)
        syncChartNotifications(enabled) { _saveFailed.value = true }
    }
}
