package com.nh.videocompressor.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.navArgument
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.nh.videocompressor.AppViewModel
import com.nh.videocompressor.ui.screens.AboutScreen
import com.nh.videocompressor.ui.screens.AppSettingsScreen
import com.nh.videocompressor.ui.screens.SettingsCategory
import com.nh.videocompressor.ui.screens.SettingsCategoryScreen
import com.nh.videocompressor.ui.screens.CompletedScreen
import com.nh.videocompressor.ui.screens.HomeScreen
import com.nh.videocompressor.ui.screens.MyVideosScreen
import com.nh.videocompressor.ui.screens.OptionsScreen
import com.nh.videocompressor.ui.screens.PickerScreen
import com.nh.videocompressor.ui.screens.ProgressScreen
import com.nh.videocompressor.ui.screens.SplashScreen
import com.nh.videocompressor.ui.theme.Blue
import com.nh.videocompressor.ui.theme.Ink

object Routes {
    const val SPLASH = "splash"
    const val HOME = "home"
    const val PICKER = "picker"
    const val OPTIONS = "options"
    const val PROGRESS = "progress"
    const val COMPLETED = "completed"
    const val MY_VIDEOS = "my_videos"
    const val SETTINGS = "settings"
    const val ABOUT = "about"
    const val SETTINGS_CATEGORY = "settings_category/{id}"
}

private data class BottomItem(val route: String, val label: String, val icon: ImageVector)

private val bottomItems = listOf(
    BottomItem(Routes.HOME, "Home", Icons.Rounded.Home),
    BottomItem(Routes.MY_VIDEOS, "My Videos", Icons.Rounded.VideoLibrary),
    BottomItem(Routes.SETTINGS, "Settings", Icons.Rounded.Settings)
)

@Composable
fun AppRoot(vm: AppViewModel) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(Unit) { vm.messages.collect { snackbar.showSnackbar(it) } }

    val darkRoute = route == Routes.SPLASH || route == Routes.PROGRESS

    Scaffold(
        containerColor = if (darkRoute) Ink else MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            if (bottomItems.any { it.route == route }) {
                Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 24.dp, vertical = 6.dp)) {
                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 8.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(5.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            bottomItems.forEach { item ->
                                val sel = route == item.route
                                Row(
                                    Modifier.clip(RoundedCornerShape(20.dp))
                                        .background(if (sel) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                                        .clickable { navigateTab(nav, item.route) }
                                        .padding(horizontal = if (sel) 14.dp else 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        item.icon, contentDescription = item.label,
                                        tint = if (sel) Blue else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(21.dp)
                                    )
                                    if (sel) {
                                        Spacer(Modifier.width(8.dp))
                                        Text(item.label, color = Blue, style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    ) { inner ->
        NavHost(nav, startDestination = Routes.SPLASH, modifier = Modifier.padding(inner)) {
            composable(Routes.SPLASH) {
                SplashScreen(vm) {
                    nav.navigate(Routes.HOME) { popUpTo(Routes.SPLASH) { inclusive = true } }
                }
            }
            composable(Routes.HOME) {
                HomeScreen(
                    vm,
                    onSelectVideo = { nav.navigate(Routes.PICKER) },
                    onMyVideos = { navigateTab(nav, Routes.MY_VIDEOS) },
                    onSettings = { navigateTab(nav, Routes.SETTINGS) },
                    onOpenProgress = { nav.navigate(Routes.PROGRESS) },
                    onOpenResult = { nav.navigate(Routes.COMPLETED) }
                )
            }
            composable(Routes.PICKER) {
                PickerScreen(vm, onBack = { nav.popBackStack() }, onContinue = { nav.navigate(Routes.OPTIONS) })
            }
            composable(Routes.OPTIONS) {
                OptionsScreen(vm, onBack = { nav.popBackStack() }, onStarted = { nav.navigate(Routes.PROGRESS) })
            }
            composable(Routes.PROGRESS) {
                ProgressScreen(
                    vm,
                    onFinished = {
                        nav.navigate(Routes.COMPLETED) { popUpTo(Routes.PROGRESS) { inclusive = true } }
                    },
                    onLeave = { nav.popBackStack() }
                )
            }
            composable(Routes.COMPLETED) {
                CompletedScreen(
                    vm,
                    onAnother = {
                        vm.resetJob()
                        nav.navigate(Routes.PICKER) { popUpTo(Routes.HOME) }
                    },
                    onLeave = { nav.popBackStack() }
                )
            }
            composable(Routes.MY_VIDEOS) { MyVideosScreen(vm) }
            composable(Routes.SETTINGS) {
                AppSettingsScreen(
                    vm,
                    onCategory = { nav.navigate("settings_category/${it.id}") },
                    onAbout = { nav.navigate(Routes.ABOUT) }
                )
            }
            composable(
                Routes.SETTINGS_CATEGORY,
                arguments = listOf(navArgument("id") { type = NavType.StringType })
            ) { entry ->
                SettingsCategoryScreen(
                    vm,
                    SettingsCategory.fromId(entry.arguments?.getString("id")),
                    onBack = { nav.popBackStack() }
                )
            }
            composable(Routes.ABOUT) { AboutScreen(vm, onBack = { nav.popBackStack() }) }
        }
    }
}

private fun navigateTab(nav: NavHostController, route: String) {
    nav.navigate(route) {
        popUpTo(Routes.HOME) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
