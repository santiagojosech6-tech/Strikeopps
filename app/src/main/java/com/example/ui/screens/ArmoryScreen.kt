package com.example.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.audio.SoundEngine
import com.example.game.model.PlayerSettings
import com.example.game.model.WeaponCatalog
import com.example.game.model.WeaponId
import com.example.game.model.WeaponSkin
import com.example.game.model.WeaponSlot
import com.example.game.model.WeaponSpec
import com.example.ui.components.drawable3dResId
import com.example.ui.theme.CashGold
import com.example.ui.theme.GunmetalBorder
import com.example.ui.theme.GunmetalElevated
import com.example.ui.theme.GunmetalSurface
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.SpecOpsCyan
import com.example.ui.theme.StrikeOrange
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TextSecondary

private enum class ArmoryTab(val label: String, val tag: String) {
    EVO("EVO LIMITADAS", "evo"),
    PRIMARY("PRIMARIAS", "primary"),
    SECONDARY("PISTOLAS", "secondary"),
    MELEE("CUCHILLO", "melee")
}

@Composable
fun ArmoryScreen(
    settings: PlayerSettings,
    onEquipWeapon: (WeaponId, WeaponSlot) -> Unit,
    onSelectWeaponSkin: (WeaponSkin) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val previewSound = remember { SoundEngine(context).apply { volume = settings.soundVolume } }
    LaunchedEffect(settings.soundVolume) { previewSound.volume = settings.soundVolume }
    DisposableEffect(Unit) {
        onDispose { previewSound.release() }
    }

    var selectedTab by remember { mutableStateOf(ArmoryTab.PRIMARY) }
    val weapons = remember(selectedTab) {
        when (selectedTab) {
            ArmoryTab.EVO -> WeaponCatalog.all.filter { it.isEvoLimited }
            ArmoryTab.PRIMARY -> WeaponCatalog.all
                .filter { it.slot == WeaponSlot.PRIMARY }
                .sortedByDescending { it.isEvoLimited }
            ArmoryTab.SECONDARY -> WeaponCatalog.all
                .filter { it.slot == WeaponSlot.SECONDARY }
                .sortedByDescending { it.isEvoLimited }
            ArmoryTab.MELEE -> WeaponCatalog.all
                .filter { it.slot == WeaponSlot.MELEE }
                .sortedByDescending { it.isEvoLimited }
        }
    }

    var spotlightWeaponId by remember(selectedTab) {
        val equippedInTab = when (selectedTab) {
            ArmoryTab.EVO -> WeaponId.EVO_MAMBO
            ArmoryTab.PRIMARY -> settings.preferredPrimary
            ArmoryTab.SECONDARY -> settings.preferredSecondary
            ArmoryTab.MELEE -> settings.preferredMelee
        }
        mutableStateOf(
            weapons.firstOrNull { it.id == equippedInTab }?.id
                ?: weapons.firstOrNull()?.id
                ?: settings.preferredPrimary
        )
    }
    val spotlightWeapon = remember(spotlightWeaponId, weapons) {
        weapons.firstOrNull { it.id == spotlightWeaponId } ?: WeaponCatalog.byId(spotlightWeaponId)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0A0F1A), ObsidianNight)
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 1140.dp)
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(MaterialTheme.shapes.medium)
                        .background(GunmetalSurface)
                        .border(1.dp, GunmetalBorder, MaterialTheme.shapes.medium)
                        .testTag("armory_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.btn_armory),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "${weapons.size} armas • Skins 3D Blender & Edición Evo Limitada",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    color = TacticalAmber.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, TacticalAmber.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = "SKIN: ${settings.selectedWeaponSkin.title.uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TacticalAmber,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        maxLines = 1
                    )
                }
            }

            // Blender 3D Skins Strip (always immediately visible & selectable)
            BlenderSkinStrip(
                activeSkin = settings.selectedWeaponSkin,
                onSelectWeaponSkin = onSelectWeaponSkin
            )

            // Main Split-Pane Workspace
            BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                val isWide = maxWidth >= 560.dp
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Left: Featured 3D Gun & Telemetry Stage
                        val spotlightEquipped = isWeaponEquipped(spotlightWeapon, settings)
                        ArmorySpotlightStage(
                            weapon = spotlightWeapon,
                            skin = settings.selectedWeaponSkin,
                            isEquipped = spotlightEquipped,
                            onPreviewSound = { previewSound.playWeaponPreview(spotlightWeapon.id) },
                            onEquip = {
                                if (spotlightWeapon.id == WeaponId.EVO_MAMBO) {
                                    previewSound.playWeaponPreview(spotlightWeapon.id)
                                }
                                onEquipWeapon(spotlightWeapon.id, spotlightWeapon.slot)
                            },
                            modifier = Modifier
                                .weight(0.39f)
                                .fillMaxHeight()
                        )

                        // Right: Category Tabs + Responsive Arsenal Grid
                        Column(
                            modifier = Modifier
                                .weight(0.61f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ArmoryCategoryTabs(
                                selectedTab = selectedTab,
                                onSelectTab = { selectedTab = it }
                            )
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = 205.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .testTag("armory_grid"),
                                contentPadding = PaddingValues(bottom = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(weapons, key = { it.id.name }) { weapon ->
                                    WeaponDetailCard(
                                        weapon = weapon,
                                        skin = settings.selectedWeaponSkin,
                                        isEquipped = isWeaponEquipped(weapon, settings),
                                        isFocused = spotlightWeapon.id == weapon.id,
                                        onPreviewSound = { previewSound.playWeaponPreview(weapon.id) },
                                        onEquip = {
                                            spotlightWeaponId = weapon.id
                                            if (weapon.id == WeaponId.EVO_MAMBO) {
                                                previewSound.playWeaponPreview(weapon.id)
                                            }
                                            onEquipWeapon(weapon.id, weapon.slot)
                                        }
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ArmoryCategoryTabs(
                            selectedTab = selectedTab,
                            onSelectTab = { selectedTab = it }
                        )
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 240.dp),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .testTag("armory_grid"),
                            contentPadding = PaddingValues(bottom = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(weapons, key = { it.id.name }) { weapon ->
                                WeaponDetailCard(
                                    weapon = weapon,
                                    skin = settings.selectedWeaponSkin,
                                    isEquipped = isWeaponEquipped(weapon, settings),
                                    isFocused = spotlightWeapon.id == weapon.id,
                                    onPreviewSound = { previewSound.playWeaponPreview(weapon.id) },
                                    onEquip = {
                                        spotlightWeaponId = weapon.id
                                        if (weapon.id == WeaponId.EVO_MAMBO) {
                                            previewSound.playWeaponPreview(weapon.id)
                                        }
                                        onEquipWeapon(weapon.id, weapon.slot)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BlenderSkinStrip(
    activeSkin: WeaponSkin,
    onSelectWeaponSkin: (WeaponSkin) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        WeaponSkin.entries.forEach { skin ->
            val active = activeSkin == skin
            val skinAccent = if (skin == WeaponSkin.ORIGINAL) TextSecondary else Color(
                skin.accentColor[0], skin.accentColor[1], skin.accentColor[2]
            )
            Surface(
                modifier = Modifier
                    .width(122.dp)
                    .height(50.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onSelectWeaponSkin(skin) }
                    .testTag("skin_${skin.name.lowercase()}"),
                color = if (active) SpecOpsCyan.copy(alpha = 0.16f) else GunmetalSurface,
                border = BorderStroke(
                    width = if (active) 1.7.dp else 1.dp,
                    color = if (active) SpecOpsCyan else GunmetalBorder
                ),
                shape = RoundedCornerShape(10.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(id = skin.drawable3dResId()),
                        contentDescription = "Blender 3D ${skin.title}",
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
                    )
                    Surface(
                        color = ObsidianNight.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(4.dp)
                    ) {
                        Text(
                            text = "BLENDER",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.82f),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 3.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = skin.title,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) SpecOpsCyan else Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(skinAccent)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ArmoryCategoryTabs(
    selectedTab: ArmoryTab,
    onSelectTab: (ArmoryTab) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        ArmoryTab.entries.forEach { tab ->
            val active = selectedTab == tab
            val isEvoTab = tab == ArmoryTab.EVO
            val accent = if (isEvoTab) Color(0xFFEC4899) else StrikeOrange
            Surface(
                modifier = Modifier
                    .weight(if (isEvoTab) 1.25f else 1f)
                    .height(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onSelectTab(tab) }
                    .testTag("armory_tab_${tab.tag}"),
                color = if (active) accent.copy(alpha = 0.24f) else GunmetalSurface,
                border = BorderStroke(
                    width = if (active || isEvoTab) 1.3.dp else 1.dp,
                    color = if (active) accent else if (isEvoTab) CashGold.copy(alpha = 0.55f) else GunmetalBorder
                ),
                shape = RoundedCornerShape(10.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isEvoTab) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = if (active) accent else CashGold,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                    }
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (active) accent else if (isEvoTab) CashGold else TextSecondary,
                        fontWeight = if (isEvoTab || active) FontWeight.ExtraBold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun ArmorySpotlightStage(
    weapon: WeaponSpec,
    skin: WeaponSkin,
    isEquipped: Boolean,
    onPreviewSound: () -> Unit,
    onEquip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "spotlight")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(1300), RepeatMode.Reverse),
        label = "spotlight_pulse"
    )
    val accent = weapon.evoGlowColor?.let { Color(it[0], it[1], it[2]) }
        ?: if (skin != WeaponSkin.ORIGINAL) Color(skin.accentColor[0], skin.accentColor[1], skin.accentColor[2])
        else StrikeOrange

    Surface(
        modifier = modifier,
        color = GunmetalSurface.copy(alpha = 0.94f),
        border = BorderStroke(1.3.dp, if (isEquipped) SpecOpsCyan else accent.copy(alpha = 0.65f)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = 0.18f * pulse), Color(0xFF0A0E17))
                    )
                )
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Title + Badges
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (weapon.isEvoLimited) "★ ${weapon.evoEdition ?: "EVO LIMITADA"}" else "${weapon.categoryLabel} • ${skin.title.uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (weapon.isEvoLimited) CashGold else accent,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = weapon.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (weapon.cost > 0) {
                    Text(
                        text = "$${weapon.cost}",
                        style = MaterialTheme.typography.titleMedium,
                        color = CashGold,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            // Large 3D Weapon Render Stage
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianNight.copy(alpha = 0.72f))
                    .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            ) {
                Image(
                    painter = painterResource(id = weapon.id.drawable3dResId()),
                    contentDescription = weapon.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp)
                )
                Surface(
                    color = ObsidianNight.copy(alpha = 0.80f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { onPreviewSound() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "Probar sonido arma",
                            tint = accent,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "SONIDO",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Full 5-Stat Tactical Telemetry
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    text = weapon.evoPerk?.let { "★ $it" } ?: weapon.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (weapon.isEvoLimited) Color.White else TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatBar("DAÑO (${weapon.damage})", (weapon.damage / 135f).coerceIn(0.15f, 1f), StrikeOrange, Modifier.weight(1f))
                    StatBar("CADENCIA", (1f - weapon.fireRateMs / 1200f).coerceIn(0.15f, 1f), SpecOpsCyan, Modifier.weight(1f))
                    StatBar("PRECISIÓN", (1f - weapon.spreadAds / 0.06f).coerceIn(0.2f, 1f), CashGold, Modifier.weight(1f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val mobility = (weapon.moveSpeedMultiplier / 1.18f).coerceIn(0.2f, 1f)
                    val magRatio = if (weapon.slot == WeaponSlot.MELEE) 1f else (weapon.magSize / 100f).coerceIn(0.15f, 1f)
                    StatBar("MOVILIDAD", mobility, Color(0xFF34D399), Modifier.weight(1f))
                    StatBar(
                        if (weapon.slot == WeaponSlot.MELEE) "CABEZA x${weapon.headshotMultiplier}" else "CARGADOR ${weapon.magSize}",
                        magRatio,
                        Color(0xFFA78BFA),
                        Modifier.weight(1f)
                    )
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(30.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onEquip() },
                        color = if (isEquipped) SpecOpsCyan.copy(alpha = 0.20f) else accent,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = if (isEquipped) "EQUIPADO" else "EQUIPAR",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isEquipped) SpecOpsCyan else Color.White,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeaponDetailCard(
    weapon: WeaponSpec,
    skin: WeaponSkin,
    isEquipped: Boolean,
    isFocused: Boolean,
    onPreviewSound: () -> Unit,
    onEquip: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "evo_card")
    val evoPulse by infiniteTransition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(1300), RepeatMode.Reverse),
        label = "evo_pulse"
    )

    val evoGlowColor = weapon.evoGlowColor?.let { Color(it[0], it[1], it[2]) } ?: Color(0xFFEC4899)
    val cardBorderColor = when {
        isEquipped -> SpecOpsCyan
        isFocused -> StrikeOrange
        weapon.isEvoLimited -> evoGlowColor.copy(alpha = evoPulse)
        else -> GunmetalBorder
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onEquip() }
            .testTag("weapon_card_${weapon.id.name.lowercase()}"),
        color = if (isEquipped || isFocused) GunmetalElevated else GunmetalSurface,
        border = BorderStroke(
            width = if (isEquipped || isFocused || weapon.isEvoLimited) 1.6.dp else 1.dp,
            color = cardBorderColor
        ),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (weapon.isEvoLimited) {
                            Surface(
                                color = evoGlowColor.copy(alpha = 0.24f),
                                border = BorderStroke(1.dp, CashGold),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = "EVO NV.${weapon.evoMaxLevel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CashGold,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        }
                        Text(
                            text = if (weapon.isEvoLimited) weapon.categoryLabel else "${weapon.categoryLabel} • ${skin.title.uppercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (weapon.isEvoLimited) evoGlowColor else StrikeOrange,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = weapon.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (isEquipped) {
                    Surface(
                        color = SpecOpsCyan.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = SpecOpsCyan,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = "EQUIPADO",
                                style = MaterialTheme.typography.labelSmall,
                                color = SpecOpsCyan
                            )
                        }
                    }
                } else if (weapon.cost > 0) {
                    Text(
                        text = "$${weapon.cost}",
                        style = MaterialTheme.typography.labelLarge,
                        color = CashGold,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            Weapon3DShowcaseBox(
                weapon = weapon,
                skin = skin,
                evoGlowColor = evoGlowColor,
                evoPulse = evoPulse,
                onPreviewSound = onPreviewSound
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatBar("DAÑO", (weapon.damage / 135f).coerceIn(0.15f, 1f), StrikeOrange, Modifier.weight(1f))
                StatBar("CADENCIA", (1f - weapon.fireRateMs / 1200f).coerceIn(0.15f, 1f), SpecOpsCyan, Modifier.weight(1f))
                StatBar("PRECISIÓN", (1f - weapon.spreadAds / 0.06f).coerceIn(0.2f, 1f), CashGold, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun Weapon3DShowcaseBox(
    weapon: WeaponSpec,
    skin: WeaponSkin,
    evoGlowColor: Color,
    evoPulse: Float,
    onPreviewSound: () -> Unit
) {
    val stageGlow = if (weapon.isEvoLimited) {
        evoGlowColor.copy(alpha = 0.28f * evoPulse)
    } else if (skin != WeaponSkin.ORIGINAL) {
        Color(skin.accentColor[0], skin.accentColor[1], skin.accentColor[2]).copy(alpha = 0.18f)
    } else {
        SpecOpsCyan.copy(alpha = 0.10f)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
                Brush.radialGradient(
                    colors = listOf(stageGlow, ObsidianNight.copy(alpha = 0.92f))
                )
            )
            .border(
                1.dp,
                if (weapon.isEvoLimited) evoGlowColor.copy(alpha = 0.45f) else GunmetalBorder.copy(alpha = 0.5f),
                RoundedCornerShape(10.dp)
            )
    ) {
        Image(
            painter = painterResource(id = weapon.id.drawable3dResId()),
            contentDescription = "Modelo 3D ${weapon.name}",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 4.dp)
        )

        if (weapon.id == WeaponId.EVO_MAMBO) {
            Image(
                painter = painterResource(id = R.drawable.badge_mambo_uma),
                contentDescription = "Matikanetannhauser Mambo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(5.dp)
                    .size(28.dp)
                    .clip(CircleShape)
                    .border(1.5.dp, evoGlowColor, CircleShape)
            )
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(5.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .clickable { onPreviewSound() }
                    .testTag("test_mambo_sound_button"),
                color = evoGlowColor,
                shape = RoundedCornerShape(999.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "Probar sonido Mambo",
                        tint = Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = "¡MAMBO!",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        } else if (weapon.isEvoLimited) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(5.dp),
                color = ObsidianNight.copy(alpha = 0.78f),
                border = BorderStroke(1.dp, CashGold.copy(alpha = 0.7f)),
                shape = RoundedCornerShape(6.dp)
            ) {
                Text(
                    text = weapon.evoEdition ?: "LIMITADA",
                    style = MaterialTheme.typography.labelSmall,
                    color = CashGold,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                )
            }
        }
    }
}

private fun isWeaponEquipped(weapon: WeaponSpec, settings: PlayerSettings): Boolean = when (weapon.slot) {
    WeaponSlot.PRIMARY -> settings.preferredPrimary == weapon.id
    WeaponSlot.SECONDARY -> settings.preferredSecondary == weapon.id
    WeaponSlot.MELEE -> settings.preferredMelee == weapon.id
}

@Composable
private fun StatBar(label: String, progress: Float, color: Color, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = color,
            trackColor = ObsidianNight
        )
    }
}
