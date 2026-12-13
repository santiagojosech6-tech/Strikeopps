package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.multiplayer.ActiveMultiplayerSession
import com.example.data.multiplayer.LocalLanMultiplayerManager
import com.example.game.engine.MapLibrary
import com.example.game.model.BotDifficulty
import com.example.game.model.CareerStats
import com.example.game.model.CharacterId
import com.example.game.model.CharacterRoster
import com.example.game.model.CharacterSpec
import com.example.game.model.EmoteType
import com.example.game.model.GameMode
import com.example.game.model.GraphicsQuality
import com.example.game.model.MapId
import com.example.game.model.OrientationMode
import com.example.game.model.PlayerSettings
import com.example.game.model.WeaponCatalog
import com.example.game.model.WeaponSlot
import com.example.ui.components.CharacterPortrait
import com.example.ui.components.LobbyStageShowcase
import com.example.ui.components.coverVisual
import com.example.ui.components.drawable3dResId
import com.example.ui.components.lobbyBackdropResId
import com.example.ui.theme.AllyBlue
import com.example.ui.theme.CashGold
import com.example.ui.theme.EnemyCrimson
import com.example.ui.theme.GunmetalBorder
import com.example.ui.theme.GunmetalElevated
import com.example.ui.theme.GunmetalSurface
import com.example.ui.theme.HealthEmerald
import com.example.ui.theme.LobbyCardPurple
import com.example.ui.theme.LobbyCreamPill
import com.example.ui.theme.LobbyCreamText
import com.example.ui.theme.LobbyGlassDark
import com.example.ui.theme.LobbyGlassLight
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.SpecOpsCyan
import com.example.ui.theme.StrikeOrange
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TextSecondary

