package com.aurox.gotham.presentation.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import com.aurox.gotham.presentation.theme.DarkerCardBackground
import com.aurox.gotham.presentation.theme.GoldenYellow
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
import com.aurox.gotham.presentation.home.HomeScreen
import com.aurox.gotham.presentation.onboarding.OnboardingScreen
import com.aurox.gotham.presentation.settings.SettingsScreen
import com.aurox.gotham.presentation.spot.SaveSpotScreen
import com.aurox.gotham.presentation.spot.SpotScreen
import com.aurox.gotham.presentation.ticket.detail.TicketDetailScreen
import com.aurox.gotham.presentation.ticket.list.TicketListScreen
import com.aurox.gotham.presentation.vehicle.add.AddEditVehicleScreen

@Composable
fun NavGraph(
    navController: NavHostController,
    startDestination: String,
    dataStore: DataStore<Preferences>,
    workManagerScheduler: WorkManagerScheduler
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val showBottomBar = currentRoute in listOf(
        Screen.Home.route,
        Screen.Settings.route
    ) || currentRoute?.startsWith("ticket_list") == true

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                val navItemColors = NavigationBarItemDefaults.colors(
                    selectedIconColor = GoldenYellow,
                    selectedTextColor = GoldenYellow,
                    indicatorColor = DarkerCardBackground,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
                NavigationBar(
                    containerColor = DarkerCardBackground
                ) {
                    NavigationBarItem(
                        selected = currentRoute == Screen.Home.route,
                        onClick = {
                            if (currentRoute != Screen.Home.route) {
                                navController.navigate(Screen.Home.route) {
                                    popUpTo(Screen.Home.route) { inclusive = true }
                                }
                            }
                        },
                        icon = {
                            Icon(
                                Icons.Default.Home,
                                contentDescription = stringResource(R.string.nav_home)
                            )
                        },
                        label = { Text(stringResource(R.string.nav_home)) },
                        colors = navItemColors
                    )
                    NavigationBarItem(
                        selected = currentRoute?.startsWith("ticket_list") == true,
                        onClick = {
                            if (currentRoute?.startsWith("ticket_list") != true) {
                                navController.navigate(Screen.TicketList.createRoute()) {
                                    popUpTo(Screen.Home.route)
                                }
                            }
                        },
                        icon = {
                            Icon(
                                Icons.Default.Receipt,
                                contentDescription = stringResource(R.string.nav_tickets)
                            )
                        },
                        label = { Text(stringResource(R.string.nav_tickets)) },
                        colors = navItemColors
                    )
                    NavigationBarItem(
                        selected = currentRoute == Screen.Settings.route,
                        onClick = {
                            if (currentRoute != Screen.Settings.route) {
                                navController.navigate(Screen.Settings.route) {
                                    popUpTo(Screen.Home.route)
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
                    navController.navigate(Screen.AddEditVehicle.createRoute())
                }
            )
        }

        composable(Screen.Home.route) {
            HomeScreen(
                onNavigateToAddVehicle = {
                    navController.navigate(Screen.AddEditVehicle.createRoute())
                },
                onNavigateToEditVehicle = { vehicleId ->
                    navController.navigate(Screen.AddEditVehicle.createRoute(vehicleId))
                },
                onNavigateToSpot = { vehicleId ->
                    navController.navigate(Screen.Spot.createRoute(vehicleId))
                },
                onNavigateToSaveSpot = { vehicleId ->
                    navController.navigate(Screen.SaveSpot.createRoute(vehicleId))
                },
                onNavigateToTickets = { vehicleId ->
                    navController.navigate(Screen.TicketList.createRoute(vehicleId, "UNPAID"))
                }
            )
        }


        composable(
            route = Screen.TicketList.route,
            arguments = listOf(
                navArgument(Screen.TicketList.ARG_VEHICLE_ID) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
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
                },
                onNavigateToSettings = {
                    navController.navigate(Screen.Settings.route)
                }
            )
        }

        composable(
            route = Screen.AddEditVehicle.route,
            arguments = listOf(
                navArgument(Screen.AddEditVehicle.ARG_VEHICLE_ID) {
                    type = NavType.StringType
                    defaultValue = "new"
                }
            )
        ) {
            AddEditVehicleScreen(
                onNavigateBack = {
                    navController.navigateUp()
                },
                onVehicleSaved = { isFirstVehicle ->
                    if (isFirstVehicle) {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Onboarding.route) { inclusive = true }
                        }
                    } else {
                        navController.navigateUp()
                    }
                },
                onVehicleDeleted = { wasLastVehicle ->
                    if (wasLastVehicle) {
                        navController.navigate(Screen.Onboarding.route) {
                            popUpTo(Screen.Home.route) { inclusive = true }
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

        composable(
            route = Screen.Spot.route,
            arguments = listOf(navArgument(Screen.Spot.ARG_VEHICLE_ID) { type = NavType.LongType })
        ) { entry ->
            val vehicleId = entry.arguments!!.getLong(Screen.Spot.ARG_VEHICLE_ID)
            SpotScreen(
                onBack = { navController.navigateUp() },
                onUpdateSpot = { navController.navigate(Screen.SaveSpot.createRoute(vehicleId)) }
            )
        }

        composable(
            route = Screen.SaveSpot.route,
            arguments = listOf(navArgument(Screen.SaveSpot.ARG_VEHICLE_ID) { type = NavType.LongType })
        ) { entry ->
            val vehicleId = entry.arguments!!.getLong(Screen.SaveSpot.ARG_VEHICLE_ID)
            SaveSpotScreen(
                onBack = { navController.navigateUp() },
                onSaved = {
                    navController.navigate(Screen.Spot.createRoute(vehicleId)) {
                        popUpTo(Screen.Home.route)
                    }
                }
            )
        }

        composable(Screen.Settings.route) {
            SettingsScreen(
                dataStore = dataStore,
                workManagerScheduler = workManagerScheduler
            )
        }
    }
    }
}
