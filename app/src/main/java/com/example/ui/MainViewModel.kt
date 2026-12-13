package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.SettingsRepository
import com.example.data.multiplayer.ActiveMultiplayerSession
import com.example.data.multiplayer.LocalLanMultiplayerManager
import com.example.game.audio.VoiceLineManager
import com.example.game.model.AnimePower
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
import com.example.game.model.WeaponId
import com.example.game.model.WeaponSkin
import com.example.game.model.WeaponSlot
import com.example.ui.components.defaultStageMap
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = SettingsRepository(application)
    private val voiceManager = VoiceLineManager(application)
    val lanManager = LocalLanMultiplayerManager(application)
    private var voiceBannerJob: Job? = null

    val settings: StateFlow<PlayerSettings> = repository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PlayerSettings()
    )

    val careerStats: StateFlow<CareerStats> = repository.careerStatsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CareerStats()
    )

    private val _spokenPhrase = MutableStateFlow<String?>(null)
    val spokenPhrase: StateFlow<String?> = _spokenPhrase.asStateFlow()

    private val _activeMultiplayerSession = MutableStateFlow<ActiveMultiplayerSession?>(null)
    val activeMultiplayerSession: StateFlow<ActiveMultiplayerSession?> = _activeMultiplayerSession.asStateFlow()

    fun selectMode(mode: GameMode) {
        viewModelScope.launch {
            repository.updateSettings {
                it.copy(
                    selectedMode = mode,
                    selectedMap = mode.defaultStageMap()
                )
            }
        }
    }

    fun selectMap(mapId: MapId) {
        viewModelScope.launch { repository.updateSettings { it.copy(selectedMap = mapId) } }
    }

    fun selectDifficulty(difficulty: BotDifficulty) {
        viewModelScope.launch { repository.updateSettings { it.copy(difficulty = difficulty) } }
    }

    fun selectCharacter(characterId: CharacterId) {
        val spec = CharacterRoster.byId(characterId)
        voiceManager.speakCharacterLine(spec, settings.value.soundVolume)
        _spokenPhrase.value = "\"${spec.voiceLine}\""
        voiceBannerJob?.cancel()
        voiceBannerJob = viewModelScope.launch {
            delay(3600L)
            _spokenPhrase.value = null
        }
        viewModelScope.launch { repository.updateSettings { it.copy(selectedCharacter = characterId) } }
    }

    fun previewCharacterVoice(characterId: CharacterId) {
        val spec = CharacterRoster.byId(characterId)
        voiceManager.speakCharacterLine(spec, settings.value.soundVolume)
        _spokenPhrase.value = "\"${spec.voiceLine}\""
        voiceBannerJob?.cancel()
        voiceBannerJob = viewModelScope.launch {
            delay(3600L)
            _spokenPhrase.value = null
        }
    }

    fun announcePowerCast(character: CharacterSpec, power: AnimePower) {
        voiceManager.speakPowerCall(character, power, settings.value.soundVolume)
    }

    fun startMultiplayerSession(session: ActiveMultiplayerSession) {
        _activeMultiplayerSession.value = session
        viewModelScope.launch {
            repository.updateSettings {
                it.copy(selectedMode = session.mode, selectedMap = session.mapId)
            }
        }
    }

    fun clearMultiplayerSession() {
        _activeMultiplayerSession.value = null
        lanManager.stopAll()
    }

    fun selectWeaponSkin(skin: WeaponSkin) {
        viewModelScope.launch { repository.updateSettings { it.copy(selectedWeaponSkin = skin) } }
    }

    fun selectEmote(emote: EmoteType) {
        viewModelScope.launch { repository.updateSettings { it.copy(selectedEmote = emote) } }
    }

    fun equipWeapon(weaponId: WeaponId, slot: WeaponSlot) {
        viewModelScope.launch {
            repository.updateSettings { cur ->
                when (slot) {
                    WeaponSlot.PRIMARY -> cur.copy(preferredPrimary = weaponId)
                    WeaponSlot.SECONDARY -> cur.copy(preferredSecondary = weaponId)
                    WeaponSlot.MELEE -> cur.copy(preferredMelee = weaponId)
                }
            }
        }
    }

    fun updateSensitivity(value: Float) {
        viewModelScope.launch { repository.updateSettings { it.copy(lookSensitivity = value) } }
    }

    fun updateAutoFire(enabled: Boolean) {
        viewModelScope.launch { repository.updateSettings { it.copy(autoFire = enabled) } }
    }

    fun updateVolume(value: Float) {
        viewModelScope.launch { repository.updateSettings { it.copy(soundVolume = value) } }
    }

    fun updateFov(value: Float) {
        viewModelScope.launch { repository.updateSettings { it.copy(fov = value) } }
    }

    fun updateCrosshairColor(index: Int) {
        viewModelScope.launch { repository.updateSettings { it.copy(crosshairColorIndex = index) } }
    }

    fun updateShowFps(show: Boolean) {
        viewModelScope.launch { repository.updateSettings { it.copy(showFps = show) } }
    }

    fun updateGraphicsQuality(quality: GraphicsQuality) {
        viewModelScope.launch { repository.updateSettings { it.copy(graphicsQuality = quality) } }
    }

    fun updateOrientationMode(mode: OrientationMode) {
        viewModelScope.launch { repository.updateSettings { it.copy(orientationMode = mode) } }
    }

    fun recordMatchResult(kills: Int, headshots: Int, deaths: Int, won: Boolean) {
        viewModelScope.launch {
            repository.recordMatchResult(kills, headshots, deaths, won)
        }
    }

    override fun onCleared() {
        lanManager.release()
        voiceManager.shutdown()
        super.onCleared()
    }
}
