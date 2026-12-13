package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.multiplayer.ActiveMultiplayerSession
import com.example.data.multiplayer.GoogleSignInButton
import com.example.data.multiplayer.LocalLanMultiplayerManager
import com.example.data.multiplayer.MatchRoom
import com.example.data.multiplayer.attemptAutoSignIn
import com.example.data.multiplayer.authStateFlow
import com.example.data.multiplayer.signOutGoogle
import com.example.game.model.CareerStats
import com.example.game.model.CharacterRoster
import com.example.game.model.GameMode
import com.example.game.model.MapId
import com.example.game.model.PlayerSettings
import com.example.ui.OnlineViewModel
import com.example.ui.UiState
import com.example.ui.components.coverVisual
import com.example.ui.theme.CashGold
import com.example.ui.theme.EnemyCrimson
import com.example.ui.theme.GunmetalBorder
import com.example.ui.theme.GunmetalElevated
import com.example.ui.theme.GunmetalSurface
import com.example.ui.theme.HealthEmerald
import com.example.ui.theme.LobbyCreamPill
import com.example.ui.theme.LobbyCreamText
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.SpecOpsCyan
import com.example.ui.theme.StrikeOrange
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TextSecondary
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth

@Composable
fun MultiplayerHubDialog(
    initialTab: Int = 0,
    settings: PlayerSettings,
    stats: CareerStats,
    lanManager: LocalLanMultiplayerManager,
    onStartSession: (ActiveMultiplayerSession) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(initialTab) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = GunmetalSurface,
            border = BorderStroke(1.2.dp, GunmetalBorder),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 660.dp)
                .heightIn(min = 240.dp, max = 380.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Public, contentDescription = null, tint = SpecOpsCyan)
                        Text(
                            text = "MULTIJUGADOR • EN LÍNEA & LOCAL WI-FI",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("multiplayer_close_button")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = Color.White)
                    }
                }

                // Sub-tabs: 0 = Online Firestore, 1 = Local Wi-Fi LAN
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        Triple(0, "EN LÍNEA (BR / 5v5)", Icons.Default.Cloud),
                        Triple(1, "LOCAL WI-FI (LAN)", Icons.Default.Wifi)
                    ).forEach { (tabIdx, title, icon) ->
                        val active = selectedTab == tabIdx
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedTab = tabIdx }
                                .testTag(if (tabIdx == 0) "mp_tab_online" else "mp_tab_lan"),
                            color = if (active) SpecOpsCyan.copy(alpha = 0.24f) else ObsidianNight,
                            border = BorderStroke(1.dp, if (active) SpecOpsCyan else GunmetalBorder),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(icon, contentDescription = null, tint = if (active) SpecOpsCyan else TextSecondary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) Color.White else TextSecondary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    if (selectedTab == 0) {
                        OnlineMultiplayerTab(
                            settings = settings,
                            stats = stats,
                            onStartSession = onStartSession
                        )
                    } else {
                        LocalWifiLanTab(
                            settings = settings,
                            lanManager = lanManager,
                            onStartSession = onStartSession
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OnlineMultiplayerTab(
    settings: PlayerSettings,
    stats: CareerStats,
    onStartSession: (ActiveMultiplayerSession) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val firebaseAvailable = remember(context) {
        runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)
    }
    if (!firebaseAvailable) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Servicios en línea inicializándose en este dispositivo. Usa Local Wi-Fi o modos Offline.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }
        return
    }

    val currentUser: FirebaseUser? by remember {
        Firebase.auth.authStateFlow()
    }.collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    val credentialManager = remember(context) { CredentialManager.create(context) }
    var authError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = { authError = null },
            onUnauthenticated = {},
            scope = scope
        )
    }

    if (currentUser == null) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                color = ObsidianNight,
                border = BorderStroke(1.dp, SpecOpsCyan.copy(alpha = 0.55f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "CONÉCTATE PARA SALAS EN VIVO",
                        style = MaterialTheme.typography.titleMedium,
                        color = SpecOpsCyan,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Inicia sesión con tu cuenta de Google para crear o unirte a salas Battle Royale Online, Solo, En Equipo y 5v5 en tiempo real.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    GoogleSignInButton(
                        onAuthSuccess = { authError = null },
                        onAuthError = { authError = it },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (authError != null) {
                        Text(
                            text = authError!!,
                            style = MaterialTheme.typography.labelSmall,
                            color = EnemyCrimson
                        )
                    }
                }
            }
        }
    } else {
        val user = currentUser!!
        key(user.uid) {
            val onlineVm: OnlineViewModel = viewModel(
                key = user.uid,
                factory = OnlineViewModel.factoryForUser(user.uid)
            )
            OnlineLobbyAuthenticatedContent(
                user = user,
                onlineVm = onlineVm,
                settings = settings,
                stats = stats,
                onSignOut = {
                    signOutGoogle(credentialManager, scope)
                },
                onStartSession = onStartSession
            )
        }
    }
}

