package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.engine.MapLibrary
import com.example.game.model.GameMode
import com.example.game.model.HudState
import com.example.game.model.WeaponSlot
import com.example.ui.theme.AllyBlue
import com.example.ui.theme.ArmorSky
import com.example.ui.theme.CashGold
import com.example.ui.theme.EnemyCrimson
import com.example.ui.theme.GunmetalBorder
import com.example.ui.theme.GunmetalSurface
import com.example.ui.theme.HealthEmerald
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.SpecOpsCyan
import com.example.ui.theme.StrikeOrange
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@Composable
fun FpsHudOverlay(
    hud: HudState,
    crosshairColorIndex: Int,
    showFps: Boolean,
    onMoveJoystick: (Float, Float) -> Unit,
    onLookDelta: (Float, Float) -> Unit,
    onFireChanged: (Boolean) -> Unit,
    onAdsChanged: (Boolean) -> Unit,
    onReload: () -> Unit,
    onInspect: () -> Unit,
    onJump: () -> Unit,
    onToggleCrouch: () -> Unit,
    onThrowGrenade: () -> Unit,
    onActivateUav: () -> Unit,
    onActivatePower: () -> Unit,
    onSwitchSlot: (WeaponSlot) -> Unit,
    onOpenBuyMenu: () -> Unit,
    onOpenScoreboard: () -> Unit,
    onPause: () -> Unit,
    onSlide: () -> Unit = {},
    onUseArmorPlate: () -> Unit = {}
) {
    val crosshairColor = when (crosshairColorIndex) {
        1 -> SpecOpsCyan
        2 -> TacticalAmber
        3 -> EnemyCrimson
        else -> HealthEmerald
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. Full-screen Look Touch Surface (underneath HUD buttons)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var lastPos = down.position
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            val delta = change.position - lastPos
                            lastPos = change.position
                            if (delta != Offset.Zero) {
                                onLookDelta(delta.x, delta.y)
                            }
                        }
                    }
                }
        )

        // 2. Sniper Scope Overlay (AWP ADS)
        if (hud.isScoped && hud.playerAlive) {
            SniperScopeOverlay()
        }

        // 3. Damage Edge Vignette Flash & Active Anime Power Aura (cached brushes for FPS)
        if (hud.activePower != null) {
            val auraBrush = remember(hud.activePower) {
                val auraCol = Color(hud.activePower.colorR, hud.activePower.colorG, hud.activePower.colorB)
                Brush.radialGradient(colors = listOf(Color.Transparent, auraCol.copy(alpha = 0.24f)))
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(auraBrush)
            )
        }
        if (hud.damageFlashAlpha > 0.01f) {
            val damageBrush = remember {
                Brush.radialGradient(colors = listOf(Color.Transparent, EnemyCrimson.copy(alpha = 0.55f)))
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(damageBrush, alpha = hud.damageFlashAlpha)
            )
        }

        // 4. Center Crosshair & Hitmarker
        if (hud.playerAlive && !hud.isScoped) {
            DynamicCrosshair(
                spread = hud.crosshairSpread,
                aimingAtEnemy = hud.aimingAtEnemy,
                color = if (hud.aimingAtEnemy) EnemyCrimson else crosshairColor,
                hitmarkerAlpha = hud.hitmarkerAlpha,
                hitmarkerHeadshot = hud.hitmarkerHeadshot,
                modifier = Modifier.align(Alignment.Center)
            )
        } else if (hud.hitmarkerAlpha > 0.01f) {
            HitmarkerOnly(
                alpha = hud.hitmarkerAlpha,
                isHeadshot = hud.hitmarkerHeadshot,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        // Hit damage indicator & Blood Strike Callouts (Escudo Roto / Doble Baja / Frenesi)
        if (hud.hitmarkerAlpha > 0.1f && hud.lastDamageDealt > 0) {
            Text(
                text = if (hud.hitmarkerHeadshot) "-${hud.lastDamageDealt} HEADSHOT" else "-${hud.lastDamageDealt}",
                style = MaterialTheme.typography.labelMedium,
                color = if (hud.hitmarkerHeadshot) CashGold else Color.White,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = 58.dp)
            )
        }
        if (hud.combatCalloutText != null) {
            Surface(
                color = ObsidianNight.copy(alpha = 0.84f),
                border = BorderStroke(1.5.dp, if (hud.combatCalloutText.contains("ESCUDO")) ArmorSky else StrikeOrange),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = 112.dp)
                    .testTag("combat_callout_badge")
            ) {
                Text(
                    text = hud.combatCalloutText,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (hud.combatCalloutText.contains("ESCUDO")) ArmorSky else CashGold,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
        }

        // 4b. Anime Special Ability Cut-In & Pre-Rendered VFX
        PowerCinematicOverlay(
            cinematic = hud.activeCinematic,
            modifier = Modifier.align(Alignment.Center)
        )

        // 5. Safe-area HUD Layer
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            val isLandscape = maxWidth > maxHeight
            // TOP BAR: Minimap (Left) | Match Score & Timer (Center) | KillFeed + Utility (Right)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                // Minimap + FPS
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    TacticalMinimap(hud = hud)
                    if (showFps) {
                        Spacer(Modifier.height(4.dp))
                        val fpsColor = when {
                            hud.fps >= 45 -> HealthEmerald
                            hud.fps >= 28 -> TacticalAmber
                            else -> EnemyCrimson
                        }
                        Surface(
                            color = ObsidianNight.copy(alpha = 0.80f),
                            border = BorderStroke(1.dp, fpsColor.copy(alpha = 0.65f)),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.testTag("fps_meter_badge")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = "${hud.fps} FPS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = fpsColor,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${hud.frameTimeMs.toInt()}ms",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }

                // Score & Timer Header + Domination Zones / Battle Royale Storm Pill
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    MatchScoreHeader(hud = hud)
                    if (hud.activeMode.isBattleRoyale && hud.stormRadius > 0f) {
                        Spacer(Modifier.height(4.dp))
                        val playerDist = hypot(hud.playerPosX - hud.stormCenterX, hud.playerPosZ - hud.stormCenterZ)
                        val outsideZone = playerDist > hud.stormRadius
                        val zoneColor = if (outsideZone) EnemyCrimson else SpecOpsCyan
                        Surface(
                            color = ObsidianNight.copy(alpha = 0.82f),
                            border = BorderStroke(1.2.dp, zoneColor),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = if (outsideZone) {
                                    "FUERA DE ZONA (${hud.brAliveCount}/${hud.brTotalCount} VIVOS)"
                                } else {
                                    "VIVOS: ${hud.brAliveCount}/${hud.brTotalCount} • ZONA: ${hud.stormRadius.toInt()}m"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = zoneColor,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    } else if (hud.dominationZones.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            hud.dominationZones.forEach { z ->
                                val zCol = when (z.ownerTeam) {
                                    1 -> SpecOpsCyan
                                    -1 -> EnemyCrimson
                                    else -> TacticalAmber
                                }
                                Surface(
                                    color = ObsidianNight.copy(alpha = 0.78f),
                                    border = BorderStroke(1.2.dp, zCol),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "ZONA ${z.label}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = zCol,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Top Right: Buttons + Kill Feed
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (hud.activeMode == GameMode.TACTICAL_ROUNDS || hud.buyPhaseSeconds > 0) {
                            IconButton(
                                onClick = onOpenBuyMenu,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(CashGold.copy(alpha = 0.22f))
                                    .border(1.dp, CashGold, RoundedCornerShape(10.dp))
                                    .testTag("hud_buy_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ShoppingCart,
                                    contentDescription = stringResource(R.string.cd_buy_menu),
                                    tint = CashGold
                                )
                            }
                        }

                        IconButton(
                            onClick = onOpenScoreboard,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(ObsidianNight.copy(alpha = 0.68f))
                                .border(1.dp, GunmetalBorder, RoundedCornerShape(10.dp))
                                .testTag("hud_scoreboard_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.FormatListNumbered,
                                contentDescription = stringResource(R.string.cd_scoreboard),
                                tint = Color.White
                            )
                        }

                        IconButton(
                            onClick = onPause,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(ObsidianNight.copy(alpha = 0.68f))
                                .border(1.dp, GunmetalBorder, RoundedCornerShape(10.dp))
                                .testTag("hud_pause_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Pause,
                                contentDescription = stringResource(R.string.cd_pause),
                                tint = Color.White
                            )
                        }
                    }

                    // Kill Feed
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        hud.killFeed.take(3).forEach { entry ->
                            Surface(
                                color = ObsidianNight.copy(alpha = 0.72f),
                                shape = RoundedCornerShape(5.dp),
                                border = BorderStroke(0.5.dp, GunmetalBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = entry.killerName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (entry.killerIsAlly) SpecOpsCyan else EnemyCrimson,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = if (entry.isHeadshot) "[HS ${entry.weaponShortName}]" else "[${entry.weaponShortName}]",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (entry.isHeadshot) CashGold else TextSecondary
                                    )
                                    Text(
                                        text = entry.victimName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (entry.victimIsAlly) SpecOpsCyan else EnemyCrimson,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Round / Respawn Center Banner
            if (!hud.playerAlive && !hud.matchEnded) {
                Surface(
                    color = ObsidianNight.copy(alpha = 0.84f),
                    border = BorderStroke(1.5.dp, EnemyCrimson),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(top = 110.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "ELIMINADO",
                            style = MaterialTheme.typography.titleLarge,
                            color = EnemyCrimson
                        )
                        val msg = if (hud.activeMode == GameMode.TACTICAL_ROUNDS) {
                            "Esperando fin de ronda…"
                        } else {
                            "Reapareciendo en ${String.format("%.1f", hud.respawnSeconds.coerceAtLeast(0f))}s"
                        }
                        Text(text = msg, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                    }
                }
            } else if (hud.roundBannerText != null) {
                Surface(
                    color = ObsidianNight.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, TacticalAmber),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 66.dp)
                ) {
                    Text(
                        text = hud.roundBannerText,
                        style = MaterialTheme.typography.labelLarge,
                        color = TacticalAmber,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }

            // Reload Progress Banner
            if (hud.isReloading) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(top = 82.dp)
                        .width(140.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.hud_reloading),
                        style = MaterialTheme.typography.labelSmall,
                        color = TacticalAmber
                    )
                    Spacer(Modifier.height(3.dp))
                    LinearProgressIndicator(
                        progress = { hud.reloadProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = TacticalAmber,
                        trackColor = ObsidianNight.copy(alpha = 0.7f)
                    )
                }
            } else if (hud.isInspecting) {
                Surface(
                    color = ObsidianNight.copy(alpha = 0.74f),
                    border = BorderStroke(1.dp, SpecOpsCyan.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(top = 86.dp)
                ) {
                    Text(
                        text = "INSPECCIONANDO ARMA",
                        style = MaterialTheme.typography.labelSmall,
                        color = SpecOpsCyan,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // BOTTOM HUD & CONTROLS
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
            ) {
                // Left Side: Virtual Joystick + Blood Strike Armor Plate + Health/Armor Bar
                if (isLandscape) {
                    Row(
                        modifier = Modifier.align(Alignment.BottomStart),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        VirtualJoystick(
                            onMove = onMoveJoystick,
                            modifier = Modifier.testTag("virtual_joystick")
                        )
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            horizontalAlignment = Alignment.Start
                        ) {
                            ArmorPlateActionPill(
                                hud = hud,
                                onUseArmorPlate = onUseArmorPlate
                            )
                            HealthArmorBar(hud = hud)
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.align(Alignment.BottomStart),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.Start
                    ) {
                        VirtualJoystick(
                            onMove = onMoveJoystick,
                            modifier = Modifier.testTag("virtual_joystick")
                        )
                        ArmorPlateActionPill(
                            hud = hud,
                            onUseArmorPlate = onUseArmorPlate
                        )
                        HealthArmorBar(hud = hud)
                    }
                }

                // Bottom-Center: Anime Power Button + Scorestreak UAV + Weapon Slot Switcher
                Column(
                    modifier = Modifier.align(Alignment.BottomCenter),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (hud.activePower != null) {
                        val p = hud.activePower
                        val pCol = Color(p.colorR, p.colorG, p.colorB)
                        Surface(
                            color = ObsidianNight.copy(alpha = 0.84f),
                            border = BorderStroke(1.5.dp, pCol),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                                    .width(156.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "${p.title.uppercase()} • ${String.format("%.1f", hud.activePowerSeconds)}s",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = pCol,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                                Spacer(Modifier.height(2.dp))
                                LinearProgressIndicator(
                                    progress = { hud.activePowerProgress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(2.dp)),
                                    color = pCol,
                                    trackColor = GunmetalSurface
                                )
                            }
                        }
                    }

                    if (hud.readyPower != null && hud.playerAlive) {
                        val p = hud.readyPower
                        val pCol = Color(p.colorR, p.colorG, p.colorB)
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onActivatePower() }
                                .testTag("anime_power_button"),
                            color = pCol.copy(alpha = 0.28f),
                            border = BorderStroke(1.5.dp, pCol),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = p.title,
                                    tint = pCol,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text(
                                        text = "PODER: ${p.title.uppercase()}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${p.animeOrigin} • ${p.shortAction}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        color = pCol
                                    )
                                }
                            }
                        }
                    }

                    if (hud.uavReady || hud.uavActiveSeconds > 0) {
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(enabled = hud.uavReady) { onActivateUav() }
                                .testTag("uav_button"),
                            color = if (hud.uavReady) SpecOpsCyan.copy(alpha = 0.25f) else GunmetalSurface.copy(alpha = 0.75f),
                            border = BorderStroke(1.dp, SpecOpsCyan),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(Icons.Default.Radar, contentDescription = stringResource(R.string.cd_uav), tint = SpecOpsCyan, modifier = Modifier.size(16.dp))
                                Text(
                                    text = if (hud.uavReady) stringResource(R.string.hud_uav_ready) else "${stringResource(R.string.hud_uav_active)} ${hud.uavActiveSeconds}s",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SpecOpsCyan
                                )
                            }
                        }
                    }

                    WeaponSwitcherBar(
                        hud = hud,
                        onSwitchSlot = onSwitchSlot
                    )
                }

                // Right Side: Action Cluster (Grenade, Jump, Crouch, Reload, ADS, Fire) + Ammo
                Column(
                    modifier = Modifier.align(Alignment.BottomEnd),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Upper utility row: Inspect, Grenade, Tactical Slide, Crouch, Jump
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TacticalRoundButton(
                            label = "INSP.",
                            active = hud.isInspecting,
                            accent = SpecOpsCyan,
                            sizeDp = 48,
                            testTag = "inspect_button",
                            onClick = onInspect
                        ) {
                            Icon(
                                imageVector = Icons.Default.Visibility,
                                contentDescription = stringResource(R.string.cd_inspect),
                                tint = if (hud.isInspecting) SpecOpsCyan else Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        TacticalRoundButton(
                            label = "G:${hud.grenadesLeft}",
                            active = false,
                            accent = TacticalAmber,
                            sizeDp = 48,
                            testTag = "grenade_button",
                            onClick = onThrowGrenade
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocalFireDepartment,
                                contentDescription = stringResource(R.string.cd_grenade),
                                tint = TacticalAmber,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        TacticalRoundButton(
                            label = if (hud.isSliding) "SLIDE" else "DESLIZ.",
                            active = hud.isSliding || hud.slideCooldownFraction <= 0.01f,
                            accent = if (hud.isSliding) StrikeOrange else SpecOpsCyan,
                            sizeDp = 48,
                            testTag = "slide_button",
                            onClick = onSlide
                        ) {
                            Text(
                                text = "↘",
                                style = MaterialTheme.typography.titleLarge,
                                color = when {
                                    hud.isSliding -> StrikeOrange
                                    hud.slideCooldownFraction > 0.05f -> TextSecondary
                                    else -> SpecOpsCyan
                                }
                            )
                        }

                        TacticalRoundButton(
                            label = if (hud.isCrouching) "BAJO" else "AGAC",
                            active = hud.isCrouching,
                            accent = SpecOpsCyan,
                            sizeDp = 48,
                            testTag = "crouch_button",
                            onClick = onToggleCrouch
                        ) {
                            Text(
                                text = if (hud.isCrouching) "▲" else "▼",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (hud.isCrouching) SpecOpsCyan else Color.White
                            )
                        }

                        TacticalRoundButton(
                            label = "SALTAR",
                            active = false,
                            accent = Color.White,
                            sizeDp = 50,
                            testTag = "jump_button",
                            onClick = onJump
                        ) {
                            Text(
                                text = "↑",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                        }
                    }

                    // Main combat row: Reload, ADS, Big Fire Button
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Reload
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(ObsidianNight.copy(alpha = 0.7f))
                                .border(1.2.dp, GunmetalBorder, CircleShape)
                                .clickable { onReload() }
                                .testTag("reload_button")
                        ) {
                            if (hud.isReloading) {
                                CircularProgressIndicator(
                                    progress = { hud.reloadProgress },
                                    modifier = Modifier.size(44.dp),
                                    color = TacticalAmber,
                                    strokeWidth = 3.dp
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = stringResource(R.string.cd_reload),
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        // ADS / Scope toggle
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(
                                    if (hud.isAds) SpecOpsCyan.copy(alpha = 0.35f) else ObsidianNight.copy(alpha = 0.72f)
                                )
                                .border(
                                    width = 1.5.dp,
                                    color = if (hud.isAds) SpecOpsCyan else GunmetalBorder,
                                    shape = CircleShape
                                )
                                .clickable { onAdsChanged(!hud.isAds) }
                                .testTag("ads_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.CenterFocusStrong,
                                contentDescription = stringResource(R.string.cd_ads),
                                tint = if (hud.isAds) SpecOpsCyan else Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }

                        // Big Fire + Drag-to-Aim Button (CODM / Blood Strike style!)
                        FireAndAimButton(
                            onFireChanged = onFireChanged,
                            onLookDelta = onLookDelta,
                            modifier = Modifier.testTag("fire_button")
                        )
                    }

                    // Ammo Counter
                    Surface(
                        color = ObsidianNight.copy(alpha = 0.75f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, GunmetalBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val currentWeapon = when (hud.activeSlot) {
                                WeaponSlot.PRIMARY -> hud.primaryWeapon
                                WeaponSlot.SECONDARY -> hud.secondaryWeapon
                                WeaponSlot.MELEE -> hud.meleeWeapon
                            }
                            Text(
                                text = currentWeapon.shortName,
                                style = MaterialTheme.typography.labelMedium,
                                color = StrikeOrange
                            )
                            Text(
                                text = if (hud.activeSlot == WeaponSlot.MELEE) "∞" else "${hud.ammoInMag} / ${hud.reserveAmmo}",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (hud.ammoInMag <= 5 && hud.activeSlot != WeaponSlot.MELEE) EnemyCrimson else Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FireAndAimButton(
    onFireChanged: (Boolean) -> Unit,
    onLookDelta: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var pressed by remember { mutableStateOf(false) }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(76.dp)
            .clip(CircleShape)
            .background(
                if (pressed) StrikeOrange.copy(alpha = 0.9f) else StrikeOrange.copy(alpha = 0.68f)
            )
            .border(2.dp, Color.White.copy(alpha = 0.85f), CircleShape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    pressed = true
                    onFireChanged(true)
                    var lastPos = down.position
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            val delta = change.position - lastPos
                            lastPos = change.position
                            if (delta != Offset.Zero) {
                                onLookDelta(delta.x, delta.y)
                            }
                        }
                    } finally {
                        pressed = false
                        onFireChanged(false)
                    }
                }
            }
    ) {
        Text(
            text = "FUEGO",
            style = MaterialTheme.typography.labelLarge,
            color = Color.White,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun VirtualJoystick(
    onMove: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    val radiusPx = 115f

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(116.dp)
            .clip(CircleShape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val center = Offset(size.width / 2f, size.height / 2f)
                    fun updateKnob(pos: Offset) {
                        val diff = pos - center
                        val dist = hypot(diff.x, diff.y)
                        val clamped = if (dist > radiusPx) diff * (radiusPx / dist) else diff
                        knobOffset = clamped
                        // Forward is -Y on screen -> moveY positive
                        onMove(
                            (clamped.x / radiusPx).coerceIn(-1f, 1f),
                            (-clamped.y / radiusPx).coerceIn(-1f, 1f)
                        )
                    }
                    updateKnob(down.position)
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            updateKnob(change.position)
                        }
                    } finally {
                        knobOffset = Offset.Zero
                        onMove(0f, 0f)
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val r = size.minDimension * 0.45f
            drawCircle(
                color = ObsidianNight.copy(alpha = 0.55f),
                radius = r,
                center = c
            )
            drawCircle(
                color = GunmetalBorder.copy(alpha = 0.85f),
                radius = r,
                center = c,
                style = Stroke(width = 3f)
            )
            drawCircle(
                color = StrikeOrange.copy(alpha = 0.88f),
                radius = r * 0.38f,
                center = c + knobOffset * 0.52f
            )
        }
    }
}

@Composable
private fun TacticalMinimap(hud: HudState) {
    val mapData = remember(hud.activeMapId) { MapLibrary.getMap(hud.activeMapId) }
    Box(
        modifier = Modifier
            .size(96.dp)
            .clip(CircleShape)
            .background(ObsidianNight.copy(alpha = 0.78f))
            .border(1.5.dp, SpecOpsCyan.copy(alpha = 0.7f), CircleShape)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val scale = size.minDimension / 46f
            val rotDeg = Math.toDegrees(hud.playerYawRad.toDouble()).toFloat() + 180f

            // World walls rotated relative to player heading (player forward = UP on radar)
            rotate(degrees = rotDeg, pivot = c) {
                for (b in mapData.boxes) {
                    val rx = (b.minX - hud.playerPosX) * scale
                    val rz = (b.minZ - hud.playerPosZ) * scale
                    val rw = b.sizeX * scale
                    val rh = b.sizeZ * scale
                    drawRect(
                        color = GunmetalBorder.copy(alpha = 0.85f),
                        topLeft = Offset(c.x + rx, c.y + rz),
                        size = Size(rw, rh)
                    )
                }
            }

            // Blips projected directly onto player-local forward/right axes
            val sinY = sin(hud.playerYawRad)
            val cosY = cos(hud.playerYawRad)
            val maxR = size.minDimension * 0.44f
            for (blip in hud.minimapBlips) {
                if (!blip.isAlive || !blip.isRevealed) continue
                val dx = blip.x - hud.playerPosX
                val dz = blip.z - hud.playerPosZ
                val rightDot = (dx * (-cosY) + dz * sinY) * scale
                val forwardDot = (dx * sinY + dz * cosY) * scale
                val dist = hypot(rightDot, forwardDot)
                val clampFactor = if (dist > maxR) maxR / dist else 1f
                drawCircle(
                    color = if (blip.isAlly) AllyBlue else EnemyCrimson,
                    radius = 4.5f,
                    center = Offset(c.x + rightDot * clampFactor, c.y - forwardDot * clampFactor)
                )
            }

            // Anime Power Orbs on Radar (always visible so players can run to grab powers!)
            for (orb in hud.powerOrbBlips) {
                val dx = orb.x - hud.playerPosX
                val dz = orb.z - hud.playerPosZ
                val rightDot = (dx * (-cosY) + dz * sinY) * scale
                val forwardDot = (dx * sinY + dz * cosY) * scale
                val dist = hypot(rightDot, forwardDot)
                val clampFactor = if (dist > maxR) maxR / dist else 1f
                val orbColor = Color(orb.power.colorR, orb.power.colorG, orb.power.colorB)
                val pos = Offset(c.x + rightDot * clampFactor, c.y - forwardDot * clampFactor)
                drawCircle(color = Color.White, radius = 5.5f, center = pos)
                drawCircle(color = orbColor, radius = 4.0f, center = pos)
            }

            // Battle Royale Storm Safe-Zone Circle on Minimap
            if (hud.activeMode.isBattleRoyale && hud.stormRadius > 0f) {
                val dx = hud.stormCenterX - hud.playerPosX
                val dz = hud.stormCenterZ - hud.playerPosZ
                val rightDot = (dx * (-cosY) + dz * sinY) * scale
                val forwardDot = (dx * sinY + dz * cosY) * scale
                drawCircle(
                    color = Color(0xFFA855F7).copy(alpha = 0.88f),
                    radius = hud.stormRadius * scale,
                    center = Offset(c.x + rightDot, c.y - forwardDot),
                    style = Stroke(width = 3f)
                )
            }

            // Player FOV cone pointing UP
            val conePath = Path().apply {
                moveTo(c.x, c.y)
                lineTo(c.x - 16f, c.y - 34f)
                lineTo(c.x + 16f, c.y - 34f)
                close()
            }
            drawPath(conePath, color = SpecOpsCyan.copy(alpha = 0.18f))

            // Player dot
            drawCircle(color = Color.White, radius = 4.5f, center = c)
        }
    }
}

@Composable
private fun MatchScoreHeader(hud: HudState) {
    val mins = hud.timeRemainingSec / 60
    val secs = hud.timeRemainingSec % 60
    val timeText = String.format("%02d:%02d", mins, secs)

    Surface(
        color = ObsidianNight.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, GunmetalBorder),
        shape = RoundedCornerShape(10.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = when {
                        hud.activeMode.isBattleRoyale -> "VIVOS"
                        hud.activeMode == GameMode.FREE_FOR_ALL -> "TÚ"
                        hud.activeMode == GameMode.GUN_GAME -> "NIVEL"
                        hud.activeMode == GameMode.ZOMBIE_HORDE -> "OLEADA"
                        else -> "ALIADOS"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = SpecOpsCyan
                )
                Text(
                    text = when {
                        hud.activeMode.isBattleRoyale -> "${hud.brAliveCount}"
                        hud.activeMode == GameMode.GUN_GAME -> "${hud.gunGameTier}"
                        hud.activeMode == GameMode.ZOMBIE_HORDE -> "${hud.roundNumber}"
                        else -> hud.allyScore.toString()
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val centerLabel = when {
                    hud.activeMode.isBattleRoyale -> if (hud.activeMode == GameMode.BATTLE_ROYALE_SQUADS) "BR EQUIPO" else "BATTLE ROYALE"
                    hud.activeMode == GameMode.TACTICAL_ROUNDS -> "RONDA ${hud.roundNumber}"
                    hud.activeMode == GameMode.ZOMBIE_HORDE -> "META ${hud.activeMode.targetScore} OLEADAS"
                    else -> "META ${hud.activeMode.targetScore}"
                }
                Text(
                    text = centerLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (hud.activeMode == GameMode.TACTICAL_ROUNDS || hud.activeMode.isBattleRoyale) TacticalAmber else TextSecondary
                )
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = when {
                        hud.activeMode.isBattleRoyale -> "BAJAS"
                        hud.activeMode == GameMode.FREE_FOR_ALL || hud.activeMode == GameMode.GUN_GAME -> "LÍDER"
                        hud.activeMode == GameMode.ZOMBIE_HORDE -> "BAJAS"
                        else -> "RIVALES"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = EnemyCrimson
                )
                Text(
                    text = if (hud.activeMode == GameMode.ZOMBIE_HORDE || hud.activeMode.isBattleRoyale) {
                        hud.playerKills.toString()
                    } else {
                        hud.enemyScore.toString()
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun ArmorPlateActionPill(
    hud: HudState,
    onUseArmorPlate: () -> Unit
) {
    val canPlate = hud.armorPlates > 0 && hud.armor < 100 && !hud.isPlatingArmor
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            color = when {
                hud.isPlatingArmor -> ArmorSky.copy(alpha = 0.34f)
                canPlate -> ObsidianNight.copy(alpha = 0.84f)
                else -> ObsidianNight.copy(alpha = 0.56f)
            },
            border = BorderStroke(1.2.dp, if (canPlate || hud.isPlatingArmor) ArmorSky else GunmetalBorder),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .height(48.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable(enabled = canPlate) { onUseArmorPlate() }
                .testTag("armor_plate_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(24.dp)) {
                    if (hud.isPlatingArmor) {
                        CircularProgressIndicator(
                            progress = { hud.plateProgress },
                            modifier = Modifier.size(22.dp),
                            color = ArmorSky,
                            strokeWidth = 2.5.dp
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = "Usar placa de blindaje",
                        tint = if (hud.armorPlates > 0) ArmorSky else TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = if (hud.isPlatingArmor) "PONIENDO…" else "PLACA x${hud.armorPlates}",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (canPlate || hud.isPlatingArmor) Color.White else TextSecondary,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (hud.bloodFrenzyActive) {
            Surface(
                color = EnemyCrimson.copy(alpha = 0.82f),
                border = BorderStroke(1.dp, StrikeOrange),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.testTag("blood_frenzy_badge")
            ) {
                Text(
                    text = "FRENESÍ",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun HealthArmorBar(hud: HudState) {
    Surface(
        color = ObsidianNight.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, GunmetalBorder),
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .width(138.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "HP ${hud.health}",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (hud.health <= 30) EnemyCrimson else HealthEmerald
                )
                Text(
                    text = "$${hud.cash}",
                    style = MaterialTheme.typography.labelMedium,
                    color = CashGold
                )
            }
            LinearProgressIndicator(
                progress = { (hud.health / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = if (hud.health <= 30) EnemyCrimson else HealthEmerald,
                trackColor = GunmetalSurface
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Default.Shield, contentDescription = null, tint = ArmorSky, modifier = Modifier.size(12.dp))
                LinearProgressIndicator(
                    progress = { (hud.armor / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = ArmorSky,
                    trackColor = GunmetalSurface
                )
                Text(text = "${hud.armor}", style = MaterialTheme.typography.labelSmall, color = ArmorSky)
            }
        }
    }
}

@Composable
private fun WeaponSwitcherBar(
    hud: HudState,
    onSwitchSlot: (WeaponSlot) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        listOf(
            WeaponSlot.PRIMARY to hud.primaryWeapon.shortName,
            WeaponSlot.SECONDARY to hud.secondaryWeapon.shortName,
            WeaponSlot.MELEE to "CUCHILLO"
        ).forEach { (slot, label) ->
            val active = hud.activeSlot == slot
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onSwitchSlot(slot) }
                    .testTag("slot_${slot.name.lowercase()}"),
                color = if (active) StrikeOrange.copy(alpha = 0.85f) else ObsidianNight.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, if (active) Color.White else GunmetalBorder),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)
                )
            }
        }
    }
}

@Composable
private fun TacticalRoundButton(
    label: String,
    active: Boolean,
    accent: Color,
    sizeDp: Int,
    testTag: String,
    onClick: () -> Unit,
    icon: @Composable () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(CircleShape)
                .background(if (active) accent.copy(alpha = 0.35f) else ObsidianNight.copy(alpha = 0.72f))
                .border(1.2.dp, if (active) accent else GunmetalBorder, CircleShape)
                .clickable { onClick() }
                .testTag(testTag)
        ) {
            icon()
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = TextSecondary
        )
    }
}

@Composable
private fun DynamicCrosshair(
    spread: Float,
    aimingAtEnemy: Boolean,
    color: Color,
    hitmarkerAlpha: Float,
    hitmarkerHeadshot: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(90.dp)) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val gap = (10f + spread * 260f).coerceIn(8f, 32f)
        val armLen = if (aimingAtEnemy) 13f else 10f

        drawCircle(color = color, radius = 2.5f, center = c)
        drawLine(color, Offset(c.x - gap - armLen, c.y), Offset(c.x - gap, c.y), strokeWidth = 3f, cap = StrokeCap.Round)
        drawLine(color, Offset(c.x + gap, c.y), Offset(c.x + gap + armLen, c.y), strokeWidth = 3f, cap = StrokeCap.Round)
        drawLine(color, Offset(c.x, c.y - gap - armLen), Offset(c.x, c.y - gap), strokeWidth = 3f, cap = StrokeCap.Round)
        drawLine(color, Offset(c.x, c.y + gap), Offset(c.x, c.y + gap + armLen), strokeWidth = 3f, cap = StrokeCap.Round)

        if (hitmarkerAlpha > 0.01f) {
            val hmCol = (if (hitmarkerHeadshot) CashGold else Color.White).copy(alpha = hitmarkerAlpha)
            val d1 = 7f
            val d2 = 17f
            drawLine(hmCol, Offset(c.x - d2, c.y - d2), Offset(c.x - d1, c.y - d1), strokeWidth = 3.2f)
            drawLine(hmCol, Offset(c.x + d1, c.y - d1), Offset(c.x + d2, c.y - d2), strokeWidth = 3.2f)
            drawLine(hmCol, Offset(c.x - d2, c.y + d2), Offset(c.x - d1, c.y + d1), strokeWidth = 3.2f)
            drawLine(hmCol, Offset(c.x + d1, c.y + d1), Offset(c.x + d2, c.y + d2), strokeWidth = 3.2f)
        }
    }
}

@Composable
private fun HitmarkerOnly(
    alpha: Float,
    isHeadshot: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(64.dp)) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val hmCol = (if (isHeadshot) CashGold else Color.White).copy(alpha = alpha)
        val d1 = 7f
        val d2 = 18f
        drawLine(hmCol, Offset(c.x - d2, c.y - d2), Offset(c.x - d1, c.y - d1), strokeWidth = 3.5f)
        drawLine(hmCol, Offset(c.x + d1, c.y - d1), Offset(c.x + d2, c.y - d2), strokeWidth = 3.5f)
        drawLine(hmCol, Offset(c.x - d2, c.y + d2), Offset(c.x - d1, c.y + d1), strokeWidth = 3.5f)
        drawLine(hmCol, Offset(c.x + d1, c.y + d1), Offset(c.x + d2, c.y + d2), strokeWidth = 3.5f)
    }
}

@Composable
private fun SniperScopeOverlay() {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val scopeRadius = size.minDimension * 0.42f

        // Black mask outside circular lens using huge stroke
        drawCircle(
            color = Color.Black,
            radius = scopeRadius + size.maxDimension * 0.6f,
            center = c,
            style = Stroke(width = size.maxDimension * 1.2f)
        )
        drawCircle(
            color = Color(0xFF1F2937),
            radius = scopeRadius,
            center = c,
            style = Stroke(width = 6f)
        )
        // Crosshairs inside lens
        drawLine(Color.Black, Offset(c.x - scopeRadius, c.y), Offset(c.x + scopeRadius, c.y), strokeWidth = 2.5f)
        drawLine(Color.Black, Offset(c.x, c.y - scopeRadius), Offset(c.x, c.y + scopeRadius), strokeWidth = 2.5f)
        // Red center dot
        drawCircle(color = EnemyCrimson, radius = 4f, center = c)
        // Mil-dots
        for (i in 1..3) {
            val offset = i * (scopeRadius * 0.22f)
            drawCircle(Color.Black, radius = 3f, center = Offset(c.x + offset, c.y))
            drawCircle(Color.Black, radius = 3f, center = Offset(c.x - offset, c.y))
            drawCircle(Color.Black, radius = 3f, center = Offset(c.x, c.y + offset))
            drawCircle(Color.Black, radius = 3f, center = Offset(c.x, c.y - offset))
        }
    }
}
