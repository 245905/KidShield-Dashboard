package com.dominik.control.kidshield.dashboard.ui.composable.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.dominik.control.kidshield.dashboard.data.repository.AuthManager
import com.dominik.control.kidshield.dashboard.data.repository.AuthState
import kotlinx.serialization.Serializable
import androidx.navigation.NavDestination.Companion.hasRoute

import com.dominik.control.kidshield.dashboard.ui.composable.screen.*
import com.dominik.control.kidshield.dashboard.ui.controller.*

@Serializable
sealed interface Screen {
    @Serializable data object Splash : Screen
    @Serializable data object Login : Screen
    @Serializable data object Pairing : Screen
    @Serializable data object Settings : Screen

    @Serializable data object HomeHub : Screen
    @Serializable data class DailyDashboard(val initialEpochMillis: Long = System.currentTimeMillis()) : Screen
    @Serializable data class AppDetail(val packageName: String, val dateEpochMillis: Long) : Screen
    @Serializable data object AppInventory : Screen
    @Serializable data object LocationDetails : Screen
    @Serializable data object MotionActivity : Screen
}

@Composable
fun KidShieldNavigation(
    authManager: AuthManager
) {
    val navController = rememberNavController()
    val authState by authManager.state.collectAsState()
    val navBackStackEntry by navController.currentBackStackEntryAsState()

    authManager.pair()

    LaunchedEffect(authState) {
        val destination = navBackStackEntry?.destination
        val isLoginOrSplash = destination?.hasRoute<Screen.Login>() == true ||
                destination?.hasRoute<Screen.Splash>() == true

        if (authState is AuthState.Unauthenticated &&
            destination != null &&
            !isLoginOrSplash
        ) {
            navController.navigate(Screen.Login) {
                popUpTo(navController.graph.id) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    LaunchedEffect(Unit) {
        authManager.start()
    }

    NavHost(
        navController = navController,
        startDestination = Screen.Splash
    ) {
        composable<Screen.Splash> {
            LaunchedEffect(authState) {
                when (authState) {
                    is AuthState.Loading -> {
                        // stay
                    }
                    is AuthState.Authenticated -> {
                        if(authManager.isPaired()){
                            navController.navigate(Screen.HomeHub) {
                                popUpTo<Screen.Splash> { inclusive = true }
                            }
                        }
                        else{
                            navController.navigate(Screen.Pairing) {
                                popUpTo<Screen.Splash> { inclusive = true }
                            }
                        }
                    }
                    is AuthState.Unauthenticated -> {
                        navController.navigate(Screen.Login) {
                            popUpTo<Screen.Splash> { inclusive = true }
                        }
                    }
                }
            }
            SplashScreen()
        }

        composable<Screen.Login> { backStackEntry ->
            val viewModel: LoginViewModel = hiltViewModel(backStackEntry)

            LoginScreen(
                viewModel = viewModel,
                onNavigateToHome = {
                    if(authManager.isPaired()){
                        navController.navigate(Screen.HomeHub) {
                            popUpTo<Screen.Login> { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                    else{
                        navController.navigate(Screen.Pairing) {
                            popUpTo<Screen.Login> { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                }
            )
        }

        composable<Screen.Pairing> { backStackEntry ->
            val viewModel: PairingViewModel = hiltViewModel(backStackEntry)

            PairingScreen(
                viewModel = viewModel,
                onNavigateToHome = {
                    navController.navigate(Screen.HomeHub) {
                        popUpTo<Screen.HomeHub> { inclusive = true }
                    }
                },
                onSettingsClick = {
                    navController.navigate(Screen.Settings) {
                        launchSingleTop = true
                    }
                }
            )
        }

        composable<Screen.Settings> { backStackEntry ->
            val viewModel: SettingsViewModel = hiltViewModel(backStackEntry)

            SettingsScreen(
                viewModel = viewModel,
                onNavigateToPairing = {
                    navController.navigate(Screen.Pairing) {
                        popUpTo<Screen.Settings> { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onNavigateToLogin = {
                    navController.navigate(Screen.Login) {
                        popUpTo<Screen.Settings> { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable<Screen.HomeHub> { backStackEntry ->
            val homeHubViewModel: HomeHubViewModel = hiltViewModel(backStackEntry)

            HomeHubScreen(
                viewModel = homeHubViewModel,
                onNavigateToUsage = { navController.navigate(Screen.DailyDashboard()) },
                onNavigateToLocation = { navController.navigate(Screen.LocationDetails) },
                onNavigateToMotion = { navController.navigate(Screen.MotionActivity) },
                onNavigateToInventory = { navController.navigate(Screen.AppInventory) },
                onNavigateToSettings = { navController.navigate(Screen.Settings) }
            )
        }

        composable<Screen.DailyDashboard> {backStackEntry ->
            val dailyDashboardViewModel: DailyDashboardViewModel = hiltViewModel(backStackEntry)

            DailyDashboardScreen(
                viewModel = dailyDashboardViewModel,
                onAppClick = { pkg, date ->
                    navController.navigate(
                        Screen.AppDetail(
                            packageName = pkg,
                            dateEpochMillis = date.time,
                        )
                    )
                },
                onNavigateToInventory = {
                    navController.navigate(Screen.AppInventory)
                },
                onNavigateToSettings = { navController.navigate(Screen.Settings) },
                onBackClick = { navController.popBackStack() }
            )
        }

        composable<Screen.AppDetail> { backStackEntry ->
            val route: Screen.AppDetail = backStackEntry.toRoute()
            val appDetailViewModel: AppDetailViewModel = hiltViewModel(backStackEntry)

            AppDetailScreen(
                viewModel = appDetailViewModel,
                packageName = route.packageName,
                timestamp = route.dateEpochMillis,
                onNavigateToSettings = { navController.navigate(Screen.Settings) },
                onBackClick = { navController.popBackStack() }
            )
        }


        composable<Screen.AppInventory> { backStackEntry ->
            val inventoryViewModel: InventoryViewModel = hiltViewModel(backStackEntry)

            AppInventoryScreen(
                viewModel = inventoryViewModel,
                onBackClick = { navController.popBackStack() },
                onNavigateToSettings = { navController.navigate(Screen.Settings) }
            )
        }

        composable<Screen.LocationDetails> { backStackEntry ->
            val locationMapViewModel: LocationMapViewModel = hiltViewModel(backStackEntry)

            LocationMapScreen(
                locationMapViewModel,
                onBackClick = { navController.popBackStack() },
                onNavigateToSettings = { navController.navigate(Screen.Settings) }
            )
        }

        composable<Screen.MotionActivity> { backStackEntry ->
            val motionActivityViewModel: MotionActivityViewModel = hiltViewModel(backStackEntry)

            MotionActivityScreen(
                viewModel = motionActivityViewModel,
                onNavigateToSettings = { navController.navigate(Screen.Settings) },
                onBackClick = { navController.popBackStack() }
            )
        }
    }
}

@Composable
fun SplashScreen() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}
