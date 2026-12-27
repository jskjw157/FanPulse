package com.aos.fanpulse.presentation.favorites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aos.fanpulse.domain.repository.SettingRepository
import com.aos.fanpulse.domain.usecase.GetCurrentUserIdUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class FavoritesViewModel @Inject constructor(
    private val currentUser: GetCurrentUserIdUseCase,
    private val settings: SettingRepository
) : ViewModel() {
    private val owner = currentUser()?.takeIf { it.isNotBlank() }
    private val mutable = MutableStateFlow<Set<String>?>(null)
    val ids = mutable.asStateFlow()
    private val error = MutableStateFlow(false)
    val failed = error.asStateFlow()

    private var observer: Job? = null
    init { load() }

    fun load() {
        error.value = false
        observer?.cancel()
        observer = viewModelScope.launch {
            if (owner == null || owner != currentUser()) {
                mutable.value = null
                error.value = true
                return@launch
            }
            settings.favoriteArtists(owner).catch { error.value = true }.collect {
                if (owner == currentUser()) mutable.value = it else mutable.value = emptySet()
            }
        }
    }

    fun toggle(artistId: String) {
        val current = ids.value ?: return
        if (owner == null || owner != currentUser()) {
            mutable.value = null
            error.value = true
            return
        }
        viewModelScope.launch {
            try {
                settings.setFavorite(owner, artistId, artistId !in current)
                error.value = false
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                error.value = true
            }
        }
    }
}
