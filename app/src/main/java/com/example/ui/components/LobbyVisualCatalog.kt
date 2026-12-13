package com.example.ui.components

import androidx.annotation.DrawableRes
import com.example.R
import com.example.game.model.CharacterId
import com.example.game.model.GameMode
import com.example.game.model.MapId

@DrawableRes
fun CharacterId.lobbySpriteResId(): Int = when (this) {
    CharacterId.CHAVEZ -> R.drawable.char_lobby_chavez
    CharacterId.MADURO -> R.drawable.char_lobby_maduro
    CharacterId.BOLIVAR -> R.drawable.char_lobby_bolivar
    CharacterId.YULIMAR -> R.drawable.char_lobby_yulimar
    CharacterId.GOJO -> R.drawable.char_lobby_gojo
    CharacterId.SUKUNA -> R.drawable.char_lobby_sukuna
    CharacterId.GOLD_SHIP -> R.drawable.char_lobby_gold_ship
    CharacterId.TOKAI_TEIO -> R.drawable.char_lobby_tokai_teio
    CharacterId.MAMBO_UMA -> R.drawable.char_lobby_mambo_uma
    CharacterId.GOKU -> R.drawable.char_lobby_goku
    CharacterId.VEGETA -> R.drawable.char_lobby_vegeta
    CharacterId.NARUTO -> R.drawable.char_lobby_naruto
    CharacterId.LUFFY -> R.drawable.char_lobby_luffy
    CharacterId.RONALDO -> R.drawable.char_lobby_ronaldo
    CharacterId.MESSI -> R.drawable.char_lobby_messi
    CharacterId.GHOST_OPS -> R.drawable.char_lobby_ghost_ops
    CharacterId.VIPER_OPS -> R.drawable.char_lobby_viper_ops
    CharacterId.ETHAN_ZERO -> R.drawable.char_lobby_ethan_zero
}

fun CharacterId.isWaistUpCutout(): Boolean = when (this) {
    CharacterId.CHAVEZ, CharacterId.MADURO, CharacterId.RONALDO, CharacterId.MESSI -> true
    else -> false
}

@DrawableRes
fun MapId.lobbyBackdropResId(): Int = when (this) {
    MapId.GM_CONSTRUCT -> R.drawable.map_bg_gm_construct
    MapId.GM_FLATGRASS -> R.drawable.map_bg_gm_flatgrass
    MapId.GM_BIGCITY -> R.drawable.map_bg_gm_bigcity
    MapId.RP_DOWNTOWN -> R.drawable.map_bg_rp_downtown
    MapId.DUST_ARENA -> R.drawable.map_bg_dust_arena
    MapId.STRIKE_WAREHOUSE -> R.drawable.map_bg_strike_warehouse
    MapId.CARACAS_PLAZA -> R.drawable.map_bg_caracas_plaza
    MapId.SHIBUYA_TORNEO -> R.drawable.map_bg_shibuya_torneo
}

fun GameMode.defaultStageMap(): MapId = when (this) {
    GameMode.BATTLE_ROYALE_ONLINE -> MapId.GM_BIGCITY
    GameMode.BATTLE_ROYALE_SOLO -> MapId.DUST_ARENA
    GameMode.BATTLE_ROYALE_SQUADS -> MapId.RP_DOWNTOWN
    GameMode.ONLINE_MULTIPLAYER -> MapId.CARACAS_PLAZA
    GameMode.LOCAL_WIFI_MULTIPLAYER -> MapId.GM_FLATGRASS
    GameMode.TEAM_DEATHMATCH -> MapId.GM_CONSTRUCT
    GameMode.TACTICAL_ROUNDS -> MapId.STRIKE_WAREHOUSE
    GameMode.FREE_FOR_ALL -> MapId.SHIBUYA_TORNEO
    GameMode.GUN_GAME -> MapId.RP_DOWNTOWN
    GameMode.DOMINATION -> MapId.CARACAS_PLAZA
    GameMode.ZOMBIE_HORDE -> MapId.SHIBUYA_TORNEO
    GameMode.SNIPER_DUEL -> MapId.DUST_ARENA
}