@Composable
private fun OnlineLobbyAuthenticatedContent(
    user: FirebaseUser,
    onlineVm: OnlineViewModel,
    settings: PlayerSettings,
    stats: CareerStats,
    onSignOut: () -> Unit,
    onStartSession: (ActiveMultiplayerSession) -> Unit
) {
    val waitingRoomsState by onlineVm.waitingRooms.collectAsStateWithLifecycle()
    val currentRoomState by onlineVm.currentRoom.collectAsStateWithLifecycle()
    val roomPlayers by onlineVm.currentRoomPlayers.collectAsStateWithLifecycle()
    val isBusy by onlineVm.isBusy.collectAsStateWithLifecycle()
    val actionError by onlineVm.actionError.collectAsStateWithLifecycle()

    val heroName = remember(settings.selectedCharacter) { CharacterRoster.byId(settings.selectedCharacter).name }
    val displayName = user.displayName?.takeIf { it.isNotBlank() } ?: heroName

    LaunchedEffect(user.uid, settings.selectedCharacter, settings.selectedWeaponSkin, stats.totalKills) {
        onlineVm.syncProfile(
            displayName = displayName,
            characterId = settings.selectedCharacter,
            weaponSkin = settings.selectedWeaponSkin.name,
            totalKills = stats.totalKills,
            matchesWon = stats.matchesWon
        )
    }

    var roomTitle by remember { mutableStateOf("Sala $displayName") }
    var chosenMode by remember {
        mutableStateOf(if (settings.selectedMode.isOnlineMode || settings.selectedMode.isBattleRoyale) settings.selectedMode else GameMode.BATTLE_ROYALE_ONLINE)
    }
    var chosenMap by remember { mutableStateOf(settings.selectedMap) }

    val activeRoom = (currentRoomState as? UiState.Success)?.data
    LaunchedEffect(activeRoom?.status) {
        if (activeRoom != null && activeRoom.status == "ACTIVE") {
            onStartSession(onlineVm.buildSessionForJoinedRoom(activeRoom))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Signed-in Header
        Surface(
            color = ObsidianNight,
            border = BorderStroke(1.dp, GunmetalBorder),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "OPERADOR: $displayName",
                        style = MaterialTheme.typography.labelLarge,
                        color = HealthEmerald,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = user.email ?: "Cuenta conectada a Firestore",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onSignOut) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Cerrar sesión", tint = TextSecondary)
                }
            }
        }

        if (actionError != null) {
            Text(text = actionError!!, style = MaterialTheme.typography.labelSmall, color = EnemyCrimson)
        }

        if (activeRoom != null) {
            // Inside Room Waiting Staging
            Surface(
                color = GunmetalElevated,
                border = BorderStroke(1.5.dp, StrikeOrange),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val cover = activeRoom.resolvedMode().coverVisual()
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(74.dp)
                            .clip(RoundedCornerShape(10.dp))
                    ) {
                        Image(
                            painter = painterResource(id = cover.coverResId),
                            contentDescription = activeRoom.resolvedMode().title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(ObsidianNight.copy(alpha = 0.88f), Color.Transparent)
                                    )
                                )
                                .padding(10.dp)
                        ) {
                            Column(modifier = Modifier.align(Alignment.CenterStart)) {
                                Text(
                                    text = activeRoom.title.uppercase(),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "${activeRoom.resolvedMode().title} • ${activeRoom.resolvedMap().title} (${activeRoom.teamMode})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CashGold
                                )
                            }
                        }
                    }

                    Text(
                        text = "JUGADORES EN SALA (${roomPlayers.size}/${activeRoom.maxPlayers}):",
                        style = MaterialTheme.typography.labelSmall,
                        color = SpecOpsCyan
                    )
                    roomPlayers.forEach { p ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "• ${p.displayName} (${p.characterId})",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White
                            )
                            Text(
                                text = when (p.teamSide) {
                                    1L -> "EQUIPO A"
                                    -1L -> "EQUIPO B"
                                    else -> "SOLO"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = TacticalAmber
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onlineVm.leaveCurrentRoom(activeRoom) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("SALIR", color = Color.White)
                        }
                        if (activeRoom.hostId == user.uid) {
                            Button(
                                onClick = { onlineVm.startHostMatch(activeRoom, onStartSession) },
                                enabled = !isBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = LobbyCreamPill, contentColor = LobbyCreamText),
                                modifier = Modifier.weight(1.4f)
                            ) {
                                Text("INICIAR PARTIDA", fontWeight = FontWeight.ExtraBold)
                            }
                        } else {
                            Button(
                                onClick = { onStartSession(onlineVm.buildSessionForJoinedRoom(activeRoom)) },
                                colors = ButtonDefaults.buttonColors(containerColor = SpecOpsCyan, contentColor = ObsidianNight),
                                modifier = Modifier.weight(1.4f)
                            ) {
                                Text("ENTRAR YA", fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            }
        } else {
            // Create Room Form + Live Room Browser
            val onlineModes = listOf(
                GameMode.BATTLE_ROYALE_ONLINE,
                GameMode.BATTLE_ROYALE_SQUADS,
                GameMode.ONLINE_MULTIPLAYER,
                GameMode.BATTLE_ROYALE_SOLO
            )
            Text(
                text = "CREAR SALA EN LÍNEA",
                style = MaterialTheme.typography.labelMedium,
                color = TacticalAmber,
                fontWeight = FontWeight.Bold
            )
            OutlinedTextField(
                value = roomTitle,
                onValueChange = { roomTitle = it.take(28) },
                label = { Text("Nombre de la sala") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                onlineModes.forEach { m ->
                    val selected = chosenMode == m
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { chosenMode = m },
                        color = if (selected) StrikeOrange.copy(alpha = 0.25f) else ObsidianNight,
                        border = BorderStroke(1.dp, if (selected) StrikeOrange else GunmetalBorder),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = m.title,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) Color.White else TextSecondary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MapId.entries.forEach { mp ->
                    val selected = chosenMap == mp
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { chosenMap = mp },
                        color = if (selected) SpecOpsCyan.copy(alpha = 0.22f) else ObsidianNight,
                        border = BorderStroke(1.dp, if (selected) SpecOpsCyan else GunmetalBorder),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = mp.title,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) Color.White else TextSecondary,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                        )
                    }
                }
            }
            Button(
                onClick = {
                    val teamMode = if (chosenMode.isTeamBased) "EQUIPO" else "SOLO"
                    onlineVm.createRoom(
                        title = roomTitle.ifBlank { "Sala Táctica" },
                        mode = chosenMode,
                        mapId = chosenMap,
                        teamMode = teamMode,
                        maxPlayers = if (chosenMode.isBattleRoyale) 16 else 10,
                        characterId = settings.selectedCharacter,
                        weaponId = settings.preferredPrimary
                    )
                },
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = LobbyCreamPill, contentColor = LobbyCreamText),
                modifier = Modifier.fillMaxWidth().height(44.dp)
            ) {
                Text(
                    text = if (isBusy) "CREANDO SALA…" else "CREAR SALA (${chosenMode.tag})",
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Text(
                text = "SALAS PÚBLICAS DISPONIBLES",
                style = MaterialTheme.typography.labelMedium,
                color = SpecOpsCyan,
                fontWeight = FontWeight.Bold
            )

            when (val state = waitingRoomsState) {
                is UiState.Loading -> {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), color = SpecOpsCyan)
                    }
                }
                is UiState.Error -> {
                    Text(text = state.message, style = MaterialTheme.typography.bodySmall, color = EnemyCrimson)
                }
                is UiState.Success -> {
                    if (state.data.isEmpty()) {
                        Text(
                            text = "No hay salas abiertas ahora. Crea la primera arriba.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    } else {
                        state.data.forEach { room ->
                            OnlineRoomCard(
                                room = room,
                                onJoin = {
                                    onlineVm.joinRoom(room, settings.selectedCharacter, settings.preferredPrimary)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnlineRoomCard(room: MatchRoom, onJoin: () -> Unit) {
    val mode = room.resolvedMode()
    val cover = mode.coverVisual()
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { onJoin() },
        color = ObsidianNight,
        border = BorderStroke(1.dp, GunmetalBorder),
        shape = RoundedCornerShape(10.dp)
    ) {
        Row(
            modifier = Modifier.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Image(
                painter = painterResource(id = cover.coverResId),
                contentDescription = mode.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(72.dp, 46.dp)
                    .clip(RoundedCornerShape(6.dp))
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = room.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text(
                    text = "${mode.title} • ${room.resolvedMap().title}",
                    style = MaterialTheme.typography.labelSmall,
                    color = CashGold,
                    maxLines = 1
                )
                Text(
                    text = "Host: ${room.hostName} • ${room.playerCount}/${room.maxPlayers} (${room.teamMode})",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1
                )
            }
            Surface(
                color = SpecOpsCyan.copy(alpha = 0.22f),
                border = BorderStroke(1.dp, SpecOpsCyan),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = "UNIRSE",
                    style = MaterialTheme.typography.labelSmall,
                    color = SpecOpsCyan,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun LocalWifiLanTab(
    settings: PlayerSettings,
    lanManager: LocalLanMultiplayerManager,
    onStartSession: (ActiveMultiplayerSession) -> Unit
) {
    val discovered by lanManager.discoveredRooms.collectAsStateWithLifecycle()
    val connectedPeers by lanManager.connectedPeers.collectAsStateWithLifecycle()
    val lanSession by lanManager.session.collectAsStateWithLifecycle()
    val lanStatus by lanManager.statusMessage.collectAsStateWithLifecycle()
    val matchStarted by lanManager.matchStarted.collectAsStateWithLifecycle()

    val heroName = remember(settings.selectedCharacter) { CharacterRoster.byId(settings.selectedCharacter).name }
    var ipInput by remember { mutableStateOf("") }
    var portInput by remember { mutableStateOf("") }

    DisposableEffect(Unit) {
        lanManager.startDiscovery()
        onDispose { }
    }

    LaunchedEffect(matchStarted, lanSession) {
        val sess = lanSession
        if (matchStarted && sess != null) {
            onStartSession(sess)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (lanStatus != null) {
            Surface(
                color = ObsidianNight,
                border = BorderStroke(1.dp, SpecOpsCyan.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = lanStatus!!,
                    style = MaterialTheme.typography.labelSmall,
                    color = SpecOpsCyan,
                    modifier = Modifier.padding(8.dp)
                )
            }
        }

        val currentSess = lanSession
        if (currentSess != null) {
            Surface(
                color = GunmetalElevated,
                border = BorderStroke(1.5.dp, HealthEmerald),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = currentSess.roomTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Modo: ${currentSess.mode.title} • Mapa: ${currentSess.mapId.title}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CashGold
                    )
                    Text(
                        text = "Jugadores conectados por Wi-Fi: ${connectedPeers.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = HealthEmerald
                    )
                    connectedPeers.forEach { peer ->
                        Text(
                            text = "• ${peer.displayName} (${peer.characterId})",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { lanManager.stopAll() },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("CERRAR", color = Color.White)
                        }
                        if (currentSess.isHost) {
                            Button(
                                onClick = { lanManager.launchMatchForAll() },
                                colors = ButtonDefaults.buttonColors(containerColor = LobbyCreamPill, contentColor = LobbyCreamText),
                                modifier = Modifier.weight(1.4f)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text("INICIAR WI-FI", fontWeight = FontWeight.ExtraBold)
                            }
                        } else {
                            Button(
                                onClick = { onStartSession(currentSess) },
                                colors = ButtonDefaults.buttonColors(containerColor = SpecOpsCyan, contentColor = ObsidianNight),
                                modifier = Modifier.weight(1.4f)
                            ) {
                                Text("ENTRAR AL MAPA", fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            }
        } else {
            val cover = GameMode.LOCAL_WIFI_MULTIPLAYER.coverVisual()
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp)
                    .clip(RoundedCornerShape(10.dp))
            ) {
                Image(
                    painter = painterResource(id = cover.coverResId),
                    contentDescription = GameMode.LOCAL_WIFI_MULTIPLAYER.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.horizontalGradient(listOf(ObsidianNight.copy(alpha = 0.85f), Color.Transparent)))
                        .padding(10.dp)
                ) {
                    val localIp = remember(lanManager) { lanManager.localIpAddress() }
                    Column(modifier = Modifier.align(Alignment.CenterStart)) {
                        Text(
                            text = "MULTIJUGADOR EN MISMO WI-FI / HOTSPOT",
                            style = MaterialTheme.typography.labelLarge,
                            color = HealthEmerald,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Tu IP local: $localIp • Sin internet requerido",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        lanManager.startHostRoom(
                            title = "LAN $heroName",
                            mode = if (settings.selectedMode.isBattleRoyale) settings.selectedMode else GameMode.LOCAL_WIFI_MULTIPLAYER,
                            mapId = settings.selectedMap,
                            teamMode = "EQUIPO",
                            playerName = heroName,
                            characterId = settings.selectedCharacter,
                            weaponId = settings.preferredPrimary
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LobbyCreamPill, contentColor = LobbyCreamText),
                    modifier = Modifier.weight(1f).height(44.dp)
                ) {
                    Text("CREAR SALA WI-FI", fontWeight = FontWeight.ExtraBold)
                }
                OutlinedButton(
                    onClick = { lanManager.startDiscovery() },
                    modifier = Modifier.height(44.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Buscar", tint = SpecOpsCyan, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("BUSCAR", color = SpecOpsCyan)
                }
            }

            if (discovered.isNotEmpty()) {
                Text(
                    text = "PARTIDAS ENCONTRADAS EN TU WI-FI",
                    style = MaterialTheme.typography.labelSmall,
                    color = CashGold,
                    fontWeight = FontWeight.Bold
                )
                discovered.forEach { room ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                lanManager.connectToHost(
                                    hostIp = room.hostIp,
                                    port = room.port,
                                    mode = room.mode,
                                    mapId = room.mapId,
                                    teamMode = room.teamMode,
                                    playerName = heroName,
                                    characterId = settings.selectedCharacter,
                                    weaponId = settings.preferredPrimary
                                )
                            },
                        color = ObsidianNight,
                        border = BorderStroke(1.dp, HealthEmerald)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(text = room.title, style = MaterialTheme.typography.titleSmall, color = Color.White)
                                Text(
                                    text = "${room.mode.title} • ${room.hostIp}:${room.port}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HealthEmerald
                                )
                            }
                            Text(text = "CONECTAR", style = MaterialTheme.typography.labelSmall, color = SpecOpsCyan, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Text(
                text = "O CONEXIÓN DIRECTA POR IP Y PUERTO",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = ipInput,
                    onValueChange = { ipInput = it },
                    label = { Text("IP (ej. 192.168.1.12)") },
                    singleLine = true,
                    modifier = Modifier.weight(1.4f)
                )
                OutlinedTextField(
                    value = portInput,
                    onValueChange = { portInput = it.filter { ch -> ch.isDigit() }.take(5) },
                    label = { Text("Puerto") },
                    singleLine = true,
                    modifier = Modifier.weight(0.8f)
                )
                Button(
                    onClick = {
                        val p = portInput.toIntOrNull() ?: return@Button
                        if (ipInput.isBlank()) return@Button
                        lanManager.connectToHost(
                            hostIp = ipInput,
                            port = p,
                            mode = GameMode.LOCAL_WIFI_MULTIPLAYER,
                            mapId = settings.selectedMap,
                            teamMode = "EQUIPO",
                            playerName = heroName,
                            characterId = settings.selectedCharacter,
                            weaponId = settings.preferredPrimary
                        )
                    },
                    enabled = ipInput.isNotBlank() && (portInput.toIntOrNull() ?: 0) > 0,
                    modifier = Modifier.height(50.dp)
                ) {
                    Text("IR")
                }
            }
        }
    }
}
