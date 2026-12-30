package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.MainViewModel
import com.example.ui.screens.GarageScreen
import com.example.ui.screens.GameplayScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.MissionSelectScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.StoreScreen
import com.example.ui.screens.UpgradesScreen
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MidnightAsphalt
import com.example.ui.theme.TaaghibDaghTheme

private object Routes {
    const val SPLASH = "splash"
    const val MENU = "menu"
    const val MISSIONS = "missions"
    const val GARAGE = "garage"
    const val UPGRADES = "upgrades"
    const val SETTINGS = "settings"
    const val STORE = "store"
    const val GAMEPLAY = "gameplay/{missionNumber}"

    fun gameplay(missionNumber: Int) = "gameplay/$missionNumber"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TaaghibDaghTheme {
                TaaghibDaghApp(onExitApp = { finish() })
            }
        }
    }
}

@Composable
fun TaaghibDaghApp(
    onExitApp: () -> Unit,
    viewModel: MainViewModel = viewModel(),
) {
    val navController = rememberNavController()
    val snapshot by viewModel.gameState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> viewModel.soundEngine.onAppPause()
                Lifecycle.Event.ON_RESUME -> viewModel.soundEngine.onAppResume()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MidnightAsphalt,
    ) { innerPadding ->
        val currentSnapshot = snapshot
        if (currentSnapshot == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MidnightAsphalt)
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = ElectricCyan)
            }
        } else {
            NavHost(
                navController = navController,
                startDestination = Routes.SPLASH,
                modifier = Modifier.fillMaxSize(),
            ) {
                composable(Routes.SPLASH) {
                    SplashScreen(
                        onFinished = {
                            navController.navigate(Routes.MENU) {
                                popUpTo(Routes.SPLASH) { inclusive = true }
                            }
                        },
                    )
                }

                composable(Routes.MENU) {
                    MainMenuScreen(
                        snapshot = currentSnapshot,
                        onStartQuickMission = { num -> navController.navigate(Routes.gameplay(num)) },
                        onOpenMissions = { navController.navigate(Routes.MISSIONS) },
                        onOpenGarage = { navController.navigate(Routes.GARAGE) },
                        onOpenUpgrades = { navController.navigate(Routes.UPGRADES) },
                        onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                        onOpenStore = { navController.navigate(Routes.STORE) },
                        onExitApp = onExitApp,
                    )
                }

                composable(Routes.MISSIONS) {
                    MissionSelectScreen(
                        snapshot = currentSnapshot,
                        onStartMission = { num -> navController.navigate(Routes.gameplay(num)) },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(Routes.GARAGE) {
                    GarageScreen(
                        snapshot = currentSnapshot,
                        onSelectOrBuyVehicle = viewModel::selectOrBuyVehicle,
                        onSelectOrBuyLivery = viewModel::selectOrBuyLivery,
                        onOpenUpgrades = { navController.navigate(Routes.UPGRADES) },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(Routes.UPGRADES) {
                    UpgradesScreen(
                        snapshot = currentSnapshot,
                        onUpgrade = viewModel::upgradeSelectedVehicle,
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(Routes.SETTINGS) {
                    SettingsScreen(
                        snapshot = currentSnapshot,
                        onUpdateSettings = viewModel::updateSettings,
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(Routes.STORE) {
                    StoreScreen(
                        snapshot = currentSnapshot,
                        onClaimBundle = viewModel::claimStoreBundle,
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(
                    route = Routes.GAMEPLAY,
                    arguments = listOf(navArgument("missionNumber") { type = NavType.IntType }),
                ) { backStackEntry ->
                    val missionNumber = backStackEntry.arguments?.getInt("missionNumber") ?: 1
                    GameplayScreen(
                        missionNumber = missionNumber,
                        snapshot = currentSnapshot,
                        soundEngine = viewModel.soundEngine,
                        onRecordOutcome = viewModel::recordMissionOutcome,
                        onNextMission = { nextNum ->
                            navController.navigate(Routes.gameplay(nextNum)) {
                                popUpTo(Routes.GAMEPLAY) { inclusive = true }
                            }
                        },
                        onExitToMenu = {
                            navController.popBackStack(Routes.MENU, inclusive = false)
                        },
                    )
                }
            }
        }
    }
}
