package com.aos.fanpulse.navigation

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.aos.fanpulse.presentation.artist.ArtistDetailScreen
import com.aos.fanpulse.presentation.artist.ArtistScreen
import com.aos.fanpulse.presentation.chart.ChartScreen
import com.aos.fanpulse.presentation.community.CommunityDetailScreen
import com.aos.fanpulse.presentation.community.CommunityPostScreen
import com.aos.fanpulse.presentation.community.CommunityScreen
import com.aos.fanpulse.presentation.error.ErrorScreen
import com.aos.fanpulse.presentation.favorites.FavoritesScreen
import com.aos.fanpulse.presentation.home.HomeScreen
import com.aos.fanpulse.presentation.live.LiveDetailScreen
import com.aos.fanpulse.presentation.live.LiveScreen
import com.aos.fanpulse.presentation.login.LoginScreen
import com.aos.fanpulse.presentation.my.MyScreen
import com.aos.fanpulse.presentation.news.NewsDetailScreen
import com.aos.fanpulse.presentation.news.NewsScreen
import com.aos.fanpulse.presentation.notifications.NotificationsScreen
import com.aos.fanpulse.presentation.saved.SavedScreen
import com.aos.fanpulse.presentation.search.SearchScreen
import com.aos.fanpulse.presentation.settings.SettingsScreen
import com.aos.fanpulse.presentation.support.SupportScreen

