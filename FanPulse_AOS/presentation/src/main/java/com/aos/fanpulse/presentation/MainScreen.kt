package com.aos.fanpulse.presentation

import com.aos.fanpulse.presentation.ui.theme.uiText
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.aos.fanpulse.navigation.MainTabScreen
import com.aos.fanpulse.navigation.NavGraph
import androidx.navigation.NavHostController
import com.aos.fanpulse.navigation.NavigationActions
import com.aos.fanpulse.navigation.SubScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(googleWebClientId: String) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    // 배경 이미지를 전체에 깔아줍니다.
    Box {
        Scaffold(
            contentWindowInsets = if (currentRoute == SubScreen.Login.route) {
                // The login background extends behind the system bars.
                WindowInsets(0, 0, 0, 0)
            } else {
                WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
            },
            bottomBar = {
                val isMainTab = MainTabScreen.tabItems.any { it.route == currentRoute }
                if (isMainTab) {
                    MyBottomNavigation(navController = navController)
                }
            }
        ) { innerPadding ->
            NavGraph(
                googleWebClientId = googleWebClientId,
                innerPadding = innerPadding,
                navController = navController
            )
        }
    }
}

@Composable
fun MyBottomNavigation(navController: NavHostController) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val actions = NavigationActions(navController)

    val colors = MaterialTheme.colorScheme
    NavigationBar(
        containerColor = colors.surfaceContainer,
        tonalElevation = 0.dp
    ) {
        MainTabScreen.tabItems.forEach { screen ->
            val isSelected = currentRoute == screen.route

            NavigationBarItem(
                selected = isSelected,
                onClick = { actions.navigateToTab(screen) },
                icon = {
                    Icon(
                        painter = painterResource(id = screen.iconRes),
                        contentDescription = null
                    )
                },
                label = {
                    Text(
                        text = uiText(screen.title, when (screen) {
                            MainTabScreen.Home -> "Home"
                            MainTabScreen.Community -> "Community"
                            MainTabScreen.Live -> "VOD"
                            MainTabScreen.My -> "Me"
                        }),
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = colors.primaryContainer,
                    selectedIconColor = colors.primary,
                    unselectedIconColor = colors.onSurfaceVariant,
                    selectedTextColor = colors.primary,
                    unselectedTextColor = colors.onSurfaceVariant
                )
            )
        }
    }
}
