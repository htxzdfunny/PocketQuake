package top.qmqaq.pquake.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import top.qmqaq.pquake.ui.MainViewModel
import top.qmqaq.pquake.ui.about.AboutScreen
import top.qmqaq.pquake.ui.detail.DetailScreen
import top.qmqaq.pquake.ui.home.HomeScreen
import top.qmqaq.pquake.ui.history.InformationScreen
import top.qmqaq.pquake.ui.settings.SettingsScreen

data class NavItem(
    val route: String,
    val label: String,
    val icon: ImageVector,
)

@Composable
fun PocketQuakeNav(
    onStartService: () -> Unit,
    onStopService: () -> Unit,
    canUseFullScreenIntent: () -> Boolean,
    onOpenFullScreenIntentSettings: () -> Unit,
    onViewModelReady: (MainViewModel) -> Unit,
    onAutoLocate: () -> Unit,
    viewModel: MainViewModel = viewModel(),
) {
    LaunchedEffect(viewModel) {
        onViewModelReady(viewModel)
    }
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val bottomNavItems = listOf(
        NavItem("home", "首页", Icons.Default.Home),
        NavItem("info", "信息", Icons.Default.Info),
        NavItem("settings", "设置", Icons.Default.Settings),
        NavItem("about", "关于", Icons.Default.Info),
    )

    val showBottomBar = currentDestination?.route in bottomNavItems.map { it.route }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    bottomNavItems.forEach { item ->
                        NavigationBarItem(
                            selected = currentDestination?.hierarchy?.any { it.route == item.route } == true,
                            onClick = {
                                navController.navigate(item.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(imageVector = item.icon, contentDescription = item.label) },
                            label = { Text(item.label) },
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.padding(innerPadding),
        ) {
            composable("home") {
                HomeScreen(
                    viewModel = viewModel,
                    onStartService = onStartService,
                    onStopService = onStopService,
                    onEventClick = { event ->
                        viewModel.selectEvent(event)
                        navController.navigate("detail")
                    },
                )
            }
            composable("detail") {
                val event by viewModel.selectedEvent.collectAsState()
                val settings by viewModel.settingsState.collectAsState()
                val eventStations by viewModel.selectedEventStations.collectAsState()
                if (event != null) {
                    DetailScreen(
                        event = event!!,
                        onBack = {
                            viewModel.clearSelectedEvent()
                            navController.popBackStack()
                        },
                        userLatitude = settings.userLatitude,
                        userLongitude = settings.userLongitude,
                        stationFrame = eventStations,
                    )
                }
            }
            composable("info") {
                InformationScreen(
                    viewModel = viewModel,
                    onHistoryEventClick = { historyEvent ->
                        viewModel.selectEvent(historyEvent.toQuakeEvent())
                        navController.navigate("detail")
                    },
                )
            }
            composable("settings") {
                SettingsScreen(
                    viewModel = viewModel,
                    canUseFullScreenIntent = canUseFullScreenIntent,
                    onOpenFullScreenIntentSettings = onOpenFullScreenIntentSettings,
                    onAutoLocate = onAutoLocate,
                )
            }
            composable("about") {
                AboutScreen()
            }
        }
    }
}
