package com.example.data.multiplayer

import android.content.Context
import com.example.R
import com.example.game.model.CharacterId
import com.example.game.model.GameMode
import com.example.game.model.MapId
import com.example.game.model.WeaponId
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class OnlineMultiplayerRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) { "Debes iniciar sesión con Google para jugar en línea." }
        return uid
    }

    fun observeWaitingRooms(): Flow<List<MatchRoom>> = flow {
        requireUserId()
        val query = db.collection("rooms")
            .whereEqualTo("status", "WAITING")
            .limit(20)
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        MatchRoom::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, "rooms")
                    }
                    throw (fsErr ?: error)
                }
        )
    }

    fun observeRoom(roomId: String): Flow<MatchRoom?> = flow {
        requireUserId()
        require(roomId.isNotBlank())
        val docRef = db.collection("rooms").document(roomId)
        emitAll(
            docRef.snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(MatchRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(fsErr ?: error, OperationType.GET, docRef.path)
                    }
                    throw (fsErr ?: error)
                }
        )
    }

    fun observeRoomPlayers(roomId: String): Flow<List<RoomCombatant>> = flow {
        requireUserId()
        require(roomId.isNotBlank())
        val path = "rooms/$roomId/players"
        val query = db.collection("rooms")
            .document(roomId)
            .collection("players")
            .whereEqualTo("roomId", roomId)
            .whereEqualTo("activeMatch", true)
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        RoomCombatant::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw (fsErr ?: error)
                }
        )
    }

    suspend fun upsertOperatorProfile(
        displayName: String,
        characterId: CharacterId,
        weaponSkinName: String,
        totalKills: Int,
        matchesWon: Int
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        val path = "users/$uid"
        return try {
            val safeName = displayName.trim().ifBlank { "Operador" }.take(40)
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "displayName" to safeName,
                        "selectedCharacter" to characterId.name,
                        "selectedWeaponSkin" to weaponSkinName.take(40),
                        "totalKills" to totalKills.coerceIn(0, 1_000_000).toLong(),
                        "matchesWon" to matchesWon.coerceIn(0, 100_000).toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to safeName,
                        "selectedCharacter" to characterId.name,
                        "selectedWeaponSkin" to weaponSkinName.take(40),
                        "totalKills" to totalKills.coerceIn(0, 1_000_000).toLong(),
                        "matchesWon" to matchesWon.coerceIn(0, 100_000).toLong(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun createRoom(
        title: String,
        mode: GameMode,
        mapId: MapId,
        teamMode: String,
        maxPlayers: Int,
        characterId: CharacterId,
        weaponId: WeaponId
    ): Result<String> {
        var roomPath = "rooms"
        return try {
            val uid = requireUserId()
            val hostName = (auth.currentUser?.displayName ?: "Operador").trim().ifBlank { "Operador" }.take(40)
            val safeTitle = title.trim().ifBlank { "${mode.title} En Vivo" }.take(60)
            val normalizedTeamMode = if (teamMode == "EQUIPO") "EQUIPO" else "SOLO"
            val clampedMax = maxPlayers.coerceIn(2, 16).toLong()

            val roomRef = db.collection("rooms").document()
            roomPath = roomRef.path
            val roomId = roomRef.id

            roomRef.set(
                mapOf(
                    "hostId" to uid,
                    "hostName" to hostName,
                    "title" to safeTitle,
                    "modeName" to mode.name,
                    "mapName" to mapId.name,
                    "teamMode" to normalizedTeamMode,
                    "status" to "WAITING",
                    "maxPlayers" to clampedMax,
                    "playerCount" to 1L,
                    "memberUids" to listOf(uid),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val teamSide = if (normalizedTeamMode == "EQUIPO") 1L else 0L
            roomRef.collection("players").document(uid).set(
                mapOf(
                    "userId" to uid,
                    "roomId" to roomId,
                    "displayName" to hostName,
                    "characterId" to characterId.name,
                    "weaponId" to weaponId.name,
                    "teamSide" to teamSide,
                    "posX" to 0.0,
                    "posY" to 0.0,
                    "posZ" to 18.0,
                    "yawRad" to 3.14,
                    "hp" to 100L,
                    "kills" to 0L,
                    "deaths" to 0L,
                    "alive" to true,
                    "ready" to true,
                    "activeMatch" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(roomId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, roomPath)
            Result.failure(e)
        }
    }

    suspend fun joinRoom(
        room: MatchRoom,
        characterId: CharacterId,
        weaponId: WeaponId
    ): Result<Int> {
        val roomPath = "rooms/${room.id}"
        return try {
            val uid = requireUserId()
            require(room.id.isNotBlank())
            val playerName = (auth.currentUser?.displayName ?: "Jugador").trim().ifBlank { "Jugador" }.take(40)
            val roomRef = db.collection("rooms").document(room.id)

            var assignedTeamSide = if (room.teamMode == "EQUIPO") -1 else 0
            if (uid !in room.memberUids) {
                val updatedMembers = (room.memberUids + uid).distinct().take(16)
                assignedTeamSide = if (room.teamMode == "EQUIPO") {
                    if (updatedMembers.size % 2 == 1) 1 else -1
                } else 0
                roomRef.update(
                    mapOf(
                        "memberUids" to updatedMembers,
                        "playerCount" to updatedMembers.size.toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val idx = room.memberUids.indexOf(uid)
                assignedTeamSide = if (room.teamMode == "EQUIPO") {
                    if (idx % 2 == 0) 1 else -1
                } else 0
            }

            val playerRef = roomRef.collection("players").document(uid)
            val existingPlayer = playerRef.get().await()
            if (existingPlayer.exists()) {
                playerRef.update(
                    mapOf(
                        "displayName" to playerName,
                        "characterId" to characterId.name,
                        "weaponId" to weaponId.name,
                        "teamSide" to assignedTeamSide.toLong(),
                        "ready" to true,
                        "activeMatch" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                playerRef.set(
                    mapOf(
                        "userId" to uid,
                        "roomId" to room.id,
                        "displayName" to playerName,
                        "characterId" to characterId.name,
                        "weaponId" to weaponId.name,
                        "teamSide" to assignedTeamSide.toLong(),
                        "posX" to 0.0,
                        "posY" to 0.0,
                        "posZ" to (if (assignedTeamSide < 0) -18.0 else 18.0),
                        "yawRad" to 0.0,
                        "hp" to 100L,
                        "kills" to 0L,
                        "deaths" to 0L,
                        "alive" to true,
                        "ready" to true,
                        "activeMatch" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(assignedTeamSide)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, roomPath)
            Result.failure(e)
        }
    }

    suspend fun setRoomStatus(roomId: String, status: String): Result<Unit> {
        val path = "rooms/$roomId"
        return try {
            requireUserId()
            require(roomId.isNotBlank())
            db.collection("rooms").document(roomId).update(
                mapOf(
                    "status" to status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun leaveRoom(room: MatchRoom): Result<Unit> {
        val path = "rooms/${room.id}"
        return try {
            val uid = requireUserId()
            val roomRef = db.collection("rooms").document(room.id)
            runCatching { roomRef.collection("players").document(uid).delete().await() }
            if (room.hostId == uid) {
                if (room.status != "FINISHED") {
                    roomRef.update(
                        mapOf(
                            "status" to "FINISHED",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            } else if (uid in room.memberUids && room.status != "FINISHED") {
                val remaining = room.memberUids.filter { it != uid }
                if (remaining.isNotEmpty()) {
                    roomRef.update(
                        mapOf(
                            "memberUids" to remaining,
                            "playerCount" to remaining.size.toLong(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun syncCombatantState(
        roomId: String,
        snapshot: RemoteCombatantSnapshot
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        val path = "rooms/$roomId/players/$uid"
        return try {
            db.collection("rooms").document(roomId).collection("players").document(uid).update(
                mapOf(
                    "characterId" to snapshot.characterId.name,
                    "weaponId" to snapshot.weaponId.name,
                    "posX" to snapshot.posX.coerceIn(-240f, 240f).toDouble(),
                    "posY" to snapshot.posY.coerceIn(-45f, 145f).toDouble(),
                    "posZ" to snapshot.posZ.coerceIn(-240f, 240f).toDouble(),
                    "yawRad" to snapshot.yawRad.toDouble(),
                    "hp" to snapshot.hp.coerceIn(0, 150).toLong(),
                    "kills" to snapshot.kills.coerceIn(0, 1000).toLong(),
                    "deaths" to snapshot.deaths.coerceIn(0, 1000).toLong(),
                    "alive" to snapshot.alive,
                    "activeMatch" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