@Composable
fun LobbyScreen(
    settings: PlayerSettings,
    stats: CareerStats,
    spokenPhrase: String? = null,
    lanManager: LocalLanMultiplayerManager? = null,
    onSelectMode: (GameMode) -> Unit,
    onSelectMap: (MapId) -> Unit,
    onSelectDifficulty: (BotDifficulty) -> Unit,
    onSelectCharacter: (CharacterId) -> Unit,
    onSelectEmote: (EmoteType) -> Unit,
    onToggleOrientation: () -> Unit,
    onDeploy: () -> Unit,
    onStartMultiplayerSession: (ActiveMultiplayerSession) -> Unit = {},
    onOpenOperators: () -> Unit,
    onOpenArmory: () -> Unit,
    onOpenSettings: () -> Unit,
    onCycleGraphicsQuality: () -> Unit = {}
) {
    val character = remember(settings.selectedCharacter) { CharacterRoster.byId(settings.selectedCharacter) }
    var showcaseSlot by remember { mutableStateOf(WeaponSlot.PRIMARY) }
    val primaryWeapon = remember(settings.preferredPrimary) { WeaponCatalog.byId(settings.preferredPrimary) }
    val secondaryWeapon = remember(settings.preferredSecondary) { WeaponCatalog.byId(settings.preferredSecondary) }
    val meleeWeapon = remember(settings.preferredMelee) { WeaponCatalog.byId(settings.preferredMelee) }
    val showcaseWeapon = when (showcaseSlot) {
        WeaponSlot.PRIMARY -> primaryWeapon
        WeaponSlot.SECONDARY -> secondaryWeapon
        WeaponSlot.MELEE -> meleeWeapon
    }
    val playerLevel = remember(stats.totalKills) { 1 + (stats.totalKills / 5) }

    var emoteTrigger by remember { mutableIntStateOf(0) }
    var showModeDialog by remember { mutableStateOf(false) }
    var showMapDialog by remember { mutableStateOf(false) }
    var showEmotePicker by remember { mutableStateOf(false) }
    var showMultiplayerDialog by remember { mutableStateOf(false) }
    var multiplayerInitialTab by remember { mutableIntStateOf(0) }

    val squadIndices = remember { mutableStateListOf<Int?>(-1, -1, -1) }
    val squadPool = remember(settings.selectedCharacter) {
        CharacterRoster.all.filter { it.id != settings.selectedCharacter }
    }
    val squadSpecs: List<CharacterSpec?> = squadIndices.map { idx ->
        if (idx == null || idx < 0) null else squadPool[idx % squadPool.size]
    }

    Box(modifier = Modifier.fillMaxSize().background(ObsidianNight)) {
        // Full-Screen Battle-Royale Style Stage + Hero Pedestal Showcase
        LobbyStageShowcase(
            character = character,
            weapon = showcaseWeapon,
            weaponSkin = settings.selectedWeaponSkin,
            mapId = settings.selectedMap,
            gameMode = settings.selectedMode,
            selectedEmote = settings.selectedEmote,
            emoteTrigger = emoteTrigger,
            spokenPhrase = spokenPhrase,
            squadSlots = squadSpecs,
            onTapSquadSlot = { slotIdx ->
                val cur = squadIndices[slotIdx] ?: -1
                squadIndices[slotIdx] = if (cur >= squadPool.size - 1) -1 else cur + 1
            },
            onPrevCharacter = {
                val all = CharacterRoster.all
                val curIdx = all.indexOfFirst { it.id == settings.selectedCharacter }.coerceAtLeast(0)
                val prevIdx = if (curIdx == 0) all.lastIndex else curIdx - 1
                onSelectCharacter(all[prevIdx].id)
            },
            onNextCharacter = {
                val all = CharacterRoster.all
                val curIdx = all.indexOfFirst { it.id == settings.selectedCharacter }.coerceAtLeast(0)
                val nextIdx = (curIdx + 1) % all.size
                onSelectCharacter(all[nextIdx].id)
            },
            onOpenOperators = onOpenOperators,
            modifier = Modifier.fillMaxSize()
        )

        // Overlay HUD Controls (Top Bar + Left Match Card + Bottom Right Badges)
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            val isLandscape = maxWidth >= 560.dp

            LobbyTopNavBar(
                character = character,
                stats = stats,
                onOpenOperators = onOpenOperators,
                onOpenArmory = onOpenArmory,
                onOpenModes = { showModeDialog = true },
                onOpenMaps = { showMapDialog = true },
                onOpenMultiplayer = {
                    multiplayerInitialTab = if (settings.selectedMode.isLocalWifiMode) 1 else 0
                    showMultiplayerDialog = true
                },
                onOpenSettings = onOpenSettings,
                modifier = Modifier.align(Alignment.TopCenter)
            )

            if (isLandscape) {
                MatchControlPanel(
                    settings = settings,
                    playerLevel = playerLevel,
                    primaryShortName = primaryWeapon.shortName,
                    onCycleDifficulty = {
                        val diffs = BotDifficulty.entries
                        val next = diffs[(settings.difficulty.ordinal + 1) % diffs.size]
                        onSelectDifficulty(next)
                    },
                    onOpenModePicker = { showModeDialog = true },
                    onOpenMultiplayer = {
                        multiplayerInitialTab = if (settings.selectedMode.isLocalWifiMode) 1 else 0
                        showMultiplayerDialog = true
                    },
                    onOpenMapPicker = { showMapDialog = true },
                    onDeploy = onDeploy,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(bottom = 24.dp)
                        .width(248.dp)
                )

                val is4k = settings.graphicsQuality == GraphicsQuality.HD_4K
                Surface(
                    color = LobbyGlassDark,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (is4k) SpecOpsCyan.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onCycleGraphicsQuality() }
                        .testTag("lobby_quality_chip")
                ) {
                    Text(
                        text = "${settings.graphicsQuality.shortLabel}  •  ${settings.graphicsQuality.title}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (is4k) SpecOpsCyan else Color.White.copy(alpha = 0.88f),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                BottomRightActionBar(
                    playerLevel = playerLevel,
                    stats = stats,
                    orientationMode = settings.orientationMode,
                    selectedEmote = settings.selectedEmote,
                    showcaseSlot = showcaseSlot,
                    showcaseWeaponId = showcaseWeapon.id,
                    showcaseWeaponShortName = showcaseWeapon.shortName,
                    showcaseIsEvo = showcaseWeapon.isEvoLimited,
                    skinTitle = settings.selectedWeaponSkin.title,
                    showEmotePicker = showEmotePicker,
                    onCycleWeaponSlot = {
                        showcaseSlot = when (showcaseSlot) {
                            WeaponSlot.PRIMARY -> WeaponSlot.SECONDARY
                            WeaponSlot.SECONDARY -> WeaponSlot.MELEE
                            WeaponSlot.MELEE -> WeaponSlot.PRIMARY
                        }
                    },
                    onToggleEmotePicker = { showEmotePicker = !showEmotePicker },
                    onSelectEmote = { emote ->
                        onSelectEmote(emote)
                        emoteTrigger++
                    },
                    onToggleOrientation = onToggleOrientation,
                    onTriggerEmote = { emoteTrigger++ },
                    onOpenMaps = { showMapDialog = true },
                    modifier = Modifier.align(Alignment.BottomEnd)
                )
            } else {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MatchControlPanel(
                        settings = settings,
                        playerLevel = playerLevel,
                        primaryShortName = primaryWeapon.shortName,
                        onCycleDifficulty = {
                            val diffs = BotDifficulty.entries
                            val next = diffs[(settings.difficulty.ordinal + 1) % diffs.size]
                            onSelectDifficulty(next)
                        },
                        onOpenModePicker = { showModeDialog = true },
                        onOpenMultiplayer = {
                            multiplayerInitialTab = if (settings.selectedMode.isLocalWifiMode) 1 else 0
                            showMultiplayerDialog = true
                        },
                        onOpenMapPicker = { showMapDialog = true },
                        onDeploy = onDeploy,
                        modifier = Modifier.fillMaxWidth()
                    )
                    BottomRightActionBar(
                        playerLevel = playerLevel,
                        stats = stats,
                        orientationMode = settings.orientationMode,
                        selectedEmote = settings.selectedEmote,
                        showcaseSlot = showcaseSlot,
                        showcaseWeaponId = showcaseWeapon.id,
                        showcaseWeaponShortName = showcaseWeapon.shortName,
                        showcaseIsEvo = showcaseWeapon.isEvoLimited,
                        skinTitle = settings.selectedWeaponSkin.title,
                        showEmotePicker = showEmotePicker,
                        onCycleWeaponSlot = {
                            showcaseSlot = when (showcaseSlot) {
                                WeaponSlot.PRIMARY -> WeaponSlot.SECONDARY
                                WeaponSlot.SECONDARY -> WeaponSlot.MELEE
                                WeaponSlot.MELEE -> WeaponSlot.PRIMARY
                            }
                        },
                        onToggleEmotePicker = { showEmotePicker = !showEmotePicker },
                        onSelectEmote = { emote ->
                            onSelectEmote(emote)
                            emoteTrigger++
                        },
                        onToggleOrientation = onToggleOrientation,
                        onTriggerEmote = { emoteTrigger++ },
                        onOpenMaps = { showMapDialog = true },
                        modifier = Modifier.align(Alignment.End)
                    )
                }
            }
        }
    }

    if (showModeDialog) {
        GameModePickerDialog(
            selectedMode = settings.selectedMode,
            onSelectMode = { mode ->
                onSelectMode(mode)
                showModeDialog = false
            },
            onDismiss = { showModeDialog = false }
        )
    }

    if (showMapDialog) {
        MapAndDifficultyDialog(
            selectedMap = settings.selectedMap,
            selectedDifficulty = settings.difficulty,
            onSelectMap = onSelectMap,
            onSelectDifficulty = onSelectDifficulty,
            onDismiss = { showMapDialog = false }
        )
    }

    if (showMultiplayerDialog && lanManager != null) {
        MultiplayerHubDialog(
            initialTab = multiplayerInitialTab,
            settings = settings,
            stats = stats,
            lanManager = lanManager,
            onStartSession = { session ->
                showMultiplayerDialog = false
                onStartMultiplayerSession(session)
            },
            onDismiss = { showMultiplayerDialog = false }
        )
    }
}

