package com.example

import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.game.model.OrientationMode
import com.example.ui.MainViewModel
import com.example.ui.screens.ArmoryScreen
import com.example.ui.screens.GameArenaScreen
import com.example.ui.screens.IntroSplashScreen
import com.example.ui.screens.LobbyScreen
import com.example.ui.screens.OperatorsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.StrikeOpsTheme

const val ROUTE_INTRO = "intro"
const val ROUTE_LOBBY = "lobby"
const val ROUTE_OPERATORS = "operators"
const val ROUTE_ARMORY = "armory"
const val ROUTE_SETTINGS = "settings"
const val ROUTE_ARENA = "arena"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        runCatching {
            window.attributes = window.attributes.apply {
                preferredRefreshRate = 120f
            }
        }
        setContent {
            StrikeOpsTheme {
                val navController = rememberNavController()
                val vm: MainViewModel = viewModel()
                val settings by vm.settings.collectAsStateWithLifecycle()
                val stats by vm.careerStats.collectAsStateWithLifecycle()
                val spokenPhrase by vm.spokenPhrase.collectAsStateWithLifecycle()
                val activeSession by vm.activeMultiplayerSession.collectAsStateWithLifecycle()

                LaunchedEffect(settings.orientationMode) {
                    val targetOrientation = when (settings.orientationMode) {
                        OrientationMode.HORIZONTAL -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                        OrientationMode.AUTO -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                    }
                    if (requestedOrientation != targetOrientation) {
                        requestedOrientation = targetOrientation
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_INTRO
                ) {
                    composable(ROUTE_INTRO) {
                        IntroSplashScreen(
                            soundVolume = settings.soundVolume,
                            onFinished = {
                                navController.navigate(ROUTE_LOBBY) {
                                    popUpTo(ROUTE_INTRO) { inclusive = true }
                                    launchSingleTop = true
                                }
                            }
                        )
                    }
                    composable(ROUTE_LOBBY) {
                        LobbyScreen(
                            settings = settings,
                            stats = stats,
                            spokenPhrase = spokenPhrase,
                            lanManager = vm.lanManager,
                            onSelectMode = vm::selectMode,
                            onSelectMap = vm::selectMap,
                            onSelectDifficulty = vm::selectDifficulty,
                            onSelectCharacter = vm::selectCharacter,
                            onSelectEmote = vm::selectEmote,
                            onToggleOrientation = {
                                val next = if (settings.orientationMode == OrientationMode.HORIZONTAL) {
                                    OrientationMode.AUTO
                                } else {
                                    OrientationMode.HORIZONTAL
                                }
                                vm.updateOrientationMode(next)
                            },
                            onDeploy = {
                                vm.clearMultiplayerSession()
                                navController.navigate(ROUTE_ARENA)
                            },
                            onStartMultiplayerSession = { session ->
                                vm.startMultiplayerSession(session)
                                navController.navigate(ROUTE_ARENA)
                            },
                            onOpenOperators = { navController.navigate(ROUTE_OPERATORS) },
                            onOpenArmory = { navController.navigate(ROUTE_ARMORY) },
                            onOpenSettings = { navController.navigate(ROUTE_SETTINGS) },
                            onCycleGraphicsQuality = {
                                val tiers = com.example.game.model.GraphicsQuality.entries
                                val next = tiers[(settings.graphicsQuality.ordinal + 1) % tiers.size]
                                vm.updateGraphicsQuality(next)
                            }
                        )
                    }
                    composable(ROUTE_OPERATORS) {
                        OperatorsScreen(
                            settings = settings,
                            onSelectCharacter = vm::selectCharacter,
                            onPreviewVoice = vm::previewCharacterVoice,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable(ROUTE_ARMORY) {
                        ArmoryScreen(
                            settings = settings,
                            onEquipWeapon = vm::equipWeapon,
                            onSelectWeaponSkin = vm::selectWeaponSkin,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable(ROUTE_SETTINGS) {
                        SettingsScreen(
                            settings = settings,
                            onSensitivityChange = vm::updateSensitivity,
                            onAutoFireChange = vm::updateAutoFire,
                            onVolumeChange = vm::updateVolume,
                            onFovChange = vm::updateFov,
                            onCrosshairColorChange = vm::updateCrosshairColor,
                            onShowFpsChange = vm::updateShowFps,
                            onGraphicsQualityChange = vm::updateGraphicsQuality,
                            onOrientationModeChange = vm::updateOrientationMode,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable(ROUTE_ARENA) {
                        GameArenaScreen(
                            settings = settings,
                            activeSession = activeSession,
                            lanManager = vm.lanManager,
                            onPowerCast = vm::announcePowerCast,
                            onMatchFinished = vm::recordMatchResult,
                            onExitToLobby = {
                                vm.clearMultiplayerSession()
                                navController.popBackStack()
                            }
                        )
                    }
                }
            }
        }
    }
}
