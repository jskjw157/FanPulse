package com.aos.fanpulse.navigation

import androidx.lifecycle.ViewModelStore
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.compose.composable
import androidx.navigation.createGraph
import androidx.navigation.navArgument
import androidx.navigation.navigation
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.util.concurrent.FutureTask
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NavigationActionsTest {
    private lateinit var controller: NavHostController
    private lateinit var actions: NavigationActions
    private val store = ViewModelStore()

    @Before
    fun setUp() = onMainThread {
        controller = NavHostController(InstrumentationRegistry.getInstrumentation().targetContext)
        controller.setViewModelStore(store)
        controller.navigatorProvider.addNavigator(ComposeNavigator())
        controller.graph = controller.createGraph(startDestination = SubScreen.Login.route) {
            composable(SubScreen.Login.route) {}
            navigation(startDestination = MainTabScreen.Home.route, route = "main_tab") {
                MainTabScreen.tabItems.forEach { tab -> composable(tab.route) {} }
            }
            composable(SubScreen.Search.route) {}
            composable(SubScreen.Settings.route) {}
            composable(
                SubScreen.NewsDetail.route,
                arguments = listOf(navArgument("newsId") { type = NavType.StringType })
            ) {}
        }
        actions = NavigationActions(controller)
    }

    @After
    fun tearDown() = onMainThread {
        store.clear()
    }

    @Test
    fun tabSwitchRestoresTabAndBackReturnsToHome() = onMainThread {
        actions.navigateHome()
        actions.navigateToTab(MainTabScreen.Community)
        controller.currentBackStackEntry!!.savedStateHandle["marker"] = "community"

        actions.navigateToTab(MainTabScreen.Live)
        actions.navigateToTab(MainTabScreen.Community)
        assertEquals("community", controller.currentBackStackEntry!!.savedStateHandle.get<String>("marker"))

        assertTrue(controller.popBackStack())
        assertEquals(MainTabScreen.Home.route, controller.currentDestination?.route)
    }

    @Test
    fun logoutClearsCurrentScreenAndSavedTabState() = onMainThread {
        actions.navigateHome()
        actions.navigateToTab(MainTabScreen.Community)
        controller.currentBackStackEntry!!.savedStateHandle["marker"] = "old account"
        actions.navigateToTab(MainTabScreen.My)
        actions.navigateSettings()
        actions.navigateAfterLogout()

        assertEquals(SubScreen.Login.route, controller.currentDestination?.route)
        assertEquals(null, controller.previousBackStackEntry)
        actions.navigateHome()
        actions.navigateToTab(MainTabScreen.Community)
        assertEquals(null, controller.currentBackStackEntry!!.savedStateHandle.get<String>("marker"))
    }

    @Test
    fun encodedSearchResultReturnsToSearch() = onMainThread {
        val newsId = "news?id=1/2#section"
        actions.navigateHome()
        actions.navigateSearch()
        actions.navigateNewsDetail(newsId)

        assertEquals(newsId, controller.currentBackStackEntry?.arguments?.getString("newsId"))
        assertTrue(controller.popBackStack())
        assertEquals(SubScreen.Search.route, controller.currentDestination?.route)
    }

    private fun onMainThread(block: () -> Unit) {
        val task = FutureTask { block() }
        InstrumentationRegistry.getInstrumentation().runOnMainSync(task)
        task.get()
    }
}