@Composable
private fun LobbyTopNavBar(
    character: CharacterSpec,
    stats: CareerStats,
    onOpenOperators: () -> Unit,
    onOpenArmory: () -> Unit,
    onOpenModes: () -> Unit,
    onOpenMaps: () -> Unit,
    onOpenMultiplayer: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Active JUGAR Pill (bright cream rounded square like screenshot #2!)
            Surface(
                color = LobbyCreamPill,
                shape = RoundedCornerShape(10.dp),
                shadowElevation = 4.dp
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = LobbyCreamText,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "JUGAR",
                        style = MaterialTheme.typography.labelSmall,
                        color = LobbyCreamText,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            TopNavIconTab(
                icon = Icons.Default.Person,
                label = "HÉROES",
                onClick = onOpenOperators,
                testTag = "lobby_operators_button"
            )
            TopNavIconTab(
                icon = Icons.Default.GpsFixed,
                label = "ARMAS",
                onClick = onOpenArmory,
                testTag = "lobby_armory_button"
            )
            TopNavIconTab(
                icon = Icons.Default.SportsEsports,
                label = "MODOS",
                onClick = onOpenModes,
                testTag = "lobby_modes_button"
            )
            TopNavIconTab(
                icon = Icons.Default.Public,
                label = "EN LÍNEA",
                onClick = onOpenMultiplayer,
                testTag = "lobby_multiplayer_button"
            )
            TopNavIconTab(
                icon = Icons.Default.Map,
                label = "MAPAS",
                onClick = onOpenMaps,
                testTag = "lobby_maps_button"
            )
            TopNavIconTab(
                icon = Icons.Default.Settings,
                label = "AJUSTES",
                onClick = onOpenSettings,
                testTag = "lobby_settings_button"
            )
        }

        Spacer(Modifier.width(8.dp))

        // Top-Right Currency/Stats Pill + Operator Avatar Badge
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                color = LobbyGlassDark,
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, LobbyGlassLight)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = null,
                        tint = CashGold,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "${stats.totalKills}",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "• ${String.format("%.1f", stats.kdRatio)} K/D",
                        style = MaterialTheme.typography.labelSmall,
                        color = SpecOpsCyan
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable { onOpenOperators() }
            ) {
                CharacterPortrait(
                    character = character,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .border(2.dp, LobbyCreamPill, CircleShape)
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(HealthEmerald)
                        .border(1.5.dp, ObsidianNight, CircleShape)
                )
            }
        }
    }
}

