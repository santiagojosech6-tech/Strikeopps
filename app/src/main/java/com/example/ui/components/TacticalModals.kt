package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.model.HudState
import com.example.game.model.WeaponCatalog
import com.example.game.model.WeaponId
import com.example.game.model.WeaponSlot
import com.example.ui.theme.ArmorSky
import com.example.ui.theme.CashGold
import com.example.ui.theme.EnemyCrimson
import com.example.ui.theme.GunmetalBorder
import com.example.ui.theme.GunmetalElevated
import com.example.ui.theme.GunmetalSurface
import com.example.ui.theme.HealthEmerald
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.SpecOpsCyan
import com.example.ui.theme.StrikeOrange
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TextSecondary

@Composable
fun BuyMenuModal(
    hud: HudState,
    onBuyWeapon: (WeaponId) -> Unit,
    onBuyArmor: () -> Unit,
    onBuyGrenade: () -> Unit,
    onDismiss: () -> Unit
) {
    val purchasables = WeaponCatalog.all.filter { it.slot != WeaponSlot.MELEE && it.cost > 0 }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianNight.copy(alpha = 0.78f))
            .clickable { onDismiss() },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 540.dp)
                .fillMaxWidth(0.92f)
                .heightIn(max = 540.dp)
                .clickable(enabled = false) {},
            color = GunmetalSurface,
            border = BorderStroke(1.5.dp, CashGold),
            shape = MaterialTheme.shapes.large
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
                        text = stringResource(R.string.hud_buy_menu),
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )
                    Text(
                        text = "$${hud.cash}",
                        style = MaterialTheme.typography.titleLarge,
                        color = CashGold
                    )
                }

                // Armor & Grenade quick row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val canBuyArmor = hud.cash >= 650 && hud.armor < 100
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = canBuyArmor) { onBuyArmor() },
                        color = if (canBuyArmor) GunmetalElevated else ObsidianNight,
                        border = BorderStroke(1.dp, if (canBuyArmor) ArmorSky else GunmetalBorder)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("BLINDAJE KEVLAR", style = MaterialTheme.typography.labelMedium, color = ArmorSky)
                            Text("$650 • Actual ${hud.armor}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                    }

                    val canBuyNade = hud.cash >= 300 && hud.grenadesLeft < 2
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = canBuyNade) { onBuyGrenade() },
                        color = if (canBuyNade) GunmetalElevated else ObsidianNight,
                        border = BorderStroke(1.dp, if (canBuyNade) TacticalAmber else GunmetalBorder)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("GRANADA HE", style = MaterialTheme.typography.labelMedium, color = TacticalAmber)
                            Text("$300 • Llevas ${hud.grenadesLeft}/2", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(purchasables, key = { it.id.name }) { weapon ->
                        val affordable = hud.cash >= weapon.cost
                        val equipped = hud.primaryWeapon.id == weapon.id || hud.secondaryWeapon.id == weapon.id
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(enabled = affordable && !equipped) { onBuyWeapon(weapon.id) },
                            color = if (equipped) SpecOpsCyan.copy(alpha = 0.14f) else GunmetalElevated,
                            border = BorderStroke(
                                1.dp,
                                when {
                                    equipped -> SpecOpsCyan
                                    affordable -> GunmetalBorder
                                    else -> ObsidianNight
                                }
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = weapon.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (affordable || equipped) Color.White else TextSecondary
                                    )
                                    Text(
                                        text = "${weapon.categoryLabel} • Daño ${weapon.damage}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                                Text(
                                    text = if (equipped) "EQUIPADA" else "$${weapon.cost}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = when {
                                        equipped -> SpecOpsCyan
                                        affordable -> CashGold
                                        else -> EnemyCrimson
                                    }
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = StrikeOrange)
                ) {
                    Text("CERRAR TIENDA", style = MaterialTheme.typography.labelLarge, color = Color.White)
                }
            }
        }
    }
}

