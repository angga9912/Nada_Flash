package id.nadaflash.app.ui

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import id.nadaflash.app.ui.navigation.NadaFlashNavHost
import id.nadaflash.app.ui.navigation.Routes
import id.nadaflash.app.ui.navigation.TopLevelDestination

/**
 * Kerangka utama: bottom navigation 5 tab + FAB "Service Baru".
 * Bottom bar dan FAB hanya tampil di 5 layar tab, bukan di layar form/detail.
 */
@Composable
fun NadaFlashRoot() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val isTopLevel = TopLevelDestination.entries.any { it.route == currentRoute }

    Scaffold(
        bottomBar = {
            if (isTopLevel) {
                NavigationBar {
                    TopLevelDestination.entries.forEach { destination ->
                        NavigationBarItem(
                            selected = currentRoute == destination.route,
                            onClick = {
                                navController.navigate(destination.route) {
                                    // Satu tumpukan per tab; state tiap tab (scroll, filter) dipulihkan.
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(destination.icon, contentDescription = null) },
                            label = { Text(destination.label) },
                            alwaysShowLabel = true
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            if (isTopLevel) {
                ExtendedFloatingActionButton(
                    onClick = { navController.navigate(Routes.SERVICE_NEW) },
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text("Service Baru") }
                )
            }
        }
    ) { innerPadding ->
        NadaFlashNavHost(
            navController = navController,
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
        )
    }
}