@Composable
private fun TopNavIconTab(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        modifier = Modifier
            .height(44.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .testTag(testTag),
        color = LobbyGlassDark.copy(alpha = 0.58f),
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.9f),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MatchControlPanel(
    settings: PlayerSettings,
    playerLevel: Int,
    primaryShortName: String,
    onCycleDifficulty: () -> Unit,
    onOpenModePicker: () -> Unit,
    onOpenMultiplayer: () -> Unit,
    onOpenMapPicker: () -> Unit,
    onDeploy: () -> Unit,
    modifier: Modifier = Modifier
) {
    val mode = settings.selectedMode
    val modeCover = mode.coverVisual()
    val map = settings.selectedMap

    Surface(
        modifier = modifier,
        color = LobbyGlassDark,
        border = BorderStroke(1.dp, LobbyGlassLight),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Mode Cover Banner (Portada individual del modo seleccionado)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onOpenModePicker() }
            ) {
                Image(
                    painter = painterResource(id = modeCover.coverResId),
                    contentDescription = mode.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(ObsidianNight.copy(alpha = 0.35f), ObsidianNight.copy(alpha = 0.90f))
                            )
                        )
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = mode.tag,
                            style = MaterialTheme.typography.labelSmall,
                            color = modeCover.primaryAccent,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onCycleDifficulty() }
                                .testTag("lobby_difficulty_chip"),
                            color = StrikeOrange.copy(alpha = 0.32f),
                            border = BorderStroke(1.dp, StrikeOrange),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "BOTS: ${settings.difficulty.title.uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }

                    Text(
                        text = mode.title.uppercase(),
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.align(Alignment.BottomStart)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .clickable { onOpenModePicker() }
                        .testTag("change_mode_chip"),
                    color = Color.White.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(9.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Modos (${GameMode.entries.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .weight(0.95f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .clickable { onOpenMultiplayer() }
                        .testTag("open_multiplayer_chip"),
                    color = SpecOpsCyan.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, SpecOpsCyan.copy(alpha = 0.8f)),
                    shape = RoundedCornerShape(9.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Public,
                            contentDescription = null,
                            tint = SpecOpsCyan,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "ONLINE / WI-FI",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Colorful Gradient Map + Loadout Card (like "ESPECIAL Niv. 5" in screenshot #2)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(LobbyCardPurple, SpecOpsCyan.copy(alpha = 0.72f), CashGold.copy(alpha = 0.85f))
                        )
                    )
                    .clickable { onOpenMapPicker() }
                    .testTag("map_banner_chip")
                    .padding(horizontal = 9.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MapPreviewThumbnail(
                        mapId = map,
                        selected = true,
                        modifier = Modifier.size(46.dp, 34.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = map.title,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(color = ObsidianNight.copy(alpha = 0.78f), shape = RoundedCornerShape(4.dp)) {
                                Text(
                                    text = primaryShortName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CashGold,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                            Surface(color = Color.White, shape = RoundedCornerShape(4.dp)) {
                                Text(
                                    text = "Niv. $playerLevel",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LobbyCreamText,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Bright Cream Primary JUGAR / DESPLEGAR CTA Button
            Button(
                onClick = onDeploy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("deploy_button"),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = LobbyCreamPill,
                    contentColor = LobbyCreamText
                )
            ) {
                Text(
                    text = stringResource(R.string.btn_deploy),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
private fun BottomRightActionBar(
    playerLevel: Int,
    stats: CareerStats,
    orientationMode: OrientationMode,
    selectedEmote: EmoteType,
    showcaseSlot: WeaponSlot,
    showcaseWeaponId: com.example.game.model.WeaponId,
    showcaseWeaponShortName: String,
    showcaseIsEvo: Boolean,
    skinTitle: String,
    showEmotePicker: Boolean,
    onCycleWeaponSlot: () -> Unit,
    onToggleEmotePicker: () -> Unit,
    onSelectEmote: (EmoteType) -> Unit,
    onToggleOrientation: () -> Unit,
    onTriggerEmote: () -> Unit,
    onOpenMaps: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Selectable Emote Wheel / Quick Strip when toggled
        if (showEmotePicker) {
            Surface(
                modifier = Modifier.widthIn(max = 460.dp),
                color = LobbyGlassDark,
                border = BorderStroke(1.dp, SpecOpsCyan.copy(alpha = 0.65f)),
                shape = RoundedCornerShape(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    EmoteType.entries.forEach { emote ->
                        val active = emote == selectedEmote
                        Surface(
                            modifier = Modifier
                                .height(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onSelectEmote(emote) }
                                .testTag("emote_select_${emote.name.lowercase()}"),
                            color = if (active) SpecOpsCyan.copy(alpha = 0.28f) else ObsidianNight.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, if (active) SpecOpsCyan else LobbyGlassLight),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = emote.title.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) SpecOpsCyan else Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Weapon Slot Showcase Pill + 3D Weapon Thumbnail + Level & Wins Square Badges
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val slotTag = when (showcaseSlot) {
                WeaponSlot.PRIMARY -> "RIFLE"
                WeaponSlot.SECONDARY -> "PISTOLA"
                WeaponSlot.MELEE -> "CUCHILLO"
            }
            val evoBorder = if (showcaseIsEvo) Color(0xFFEC4899) else CashGold.copy(alpha = 0.75f)
            Surface(
                modifier = Modifier
                    .height(44.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onCycleWeaponSlot() }
                    .testTag("lobby_weapon_slot_chip"),
                color = LobbyGlassDark,
                border = BorderStroke(1.dp, evoBorder),
                shape = RoundedCornerShape(8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Image(
                        painter = painterResource(id = showcaseWeaponId.drawable3dResId()),
                        contentDescription = showcaseWeaponShortName,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(44.dp, 28.dp)
                    )
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = if (showcaseIsEvo) "EVO ★ $showcaseWeaponShortName" else "$slotTag • $showcaseWeaponShortName",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (showcaseIsEvo) Color(0xFFF472B6) else CashGold,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = "Skin 3D: $skinTitle",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f),
                            maxLines = 1
                        )
                    }
                }
            }
            Surface(
                color = LobbyCreamPill.copy(alpha = 0.92f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "NIV.",
                        style = MaterialTheme.typography.labelSmall,
                        color = LobbyCreamText
                    )
                    Text(
                        text = "$playerLevel",
                        style = MaterialTheme.typography.titleMedium,
                        color = LobbyCreamText,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
            Surface(
                color = LobbyCreamPill.copy(alpha = 0.92f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "VICT.",
                        style = MaterialTheme.typography.labelSmall,
                        color = LobbyCreamText
                    )
                    Text(
                        text = "${stats.matchesWon}",
                        style = MaterialTheme.typography.titleMedium,
                        color = StrikeOrange,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        // Cream Action Pill Row (Orientation + EMOTES + GESTO + MAPA)
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Surface(
                modifier = Modifier
                    .height(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onToggleOrientation() }
                    .testTag("toggle_orientation_button"),
                color = LobbyGlassDark,
                border = BorderStroke(1.dp, if (orientationMode == OrientationMode.HORIZONTAL) SpecOpsCyan else LobbyGlassLight),
                shape = RoundedCornerShape(10.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ScreenRotation,
                        contentDescription = null,
                        tint = if (orientationMode == OrientationMode.HORIZONTAL) SpecOpsCyan else Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (orientationMode == OrientationMode.HORIZONTAL) "HORIZ." else "AUTO",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (orientationMode == OrientationMode.HORIZONTAL) SpecOpsCyan else Color.White
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .height(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onToggleEmotePicker() }
                    .testTag("emote_picker_button"),
                color = LobbyGlassDark,
                border = BorderStroke(1.dp, if (showEmotePicker) SpecOpsCyan else LobbyGlassLight),
                shape = RoundedCornerShape(10.dp)
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = selectedEmote.title.uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (showEmotePicker) SpecOpsCyan else TacticalAmber,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .height(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onTriggerEmote() }
                    .testTag("lobby_emote_button"),
                color = LobbyCreamPill,
                shape = RoundedCornerShape(10.dp)
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 13.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "GESTO",
                        style = MaterialTheme.typography.labelLarge,
                        color = LobbyCreamText,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .height(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onOpenMaps() },
                color = LobbyCreamPill,
                shape = RoundedCornerShape(10.dp)
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 13.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "MAPA",
                        style = MaterialTheme.typography.labelLarge,
                        color = LobbyCreamText,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun GameModePickerDialog(
    selectedMode: GameMode,
    onSelectMode: (GameMode) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = GunmetalSurface,
            border = BorderStroke(1.dp, GunmetalBorder),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .widthIn(max = 590.dp)
                .heightIn(max = 430.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "MODOS DE JUEGO (${GameMode.entries.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.cd_back), tint = Color.White)
                    }
                }
                val modeRows = remember { GameMode.entries.chunked(2) }
                LazyColumn(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .testTag("mode_picker_list"),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(modeRows) { rowModes ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowModes.forEach { mode ->
                                val active = mode == selectedMode
                                val cover = mode.coverVisual()
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onSelectMode(mode) }
                                        .testTag("mode_${mode.name.lowercase()}"),
                                    color = if (active) GunmetalElevated else ObsidianNight,
                                    border = BorderStroke(
                                        if (active) 2.dp else 1.dp,
                                        if (active) StrikeOrange else cover.primaryAccent.copy(alpha = 0.45f)
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Column {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(64.dp)
                                        ) {
                                            Image(
                                                painter = painterResource(id = cover.coverResId),
                                                contentDescription = mode.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(
                                                        Brush.verticalGradient(
                                                            colors = listOf(Color.Transparent, ObsidianNight.copy(alpha = 0.88f))
                                                        )
                                                    )
                                                    .padding(6.dp)
                                            ) {
                                                Surface(
                                                    color = ObsidianNight.copy(alpha = 0.78f),
                                                    shape = RoundedCornerShape(4.dp),
                                                    modifier = Modifier.align(Alignment.TopStart)
                                                ) {
                                                    Text(
                                                        text = mode.tag,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = cover.primaryAccent,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                    )
                                                }
                                                Surface(
                                                    color = cover.secondaryAccent.copy(alpha = 0.85f),
                                                    shape = RoundedCornerShape(4.dp),
                                                    modifier = Modifier.align(Alignment.BottomEnd)
                                                ) {
                                                    Text(
                                                        text = cover.playerLabel,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = Color.White,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Column(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = mode.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = Color.White,
                                                fontWeight = FontWeight.ExtraBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = mode.subtitle,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextSecondary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                            if (rowModes.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MapAndDifficultyDialog(
    selectedMap: MapId,
    selectedDifficulty: BotDifficulty,
    onSelectMap: (MapId) -> Unit,
    onSelectDifficulty: (BotDifficulty) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = GunmetalSurface,
            border = BorderStroke(1.dp, GunmetalBorder),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .widthIn(max = 580.dp)
                .heightIn(max = 430.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SELECCIÓN DE MAPA Y BOTS",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.cd_back), tint = Color.White)
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MapId.entries.chunked(2).forEach { rowMaps ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowMaps.forEach { map ->
                                val active = map == selectedMap
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onSelectMap(map) }
                                        .testTag("map_${map.name.lowercase()}"),
                                    color = if (active) GunmetalElevated else ObsidianNight,
                                    border = BorderStroke(if (active) 1.5.dp else 1.dp, if (active) SpecOpsCyan else GunmetalBorder),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        MapPreviewThumbnail(
                                            mapId = map,
                                            selected = active,
                                            modifier = Modifier.fillMaxWidth().height(46.dp)
                                        )
                                        Text(
                                            text = map.themeTag,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (active) SpecOpsCyan else TacticalAmber
                                        )
                                        Text(
                                            text = map.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = Color.White,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Text(
                        text = "DIFICULTAD DE BOTS",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BotDifficulty.entries.forEach { diff ->
                            val active = selectedDifficulty == diff
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onSelectDifficulty(diff) }
                                    .testTag("diff_${diff.name.lowercase()}"),
                                color = if (active) StrikeOrange.copy(alpha = 0.24f) else ObsidianNight,
                                border = BorderStroke(1.dp, if (active) StrikeOrange else GunmetalBorder),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = diff.title.uppercase(),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (active) StrikeOrange else TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MapPreviewThumbnail(
    mapId: MapId,
    selected: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(ObsidianNight)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) SpecOpsCyan else TacticalAmber.copy(alpha = 0.55f),
                shape = RoundedCornerShape(6.dp)
            )
    ) {
        Image(
            painter = painterResource(id = mapId.lobbyBackdropResId()),
            contentDescription = mapId.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, ObsidianNight.copy(alpha = 0.35f))
                    )
                )
        )
    }
}
