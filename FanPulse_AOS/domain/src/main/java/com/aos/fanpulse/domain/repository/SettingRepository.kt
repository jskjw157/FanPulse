package com.aos.fanpulse.domain.repository

import kotlinx.coroutines.flow.Flow

data class DisplayPreferences(val darkTheme: Boolean? = null, val english: Boolean = false)

interface SettingRepository {
    val display: Flow<DisplayPreferences>
    suspend fun setDarkTheme(enabled: Boolean?)
    suspend fun setEnglish(enabled: Boolean)
    /** Null until the user explicitly chooses whether to receive push notifications. */
    val notificationChoice: Flow<Boolean?>
    val isNotificationEnabled: Flow<Boolean>
    suspend fun setNotificationEnabled(isEnabled: Boolean)
    fun favoriteArtists(uid: String): Flow<Set<String>>
    suspend fun setFavorite(uid: String, artistId: String, favorite: Boolean)
}