@Composable
fun NavGraph(
    innerPadding: PaddingValues,
    googleWebClientId: String,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    startDestination: String = SubScreen.Login.route,
){
    val actions = NavigationActions(navController)
    // A restored tab can outlive the screen that edited the profile or changed a post.
    var postsRevision by rememberSaveable { mutableIntStateOf(0) }

    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier
            .padding(innerPadding)
            .consumeWindowInsets(innerPadding)
    ){
        composable(SubScreen.Login.route) {
            LoginScreen(googleWebClientId = googleWebClientId) {
                actions.navigateHome()
            }
        }
        navigation(startDestination = MainTabScreen.Home.route, route = "main_tab") {
            composable(MainTabScreen.Home.route) { HomeScreen(
                postsRevision = postsRevision,
                goSearchScreen = { actions.navigateSearch() },
                goNotificationScreen = { actions.navigateNotifications() },
                goArtistScreen = { actions.navigateArtist() },
                goChartScreen = { actions.navigateChart() },
                goCommunityScreen = { actions.navigateToTab(MainTabScreen.Community) },
                goCommunityDetailScreen = {actions.navigateCommunityPostDetail(it)},
                goNewsScreen = { actions.navigateNews() },
                goNewsDetailScreen = {actions.navigateNewsDetail(it)},
                goFavoritesScreen = {actions.navigateFavorites()},
                goSavedScreen = {actions.navigateSaved()},
                goSettingsScreen = {actions.navigateSettings()},
                goSupportScreen = {actions.navigateSupport()},
                goLiveScreen = {actions.navigateToTab(MainTabScreen.Live)},
                goLiveDetailScreen = {actions.navigateLiveDetail(it)}
            )}
            composable(MainTabScreen.Community.route) {
                CommunityScreen(
                    goPostScreen = actions::navigateCommunityPost,
                    goSearchScreen = actions::navigateSearch,
                    goPostDetailScreen = actions::navigateCommunityPostDetail,
                    goNotificationScreen = actions::navigateNotifications,
                    postsRevision = postsRevision
                )
            }
            composable(MainTabScreen.My.route) { MyScreen(
                onProfileChanged = { postsRevision++ },
                goSettingScreen = { actions.navigateSettings() },
                goPostDetailScreen = { actions.navigateCommunityPostDetail(it) },
            )}

            composable(MainTabScreen.Live.route) {
                LiveScreen(
                    goSearchScreen = { actions.navigateSearch() },
                    goNotificationScreen = { actions.navigateNotifications() },
                    goLiveDetailScreen = { actions.navigateLiveDetail(it) }
                )
            }
        }

        composable(
            route = SubScreen.LiveDetail.route,
            arguments = listOf(navArgument("liveId") { type = NavType.StringType })
        ){ backStackEntry ->
            val liveId = backStackEntry.arguments?.getString("liveId") ?: return@composable
            LiveDetailScreen(
                liveId = liveId,
                onBackClick = { navController.popBackStack() }
            )
        }

        composable(SubScreen.CommunityPost.route) {
            CommunityPostScreen(
                onBackClick = { navController.popBackStack() },
                onPostCreated = {
                    postsRevision++
                    navController.popBackStack()
                }
            )
        }

        composable(
            route = SubScreen.CommunityPostDetail.route,
            arguments = listOf(navArgument("postId") { type = NavType.StringType })
        ) { backStackEntry ->

            val postId = backStackEntry.arguments?.getString("postId") ?: return@composable

            CommunityDetailScreen(
                postId = postId,
                onBackClick = { navController.popBackStack() },
                onBookmarkChanged = { postsRevision++ },
                onPostDeleted = {
                    postsRevision++
                    navController.popBackStack()
                }
            )
        }

        composable (SubScreen.Settings.route){
            SettingsScreen(
                onBackClick = { navController.popBackStack() },
                onLoggedOut = actions::navigateAfterLogout,
                goSupportScreen = actions::navigateSupport,
                openNotifications = actions::navigateNotifications,
                onProfileChanged = { postsRevision++ }
            )
        }

        composable (SubScreen.Error.route){
            ErrorScreen()
        }

        composable (SubScreen.Search.route){
            SearchScreen(
                onBackClick = { navController.popBackStack() },
                goLiveScreen = actions::navigateLiveDetail,
                goNewsScreen = actions::navigateNewsDetail
            )
        }

        composable(SubScreen.News.route) {
            NewsScreen(
                goSearchScreen = {actions.navigateSearch()},
                onBackClick = { navController.popBackStack() },
                goNewsDetailScreen = { actions.navigateNewsDetail(it)}
            )
        }

        composable (
            route = SubScreen.NewsDetail.route,
            arguments = listOf(navArgument("newsId") { type = NavType.StringType })
        ){ backStackEntry ->
            val newsId = backStackEntry.arguments?.getString("newsId") ?: return@composable
            NewsDetailScreen(
                newsId = newsId,
                onBackClick = { navController.popBackStack() }
            )
        }

        composable(SubScreen.Support.route) {
            SupportScreen(
                { navController.popBackStack() }
            )
        }

        composable(SubScreen.Saved.route) {
            SavedScreen(
                onBackClick = { navController.popBackStack() },
                openPost = actions::navigateCommunityPostDetail,
                openCommunity = { actions.navigateToTab(MainTabScreen.Community) },
                onChanged = { postsRevision++ }
            )
        }

        composable(SubScreen.Notifications.route) {
            NotificationsScreen({
                navController.popBackStack()
            })
        }

        composable(SubScreen.Favorites.route) {
            FavoritesScreen(
                onBackClick = { navController.popBackStack() },
                openArtist = actions::navigateArtistDetail,
                browse = actions::navigateArtist
            )
        }

        composable(SubScreen.Chart.route) {
            ChartScreen(
                onBackClick = { navController.popBackStack() }
            )
        }

        composable(SubScreen.Artist.route) {
            ArtistScreen(
                goSearchScreen = { actions.navigateSearch() },
                goNotificationScreen = { actions.navigateNotifications() },
                goArtistDetail = { actions.navigateArtistDetail(it) },
                onBackClick = { navController.popBackStack() }
            )
        }

        composable(
            route = SubScreen.ArtistDetail.route,
            arguments = listOf(navArgument("artistId") { type = NavType.StringType })
        ) { backStackEntry ->

            val artistId = backStackEntry.arguments?.getString("artistId") ?: return@composable

            ArtistDetailScreen(
                artistId = artistId,
                goNewsDetail = actions::navigateNewsDetail,
                onBackClick = { navController.popBackStack() }
            )
        }
    }
}
