package com.wird.quran.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.wird.quran.ui.components.UpdateDialog
import com.wird.quran.ui.screens.AdhkarScreen
import com.wird.quran.ui.screens.AudioScreen
import com.wird.quran.ui.screens.HomeScreen
import com.wird.quran.ui.screens.IndexAndSearchScreen
import com.wird.quran.ui.screens.MoreSettingsScreen
import com.wird.quran.ui.screens.MushafScreen
import com.wird.quran.ui.screens.PrayerTimesScreen
import com.wird.quran.ui.screens.QiblaScreen
import com.wird.quran.ui.screens.WirdSetupScreen
import com.wird.quran.viewmodel.WirdViewModel

sealed class WirdRoute(val route: String, val labelAr: String, val icon: ImageVector? = null) {
    data object Home : WirdRoute("home", "الرئيسية", Icons.Default.Home)
    data object Mushaf : WirdRoute("mushaf", "المصحف", Icons.Default.MenuBook)
    data object Audio : WirdRoute("audio", "الاستماع", Icons.Default.Headphones)
    data object Adhkar : WirdRoute("adhkar", "الأذكار", Icons.Default.AutoAwesome)
    data object More : WirdRoute("more", "المزيد", Icons.Default.MoreHoriz)
    data object Index : WirdRoute("index", "الفهرس")
    data object WirdSetup : WirdRoute("wird_setup", "خطة الورد")
    data object Prayers : WirdRoute("prayers", "مواقيت الصلاة")
    data object Qibla : WirdRoute("qibla", "القبلة")
}

private val bottomTabs = listOf(
    WirdRoute.Home,
    WirdRoute.Mushaf,
    WirdRoute.Audio,
    WirdRoute.Adhkar,
    WirdRoute.More
)

@Composable
fun WirdNavHost(
    viewModel: WirdViewModel,
    initialRoute: String? = null,
    initialTarget: String? = null,
    initialPage: Int? = null
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val statusMessage by viewModel.statusMessage.collectAsState()
    val updateState by viewModel.updateState.collectAsState()
    val prefs by viewModel.prefsState.collectAsState()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    var focusModeActive by remember { mutableStateOf(false) }

    LaunchedEffect(statusMessage) {
        statusMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearStatusMessage()
        }
    }

    LaunchedEffect(initialRoute, initialTarget, initialPage) {
        when (initialTarget) {
            "ribbon" -> viewModel.onPageRead(prefs.ribbonPage)
            "wird_start" -> viewModel.onPageRead(viewModel.currentWirdPlan(prefs).startPage)
            else -> if (initialPage != null) viewModel.onPageRead(initialPage)
        }
        if (initialRoute == "mushaf" || initialRoute == "adhkar") {
            navController.navigate(initialRoute) { launchSingleTop = true }
        }
    }

    val showBottomBar = (currentRoute in bottomTabs.map { it.route }) &&
        !(currentRoute == WirdRoute.Mushaf.route && focusModeActive)

    UpdateDialog(
        state = updateState,
        onStartDownload = { info -> viewModel.downloadAndInstallUpdate(info) },
        onDismiss = { viewModel.dismissUpdateDialog() }
    )

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ) {
                    bottomTabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { tab.icon?.let { Icon(it, contentDescription = tab.labelAr) } },
                            label = { Text(tab.labelAr, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = WirdRoute.Home.route,
            modifier = Modifier.padding(padding)
        ) {
            composable(WirdRoute.Home.route) {
                HomeScreen(
                    viewModel = viewModel,
                    onStartWird = { page ->
                        viewModel.onPageRead(page)
                        navController.navigate(WirdRoute.Mushaf.route)
                    },
                    onOpenWirdSetup = { navController.navigate(WirdRoute.WirdSetup.route) },
                    onOpenMushaf = { navController.navigate(WirdRoute.Mushaf.route) },
                    onOpenAudio = { navController.navigate(WirdRoute.Audio.route) },
                    onOpenAdhkar = { navController.navigate(WirdRoute.Adhkar.route) },
                    onOpenPrayers = { navController.navigate(WirdRoute.Prayers.route) },
                    onOpenIndex = { navController.navigate(WirdRoute.Index.route) }
                )
            }
            composable(WirdRoute.Mushaf.route) {
                MushafScreen(
                    viewModel = viewModel,
                    focusMode = focusModeActive,
                    onToggleFocusMode = { focusModeActive = !focusModeActive },
                    onOpenIndex = { navController.navigate(WirdRoute.Index.route) }
                )
            }
            composable(WirdRoute.Audio.route) { AudioScreen(viewModel = viewModel) }
            composable(WirdRoute.Adhkar.route) { AdhkarScreen(viewModel = viewModel) }
            composable(WirdRoute.More.route) {
                MoreSettingsScreen(
                    viewModel = viewModel,
                    onOpenPrayers = { navController.navigate(WirdRoute.Prayers.route) },
                    onOpenQibla = { navController.navigate(WirdRoute.Qibla.route) },
                    onOpenWirdSetup = { navController.navigate(WirdRoute.WirdSetup.route) }
                )
            }
            composable(WirdRoute.Index.route) {
                IndexAndSearchScreen(
                    viewModel = viewModel,
                    onJumpToPage = { page ->
                        viewModel.onPageRead(page)
                        navController.navigate(WirdRoute.Mushaf.route) {
                            popUpTo(WirdRoute.Home.route)
                        }
                    },
                    onBack = { navController.popBackStack() }
                )
            }
            composable(WirdRoute.WirdSetup.route) {
                WirdSetupScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
            }
            composable(WirdRoute.Prayers.route) {
                PrayerTimesScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
            }
            composable(WirdRoute.Qibla.route) {
                QiblaScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
            }
        }
    }
}