@Composable
fun ScoreboardModal(
    hud: HudState,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianNight.copy(alpha = 0.78f))
            .clickable { onDismiss() },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth(0.92f)
                .heightIn(max = 520.dp)
                .clickable(enabled = false) {},
            color = GunmetalSurface,
            border = BorderStroke(1.5.dp, SpecOpsCyan),
            shape = MaterialTheme.shapes.large
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.hud_scoreboard),
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )
                    Text(
                        text = "${hud.allyScore} - ${hud.enemyScore}",
                        style = MaterialTheme.typography.titleLarge,
                        color = StrikeOrange
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("OPERADOR", style = MaterialTheme.typography.labelSmall, color = TextSecondary, modifier = Modifier.weight(2f))
                    Text("B", style = MaterialTheme.typography.labelSmall, color = TextSecondary, modifier = Modifier.weight(0.5f))
                    Text("M", style = MaterialTheme.typography.labelSmall, color = TextSecondary, modifier = Modifier.weight(0.5f))
                    Text("HS", style = MaterialTheme.typography.labelSmall, color = TextSecondary, modifier = Modifier.weight(0.5f))
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(hud.scoreboard, key = { it.id }) { row ->
                        Surface(
                            color = if (row.isPlayer) SpecOpsCyan.copy(alpha = 0.16f) else GunmetalElevated,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(2f)) {
                                    Text(
                                        text = row.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (row.isAlly) SpecOpsCyan else EnemyCrimson,
                                        fontWeight = if (row.isPlayer) FontWeight.Bold else FontWeight.Normal,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = row.characterName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                                Text("${row.kills}", style = MaterialTheme.typography.labelMedium, color = Color.White, modifier = Modifier.weight(0.5f))
                                Text("${row.deaths}", style = MaterialTheme.typography.labelMedium, color = TextSecondary, modifier = Modifier.weight(0.5f))
                                Text("${row.headshots}", style = MaterialTheme.typography.labelMedium, color = CashGold, modifier = Modifier.weight(0.5f))
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    border = BorderStroke(1.dp, SpecOpsCyan)
                ) {
                    Text("CERRAR", style = MaterialTheme.typography.labelLarge, color = SpecOpsCyan)
                }
            }
        }
    }
}

@Composable
fun PauseModal(
    onResume: () -> Unit,
    onQuit: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianNight.copy(alpha = 0.82f)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 380.dp)
                .fillMaxWidth(0.85f),
            color = GunmetalSurface,
            border = BorderStroke(1.5.dp, StrikeOrange),
            shape = MaterialTheme.shapes.large
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.hud_pause),
                    style = MaterialTheme.typography.headlineLarge,
                    color = Color.White
                )
                Button(
                    onClick = onResume,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("pause_resume_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = StrikeOrange)
                ) {
                    Text(stringResource(R.string.hud_resume), style = MaterialTheme.typography.labelLarge, color = Color.White)
                }
                OutlinedButton(
                    onClick = onQuit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("pause_quit_button"),
                    border = BorderStroke(1.dp, EnemyCrimson)
                ) {
                    Text(stringResource(R.string.hud_quit), style = MaterialTheme.typography.labelLarge, color = EnemyCrimson)
                }
            }
        }
    }
}

@Composable
fun MatchSummaryModal(
    hud: HudState,
    onRematch: () -> Unit,
    onExitToLobby: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianNight.copy(alpha = 0.88f)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth(0.90f),
            color = GunmetalSurface,
            border = BorderStroke(2.dp, if (hud.matchVictory) HealthEmerald else EnemyCrimson),
            shape = MaterialTheme.shapes.large
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = if (hud.matchVictory) "¡VICTORIA!" else "DERROTA",
                    style = MaterialTheme.typography.displayLarge,
                    color = if (hud.matchVictory) HealthEmerald else EnemyCrimson
                )
                Text(
                    text = "${hud.allyScore}  -  ${hud.enemyScore}",
                    style = MaterialTheme.typography.headlineLarge,
                    color = Color.White
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    SummaryStat("BAJAS", "${hud.playerKills}", StrikeOrange)
                    SummaryStat("MUERTES", "${hud.playerDeaths}", TextSecondary)
                    SummaryStat("HEADSHOTS", "${hud.playerHeadshots}", CashGold)
                }

                Spacer(Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onExitToLobby,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("summary_lobby_button"),
                        border = BorderStroke(1.dp, GunmetalBorder)
                    ) {
                        Text(stringResource(R.string.hud_back_lobby), style = MaterialTheme.typography.labelMedium, color = Color.White)
                    }
                    Button(
                        onClick = onRematch,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("summary_rematch_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = StrikeOrange)
                    ) {
                        Text(stringResource(R.string.hud_rematch), style = MaterialTheme.typography.labelMedium, color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        Text(text = value, style = MaterialTheme.typography.headlineMedium, color = color)
    }
}
