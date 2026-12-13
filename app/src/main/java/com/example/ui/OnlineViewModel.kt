package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.multiplayer.ActiveMultiplayerSession
import com.example.data.multiplayer.MatchRoom
import com.example.data.multiplayer.NetworkTransport
import com.example.data.multiplayer.OnlineMultiplayerRepository
import com.example.data.multiplayer.RemoteCombatantSnapshot
import com.example.data.multiplayer.RoomCombatant
import com.example.game.model.CharacterId
import com.example.game.model.GameMode
import com.example.game.model.MapId
import com.example.game.model.WeaponId
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class OnlineViewModel(
    private val repository: OnlineMultiplayerRepository,
    val currentUserId: String
) : ViewModel() {

    private val _selectedRoomId = MutableStateFlow<String?>(null)
    val selectedRoomId: StateFlow<String?> = _selectedRoomId.asStateFlow()

    private val _actionError = MutableStateFlow<String?>(null)
    val actionError: StateFlow<String?> = _actionError.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _localTeamSide = MutableStateFlow(1)
    val localTeamSide: StateFlow<Int> = _localTeamSide.asStateFlow()

    val waitingRooms: StateFlow<UiState<List<MatchRoom>>> = repository.observeWaitingRooms()
        .map<List<MatchRoom>, UiState<List<MatchRoom>>> { UiState.Success(it) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val root = fsError ?: error
            Log.w("OnlineVM", "Error observing waiting rooms", root)
            emit(UiState.Error(root.message ?: "No se pudieron cargar las salas en línea"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = UiState.Loading
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val currentRoom: StateFlow<UiState<MatchRoom?>> = _selectedRoomId
        .flatMapLatest { roomId ->
            if (roomId.isNullOrBlank()) {
                flowOf<UiState<MatchRoom?>>(UiState.Success(null))
            } else {
                repository.observeRoom(roomId)
                    .map<MatchRoom?, UiState<MatchRoom?>> { UiState.Success(it) }
                    .catch { error ->
                        val fsError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (fsError == null && error is CancellationException) throw error
                        emit(UiState.Error((fsError ?: error).message ?: "Error cargando sala"))
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = UiState.Success(null)
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val currentRoomPlayers: StateFlow<List<RoomCombatant>> = _selectedRoomId
        .flatMapLatest { roomId ->
            if (roomId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeRoomPlayers(roomId).catch { err ->
                val fsError = generateSequence(err) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && err is CancellationException) throw err
                emit(emptyList())
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList()
        )

    fun clearError() {
        _actionError.value = null
    }

    fun syncProfile(
        displayName: String,
        characterId: CharacterId,
        weaponSkin: String,
        totalKills: Int,
        matchesWon: Int
    ) {
        viewModelScope.launch {
            repository.upsertOperatorProfile(displayName, characterId, weaponSkin, totalKills, matchesWon)
        }
    }

    fun createRoom(
        title: String,
        mode: GameMode,
        mapId: MapId,
        teamMode: String,
        maxPlayers: Int,
        characterId: CharacterId,
        weaponId: WeaponId
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            _actionError.value = null
            val res = repository.createRoom(title, mode, mapId, teamMode, maxPlayers, characterId, weaponId)
            res.onSuccess { roomId ->
                _localTeamSide.value = if (teamMode == "EQUIPO") 1 else 0
                _selectedRoomId.value = roomId
            }.onFailure { err ->
                _actionError.value = err.localizedMessage ?: "No se pudo crear la sala"
            }
            _isBusy.value = false
        }
    }

    fun joinRoom(room: MatchRoom, characterId: CharacterId, weaponId: WeaponId) {
        viewModelScope.launch {
            _isBusy.value = true
            _actionError.value = null
            val res = repository.joinRoom(room, characterId, weaponId)
            res.onSuccess { side ->
                _localTeamSide.value = side
                _selectedRoomId.value = room.id
            }.onFailure { err ->
                _actionError.value = err.localizedMessage ?: "No se pudo unir a la sala"
            }
            _isBusy.value = false
        }
    }

    fun startHostMatch(room: MatchRoom, onSessionReady: (ActiveMultiplayerSession) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.setRoomStatus(room.id, "ACTIVE")
            _isBusy.value = false
            res.onSuccess {
                onSessionReady(
                    ActiveMultiplayerSession(
                        transport = NetworkTransport.ONLINE_FIRESTORE,
                        roomId = room.id,
                        roomTitle = room.title,
                        localPlayerId = currentUserId,
                        localTeamSide = _localTeamSide.value,
                        isHost = true,
                        mode = room.resolvedMode(),
                        mapId = room.resolvedMap()
                    )
                )
            }.onFailure { err ->
                _actionError.value = err.localizedMessage ?: "No se pudo iniciar la partida"
            }
        }
    }

    fun buildSessionForJoinedRoom(room: MatchRoom): ActiveMultiplayerSession {
        return ActiveMultiplayerSession(
            transport = NetworkTransport.ONLINE_FIRESTORE,
            roomId = room.id,
            roomTitle = room.title,
            localPlayerId = currentUserId,
            localTeamSide = _localTeamSide.value,
            isHost = room.hostId == currentUserId,
            mode = room.resolvedMode(),
            mapId = room.resolvedMap()
        )
    }

    fun syncPlayerInArena(roomId: String, snapshot: RemoteCombatantSnapshot) {
        viewModelScope.launch {
            repository.syncCombatantState(roomId, snapshot)
        }
    }

    fun leaveCurrentRoom(room: MatchRoom?) {
        val target = room ?: return
        viewModelScope.launch {
            repository.leaveRoom(target)
            _selectedRoomId.value = null
        }
    }

    fun detachRoomSelection() {
        _selectedRoomId.value = null
    }

    companion object {
        fun factoryForUser(currentUserId: String) = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                OnlineViewModel(OnlineMultiplayerRepository(db), currentUserId)
            }
        }
    }
}
