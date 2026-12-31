package com.aurox.gotham.presentation.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.navArgument
import com.aurox.gotham.R
import com.aurox.gotham.data.worker.WorkManagerScheduler
import com.aurox.gotham.presentation.onboarding.OnboardingScreen
import com.aurox.gotham.presentation.settings.SettingsScreen
import com.aurox.gotham.presentation.spot.ParkingScreen
import com.aurox.gotham.presentation.spot.SaveSpotScreen
import com.aurox.gotham.presentation.theme.Asphalt
import com.aurox.gotham.presentation.theme.Envelope
import com.aurox.gotham.presentation.theme.Paint
import com.aurox.gotham.presentation.ticket.detail.TicketDetailScreen
import com.aurox.gotham.presentation.ticket.list.TicketListScreen
import com.aurox.gotham.presentation.vehicle.VehicleScreen

@Composable
fun NavGraph(
    navController: NavHostController,
    startDestination: String,
    unseenTickets: Int,
    dataStore: DataStore<Preferences>,
    workManagerScheduler: WorkManagerScheduler
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val showBottomBar = currentRoute in listOf(
        Screen.Parking.route,
        Screen.Settings.route
    ) || currentRoute?.startsWith("ticket_list") == true

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                val navItemColors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                    indicatorColor = MaterialTheme.colorScheme.primary,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    NavigationBarItem(
                        selected = currentRoute == Screen.Parking.route,
                        onClick = {
                            if (currentRoute != Screen.Parking.route) {
                                navController.navigate(Screen.Parking.route) {
                                    popUpTo(Screen.Parking.route) { inclusive = true }
                                }
                            }
                        },
                        icon = {
                            Icon(
                                Icons.Default.LocalParking,
                                contentDescription = stringResource(R.string.nav_parking)
                            )
                        },
                        label = { Text(stringResource(R.string.nav_parking)) },
                        colors = navItemColors
                    )
                    NavigationBarItem(
                        selected = currentRoute?.startsWith("ticket_list") == true,
                        onClick = {
                            if (currentRoute?.startsWith("ticket_list") != true) {
                                navController.navigate(Screen.TicketList.createRoute()) {
                                    popUpTo(Screen.Parking.route)
                                }
                            }
                        },
                        icon = {
                            BadgedBox(
                                badge = {
                                    if (unseenTickets > 0) {
                                        val onTickets = currentRoute?.startsWith("ticket_list") == true
                                        Badge(
                                            containerColor = if (onTickets) Paint else Envelope,
                                            contentColor = Asphalt
                                        ) { Text("$unseenTickets") }
                                    }
                                }
                            ) {
                                Icon(
                                    Icons.Default.Receipt,
                                    contentDescription = stringResource(R.string.nav_tickets)
                                )
                            }
                        },
                        label = { Text(stringResource(R.string.nav_tickets)) },
                        colors = navItemColors
                    )
                    NavigationBarItem(
                        selected = currentRoute == Screen.Settings.route,
                        onClick = {
                            if (currentRoute != Screen.Settings.route) {
                                navController.navigate(Screen.Settings.route) {
                                    popUpTo(Screen.Parking.route)
                                }
                            }
                        },
                        icon = {
                            Icon(
                                Icons.Default.Settings,
                                contentDescription = stringResource(R.string.nav_settings)
                            )
                        },
                        label = { Text(stringResource(R.string.nav_settings)) },
                        colors = navItemColors
                    )
                }
            }
        }
    ) { paddingValues ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.padding(paddingValues)
        ) {
        composable(Screen.Onboarding.route) {
            OnboardingScreen(
                onGetStarted = {
                    navController.navigate(Screen.Vehicle.route)
                }
            )
        }

        composable(Screen.Parking.route) {
            ParkingScreen(onSaveParking = { navController.navigate(Screen.SaveSpot.route) })
        }

        composable(
            route = Screen.TicketList.route,
            arguments = listOf(
                navArgument(Screen.TicketList.ARG_STATUS_FILTER) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
                navArgument(Screen.TicketList.ARG_VIEW_MODE) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
                navArgument(Screen.TicketList.ARG_FOCUS) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) {
            TicketListScreen(
                onTicketClick = { summonsNumber ->
                    navController.navigate(Screen.TicketDetail.createRoute(summonsNumber))
                }
            )
        }

        composable(Screen.Vehicle.route) {
            VehicleScreen(
                onBack = { navController.navigateUp() },
                onSaved = { isFirst ->
                    if (isFirst) {
                        navController.navigate(Screen.Parking.route) {
                            popUpTo(Screen.Onboarding.route) { inclusive = true }
                        }
                    } else {
                        navController.navigateUp()
                    }
                }
            )
        }

        composable(
            route = Screen.TicketDetail.route,
            arguments = listOf(
                navArgument(Screen.TicketDetail.ARG_SUMMONS_NUMBER) {
                    type = NavType.StringType
                }
            )
        ) {
            TicketDetailScreen(
                onBack = {
                    navController.navigateUp()
                },
                onViewOnMap = { summonsNumber ->
                    navController.navigate(
                        Screen.TicketList.createRoute(viewMode = "MAP", focus = summonsNumber)
                    )
                }
            )
        }

        composable(Screen.SaveSpot.route) {
            SaveSpotScreen(
                onBack = { navController.navigateUp() },
                onSaved = { navController.popBackStack(Screen.Parking.route, inclusive = false) }
            )
        }

        composable(Screen.Settings.route) {
            SettingsScreen(
                dataStore = dataStore,
                workManagerScheduler = workManagerScheduler,
                onEditVehicle = { navController.navigate(Screen.Vehicle.route) }
            )
        }
    }
    }
}
