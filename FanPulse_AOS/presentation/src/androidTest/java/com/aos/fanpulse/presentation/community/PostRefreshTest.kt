package com.aos.fanpulse.presentation.community

import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.test.junit4.createComposeRule
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class PostRefreshTest {
    @get:Rule val compose = createComposeRule()

    @Test fun restoredTabsRefreshOnceAfterPostsOrProfileChange() {
        val tab = mutableStateOf("community")
        val revision = mutableIntStateOf(0)
        val refreshed = mutableListOf<String>()
        compose.setContent {
            val holder = rememberSaveableStateHolder()
            val current = tab.value
            holder.SaveableStateProvider(current) {
                RefreshChangedPosts(revision.intValue) { refreshed.add(current) }
            }
        }
        compose.runOnIdle { tab.value = "home" }
        compose.runOnIdle { revision.intValue++ }
        compose.runOnIdle { tab.value = "community" }
        compose.runOnIdle { tab.value = "home" }
        compose.runOnIdle { assertEquals(listOf("home", "community"), refreshed) }
    }
}
