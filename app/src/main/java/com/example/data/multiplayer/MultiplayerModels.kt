package com.example.data.multiplayer

import androidx.annotation.Keep
import com.example.game.model.CharacterId
import com.example.game.model.GameMode
import com.example.game.model.MapId
import com.example.game.model.WeaponId
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class OperatorProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Operador",
    val selectedCharacter: String = CharacterId.CHAVEZ.name,
    val selectedWeaponSkin: String = "ASIIMOV",
    val totalKills: Long = 0L,
    val matchesWon: Long = 0L,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MatchRoom(
    @DocumentId val id: String = "",
    val hostId: String = "",
    val hostName: String = "Anfitrión",
    val title: String = "Sala Táctica",
    val modeName: String = GameMode.BATTLE_ROYALE_ONLINE.name,
    val mapName: String = MapId.GM_BIGCITY.name,
    val teamMode: String = "SOLO",
    val status: String = "WAITING",
    val maxPlayers: Long = 8L,
    val playerCount: Long = 1L,
    val memberUids: List<String> = emptyList(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun resolvedMode(): GameMode =
        GameMode.entries.firstOrNull { it.name == modeName } ?: GameMode.BATTLE_ROYALE_ONLINE

    fun resolvedMap(): MapId =
        MapId.entries.firstOrNull { it.name == mapName } ?: MapId.GM_BIGCITY
}

@Keep
@IgnoreExtraProperties
data class RoomCombatant(
    @DocumentId val id: String = "",
    val userId: String = "",
    val roomId: String = "",
    val displayName: String = "Soldado",
    val characterId: String = CharacterId.GHOST_OPS.name,
    val weaponId: String = WeaponId.AK47.name,
    val teamSide: Long = 1L,
    val posX: Double = 0.0,
    val posY: Double = 0.0,
    val posZ: Double = 0.0,
    val yawRad: Double = 0.0,
    val hp: Long = 100L,
    val kills: Long = 0L,
    val deaths: Long = 0L,
    val alive: Boolean = true,
    val ready: Boolean = false,
    val activeMatch: Boolean = true,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toRemoteSnapshot(): RemoteCombatantSnapshot = RemoteCombatantSnapshot(
        playerId = userId.ifBlank { id },
        displayName = displayName,
        characterId = CharacterId.entries.firstOrNull { it.name == characterId } ?: CharacterId.GHOST_OPS,
        weaponId = WeaponId.entries.firstOrNull { it.name == weaponId } ?: WeaponId.AK47,
        teamSide = teamSide.toInt(),
        posX = posX.toFloat(),
        posY = posY.toFloat(),
        posZ = posZ.toFloat(),
        yawRad = yawRad.toFloat(),
        hp = hp.toInt(),
        kills = kills.toInt(),
        deaths = deaths.toInt(),
        alive = alive
    )
}

data class RemoteCombatantSnapshot(
    val playerId: String,
    val displayName: String,
    val characterId: CharacterId,
    val weaponId: WeaponId,
    val teamSide: Int,
    val posX: Float,
    val posY: Float,
    val posZ: Float,
    val yawRad: Float,
    val hp: Int,
    val kills: Int,
    val deaths: Int,
    val alive: Boolean
)

enum class NetworkTransport {
    NONE,
    ONLINE_FIRESTORE,
    LOCAL_WIFI_LAN
}

data class ActiveMultiplayerSession(
    val transport: NetworkTransport,
    val roomId: String,
    val roomTitle: String,
    val localPlayerId: String,
    val localTeamSide: Int,
    val isHost: Boolean,
    val mode: GameMode,
    val mapId: MapId
)

data class LanDiscoveredRoom(
    val serviceName: String,
    val title: String,
    val hostIp: String,
    val port: Int,
    val mode: GameMode,
    val mapId: MapId,
    val teamMode: String
)
