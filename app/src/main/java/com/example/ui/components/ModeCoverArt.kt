package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.game.model.GameMode
import com.example.ui.theme.CashGold
import com.example.ui.theme.EnemyCrimson
import com.example.ui.theme.HealthEmerald
import com.example.ui.theme.LobbyCardPurple
import com.example.ui.theme.SpecOpsCyan
import com.example.ui.theme.StrikeOrange
import com.example.ui.theme.TacticalAmber

data class ModeCoverVisual(
    @DrawableRes val coverResId: Int,
    val primaryAccent: Color,
    val secondaryAccent: Color,
    val playerLabel: String
)

fun GameMode.coverVisual(): ModeCoverVisual = when (this) {
    GameMode.BATTLE_ROYALE_ONLINE -> ModeCoverVisual(
        coverResId = R.drawable.img_mode_battle_royale_1796445111602,
        primaryAccent = SpecOpsCyan,
        secondaryAccent = StrikeOrange,
        playerLabel = "EN LÍNEA • 16"
    )
    GameMode.BATTLE_ROYALE_SOLO -> ModeCoverVisual(
        coverResId = R.drawable.img_mode_solo_1796445111875,
        primaryAccent = CashGold,
        secondaryAccent = EnemyCrimson,
        playerLabel = "SOLO • 16"
    )
    GameMode.BATTLE_ROYALE_SQUADS -> ModeCoverVisual(
        coverResId = R.drawable.img_mode_squads_1796445111346,
        primaryAccent = LobbyCardPurple,
        secondaryAccent = SpecOpsCyan,
        playerLabel = "EQUIPO • 4v4"
    )
    GameMode.ONLINE_MULTIPLAYER -> ModeCoverVisual(
        coverResId = R.drawable.img_mode_battle_royale_1796445111602,
        primaryAccent = SpecOpsCyan,
        secondaryAccent = HealthEmerald,
        playerLabel = "EN VIVO • 5v5"
    )
    GameMode.LOCAL_WIFI_MULTIPLAYER -> ModeCoverVisual(
        coverResId = R.drawable.img_mode_local_wifi_1796445111778,
        primaryAccent = HealthEmerald,
        secondaryAccent = SpecOpsCyan,
        playerLabel = "WI-FI LOCAL"
    )
    GameMode.TEAM_DEATHMATCH -> ModeCoverVisual(
        coverResId = R.drawable.img_mode_squads_1796445111346,
        primaryAccent = StrikeOrange,
        secondaryAccent = CashGold,
        playerLabel = "OFFLINE • 5v5"
    )
    GameMode.TACTICAL_ROUNDS -> ModeCoverVisual(
        coverResId = R.drawable.img_lobby_hero_1796434304459,
        primaryAccent = TacticalAmber,
        secondaryAccent = SpecOpsCyan,
        playerLabel = "RONDAS CS • 5v5"
    )
    GameMode.FREE_FOR_ALL -> ModeCoverVisual(
        coverResId = R.drawable.img_mode_solo_1796445111875,
        primaryAccent = EnemyCrimson,
        secondaryAccent = TacticalAmber,
        playerLabel = "SOLO • 8"
    )
    GameMode.GUN_GAME -> ModeCoverVisual(
        coverResId = R.drawable.img_lobby_hero_1796434304459,
        primaryAccent = CashGold,
        secondaryAccent = LobbyCardPurple,
        playerLabel = "SOLO • 11 NIV"
    )
    GameMode.DOMINATION -> ModeCoverVisual(
        coverResId = R.drawable.img_mode_squads_1796445111346,
        primaryAccent = SpecOpsCyan,
        secondaryAccent = StrikeOrange,
        playerLabel = "ZONAS • 5v5"
    )
    GameMode.ZOMBIE_HORDE -> ModeCoverVisual(
        coverResId = R.drawable.img_mode_local_wifi_1796445111778,
        primaryAccent = EnemyCrimson,
        secondaryAccent = HealthEmerald,
        playerLabel = "HORDA • CO-OP"
    )
    GameMode.SNIPER_DUEL -> ModeCoverVisual(
        coverResId = R.drawable.img_mode_solo_1796445111875,
        primaryAccent = SpecOpsCyan,
        secondaryAccent = TacticalAmber,
        playerLabel = "SNIPER • 5v5"
    )
}
