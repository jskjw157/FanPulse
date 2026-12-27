package com.aos.fanpulse.data.repository

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.aos.fanpulse.domain.repository.DisplayPreferences
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SettingRepositoryTest {
    @get:Rule val folder = TemporaryFolder()

    private suspend fun withStore(block: suspend (SettingRepositoryImpl) -> Unit) {
        val job = SupervisorJob()
        val store = PreferenceDataStoreFactory.create(scope = CoroutineScope(job + Dispatchers.IO)) {
            folder.root.resolve("test.preferences_pb")
        }
        try {
            block(SettingRepositoryImpl(store))
        } finally {
            job.cancelAndJoin()
        }
    }

    @Test fun favoritesAreIsolatedAndPersistAcrossRestart() = runBlocking {
        withStore { repository ->
            repository.setFavorite("userA", "first", true)
            repository.setFavorite("userA", "first", true)
            repository.setFavorite("userA", "second", true)
            assertTrue(repository.favoriteArtists("userB").first().isEmpty())
            repository.setFavorite("userB", "first", true)
            repository.setFavorite("userA", "first", false)
        }
        withStore { repository ->
            assertEquals(setOf("second"), repository.favoriteArtists("userA").first())
            assertEquals(setOf("first"), repository.favoriteArtists("userB").first())
            assertTrue(runCatching { repository.setFavorite("", "id", true) }.isFailure)
        }
    }

    @Test fun devicePreferencesSurviveRestartAndThemeCanFollowSystemAgain() = runBlocking {
        withStore { repository ->
            assertEquals(DisplayPreferences(), repository.display.first())
            assertNull(repository.notificationChoice.first())
            repository.setDarkTheme(true)
            repository.setEnglish(true)
            repository.setNotificationEnabled(false)
        }
        withStore { repository ->
            assertEquals(DisplayPreferences(true, true), repository.display.first())
            assertFalse(repository.isNotificationEnabled.first())
            assertEquals(false, repository.notificationChoice.first())
            repository.setNotificationEnabled(true)
            assertEquals(true, repository.notificationChoice.first())
            repository.setDarkTheme(null)
            assertEquals(DisplayPreferences(null, true), repository.display.first())
        }
    }
}
