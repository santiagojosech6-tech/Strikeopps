package com.example.ui.screens

import android.opengl.GLSurfaceView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.multiplayer.ActiveMultiplayerSession
import com.example.data.multiplayer.LocalLanMultiplayerManager
import com.example.data.multiplayer.NetworkTransport
import com.example.data.multiplayer.OnlineMultiplayerRepository
import com.example.game.audio.SoundEngine
import com.example.game.engine.FpsGlRenderer
import com.example.game.engine.GameWorld
import com.example.game.model.AnimePower
import com.example.game.model.CharacterSpec
import com.example.game.model.GraphicsQuality
import com.example.game.model.PlayerSettings
import com.example.ui.components.BuyMenuModal
import com.example.ui.components.FpsHudOverlay
import com.example.ui.components.MatchSummaryModal
import com.example.ui.components.PauseModal
import com.example.ui.components.ScoreboardModal
import com.google.firebase.FirebaseApp
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch

@Composable
fun GameArenaScreen(
    settings: PlayerSettings,
    activeSession: ActiveMultiplayerSession? = null,
    lanManager: LocalLanMultiplayerManager? = null,
    onPowerCast: (CharacterSpec, AnimePower) -> Unit = { _, _ -> },
    onMatchFinished: (kills: Int, headshots: Int, deaths: Int, won: Boolean) -> Unit,
    onExitToLobby: () -> Unit
) {
    var matchSessionKey by remember { mutableIntStateOf(0) }

    key(matchSessionKey) {
        val context = LocalContext.current
        val lifecycleOwner = LocalLifecycleOwner.current

        val soundEngine = remember {
            SoundEngine(context).apply { volume = settings.soundVolume }
        }
        val gameWorld = remember {
            GameWorld(
                mapId = activeSession?.mapId ?: settings.selectedMap,
                mode = activeSession?.mode ?: settings.selectedMode,
                difficulty = settings.difficulty,
                initialSettings = settings,
                soundEngine = soundEngine
            ).apply {
                this.multiplayerSession = activeSession
                this.onPowerCast = onPowerCast
            }
        }
        val hudFlow = remember { MutableStateFlow(gameWorld.buildHudSnapshot()) }
        val hudState by hudFlow.collectAsStateWithLifecycle()
        val renderer = remember {
            FpsGlRenderer(gameWorld) { snapshot ->
                hudFlow.value = snapshot
            }
        }

        var showPause by remember { mutableStateOf(false) }
        var showScoreboard by remember { mutableStateOf(false) }
        var showBuyMenu by remember { mutableStateOf(false) }
        var recordedStats by remember { mutableStateOf(false) }

        LaunchedEffect(
            settings.soundVolume,
            settings.lookSensitivity,
            settings.fov,
            settings.autoFire,
            settings.graphicsQuality,
            settings.selectedWeaponSkin
        ) {
            soundEngine.volume = settings.soundVolume
            gameWorld.lookSensitivity = settings.lookSensitivity
            gameWorld.baseFov = settings.fov
            gameWorld.autoFireEnabled = settings.autoFire
            gameWorld.graphicsQuality = settings.graphicsQuality
            gameWorld.weaponSkin = settings.selectedWeaponSkin
        }

        LaunchedEffect(onPowerCast, activeSession) {
            gameWorld.onPowerCast = onPowerCast
            gameWorld.multiplayerSession = activeSession
        }

        // Real-time Local Wi-Fi LAN synchronization
        if (activeSession?.transport == NetworkTransport.LOCAL_WIFI_LAN && lanManager != null) {
            val lanPeers by lanManager.connectedPeers.collectAsStateWithLifecycle()
            LaunchedEffect(lanPeers) {
                gameWorld.syncRemotePlayers(lanPeers)
            }
            LaunchedEffect(activeSession.roomId, hudState.matchEnded) {
                while (!hudState.matchEnded) {
                    val snap = gameWorld.buildLocalCombatantSnapshot(
                        playerId = activeSession.localPlayerId,
                        displayName = settings.selectedCharacter.name,
                        teamSide = activeSession.localTeamSide
                    )
                    lanManager.sendLocalSnapshot(snap)
                    delay(65L)
                }
            }
        }

        // Real-time Firestore Online synchronization
        if (activeSession?.transport == NetworkTransport.ONLINE_FIRESTORE) {
            val onlineRepo = remember(context) {
                if (runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)) {
                    runCatching { OnlineMultiplayerRepository(context) }.getOrNull()
                } else {
                    null
                }
            }
            if (onlineRepo != null) {
                LaunchedEffect(activeSession.roomId) {
                    onlineRepo.observeRoomPlayers(activeSession.roomId)
                        .catch { }
                        .collect { players ->
                            gameWorld.syncRemotePlayers(players.map { it.toRemoteSnapshot() })
                        }
                }
                LaunchedEffect(activeSession.roomId, hudState.matchEnded) {
                    while (!hudState.matchEnded) {
                        val snap = gameWorld.buildLocalCombatantSnapshot(
                            playerId = activeSession.localPlayerId,
                            displayName = settings.selectedCharacter.name,
                            teamSide = activeSession.localTeamSide
                        )
                        onlineRepo.syncCombatantState(activeSession.roomId, snap)
                        delay(350L)
                    }
                }
            }
        }

        LaunchedEffect(showPause, showBuyMenu, hudState.matchEnded) {
            renderer.isPaused = showPause || hudState.matchEnded
        }

        LaunchedEffect(hudState.matchEnded) {
            if (hudState.matchEnded && !recordedStats) {
                recordedStats = true
                onMatchFinished(
                    hudState.playerKills,
                    hudState.playerHeadshots,
                    hudState.playerDeaths,
                    hudState.matchVictory
                )
            }
        }

        var glViewRef by remember { mutableStateOf<GLSurfaceView?>(null) }

        DisposableEffect(lifecycleOwner) {
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> glViewRef?.onResume()
                    Lifecycle.Event.ON_PAUSE -> {
                        glViewRef?.onPause()
                        showPause = true
                    }
                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                soundEngine.release()
            }
        }

        BackHandler {
            when {
                showBuyMenu -> showBuyMenu = false
                showScoreboard -> showScoreboard = false
                hudState.matchEnded -> onExitToLobby()
                else -> showPause = !showPause
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    GLSurfaceView(ctx).apply {
                        setEGLContextClientVersion(2)
                        setEGLConfigChooser(8, 8, 8, 8, 16, 0)
                        preserveEGLContextOnPause = true
                        setRenderer(renderer)
                        renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                        glViewRef = this
                        onResume()
                    }
                },
                update = { view ->
                    val quality = settings.graphicsQuality
                    val w = view.width
                    val h = view.height
                    if (w > 0 && h > 0) {
                        val (targetW, targetH) = computeTargetGlResolution(w, h, quality)
                        val useNative = targetW == w && targetH == h
                        val key = if (useNative) "native" else "${targetW}x${targetH}"
                        if (view.tag != key) {
                            view.tag = key
                            if (useNative) {
                                view.holder.setSizeFromLayout()
                            } else {
                                view.holder.setFixedSize(targetW, targetH)
                            }
                        }
                    }
                }
            )

            FpsHudOverlay(
                hud = hudState,
                crosshairColorIndex = settings.crosshairColorIndex,
                showFps = settings.showFps,
                onMoveJoystick = { mx, my ->
                    gameWorld.inputMoveX = mx
                    gameWorld.inputMoveY = my
                },
                onLookDelta = { dx, dy ->
                    gameWorld.applyLookDelta(dx, dy)
                },
                onFireChanged = { held ->
                    gameWorld.inputFireHeld = held
                },
                onAdsChanged = { ads ->
                    gameWorld.inputAdsHeld = ads
                },
                onReload = { gameWorld.triggerReload() },
                onInspect = { gameWorld.triggerInspect() },
                onJump = { gameWorld.triggerJump() },
                onToggleCrouch = { gameWorld.toggleCrouch() },
                onSlide = { gameWorld.triggerSlide() },
                onUseArmorPlate = { gameWorld.triggerArmorPlate() },
                onThrowGrenade = { gameWorld.throwGrenade() },
                onActivateUav = { gameWorld.activateUav() },
                onActivatePower = { gameWorld.activateAnimePower() },
                onSwitchSlot = { slot -> gameWorld.switchSlot(slot) },
                onOpenBuyMenu = { showBuyMenu = true },
                onOpenScoreboard = { showScoreboard = true },
                onPause = { showPause = true }
            )

            if (showBuyMenu) {
                BuyMenuModal(
                    hud = hudState,
                    onBuyWeapon = { id -> gameWorld.buyWeapon(id) },
                    onBuyArmor = { gameWorld.buyArmor() },
                    onBuyGrenade = { gameWorld.buyGrenade() },
                    onDismiss = { showBuyMenu = false }
                )
            }

            if (showScoreboard) {
                ScoreboardModal(
                    hud = hudState,
                    onDismiss = { showScoreboard = false }
                )
            }

            if (showPause && !hudState.matchEnded) {
                PauseModal(
                    onResume = { showPause = false },
                    onQuit = onExitToLobby
                )
            }

            if (hudState.matchEnded) {
                MatchSummaryModal(
                    hud = hudState,
                    onRematch = { matchSessionKey++ },
                    onExitToLobby = onExitToLobby
                )
            }
        }
    }
}

internal fun computeTargetGlResolution(
    viewWidth: Int,
    viewHeight: Int,
    quality: GraphicsQuality
): Pair<Int, Int> {
    if (viewWidth <= 0 || viewHeight <= 0) return 640 to 360
    val scale = quality.resolutionScale
    if (scale in 0.99f..1.01f && kotlin.math.max(viewWidth, viewHeight) <= quality.maxLongSidePx) {
        return viewWidth to viewHeight
    }
    var targetW = (viewWidth * scale).toInt()
    var targetH = (viewHeight * scale).toInt()
    val longSide = kotlin.math.max(targetW, targetH)
    val shortSide = kotlin.math.min(targetW, targetH)
    val maxLong = quality.maxLongSidePx
    val maxShort = 2160
    var downScale = 1f
    if (longSide > maxLong) {
        downScale = minOf(downScale, maxLong.toFloat() / longSide.toFloat())
    }
    if (shortSide > maxShort) {
        downScale = minOf(downScale, maxShort.toFloat() / shortSide.toFloat())
    }
    if (downScale < 1f) {
        targetW = (targetW * downScale).toInt()
        targetH = (targetH * downScale).toInt()
    }
    return targetW.coerceAtLeast(480) to targetH.coerceAtLeast(320)
}
