package com.aos.fanpulse.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.aos.fanpulse.domain.repository.DisplayPreferences
import com.aos.fanpulse.domain.repository.SettingRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

private val Context.settingDataStore by preferencesDataStore(name = "fanpulse_settings")

@Singleton
class SettingRepositoryImpl internal constructor(
    private val store: DataStore<Preferences>
) : SettingRepository {
    @Inject constructor(@ApplicationContext context: Context) : this(context.settingDataStore)

    private val push = booleanPreferencesKey("notification_on")
    private val dark = booleanPreferencesKey("dark_theme")
    private val english = booleanPreferencesKey("english")
    private val preferences = store.data.catch { error ->
        if (error is IOException) emit(emptyPreferences()) else throw error
    }

    override val display = preferences.map {
        DisplayPreferences(it[dark], it[english] ?: false)
    }.distinctUntilChanged()

    override suspend fun setDarkTheme(enabled: Boolean?) {
        store.edit { if (enabled == null) it.remove(dark) else it[dark] = enabled }
    }

    override suspend fun setEnglish(enabled: Boolean) {
        store.edit { it[english] = enabled }
    }

    override val notificationChoice = preferences.map { it[push] }.distinctUntilChanged()
    override val isNotificationEnabled = notificationChoice.map { it ?: true }.distinctUntilChanged()

    override suspend fun setNotificationEnabled(isEnabled: Boolean) {
        store.edit { it[push] = isEnabled }
    }

    private fun favoritesKey(uid: String) = stringSetPreferencesKey("favorite_artists_" + uid)

    override fun favoriteArtists(uid: String): Flow<Set<String>> {
        require(uid.isNotBlank())
        val key = favoritesKey(uid)
        return store.data.map { it[key].orEmpty() }.distinctUntilChanged()
    }

    override suspend fun setFavorite(uid: String, artistId: String, favorite: Boolean) {
        require(uid.isNotBlank() && artistId.isNotBlank())
        val key = favoritesKey(uid)
        store.edit {
            val previous = it[key].orEmpty()
            it[key] = if (favorite) previous + artistId else previous - artistId
        }
    }
}
