package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.game.model.BotDifficulty
import com.example.game.model.CareerStats
import com.example.game.model.CharacterId
import com.example.game.model.EmoteType
import com.example.game.model.GameMode
import com.example.game.model.GraphicsQuality
import com.example.game.model.MapId
import com.example.game.model.OrientationMode
import com.example.game.model.PlayerSettings
import com.example.game.model.WeaponId
import com.example.game.model.WeaponSkin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "strike_ops_prefs")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val LOOK_SENSITIVITY = floatPreferencesKey("look_sensitivity")
        val AUTO_FIRE = booleanPreferencesKey("auto_fire")
        val SOUND_VOLUME = floatPreferencesKey("sound_volume")
        val FOV = floatPreferencesKey("fov")
        val CROSSHAIR_COLOR = intPreferencesKey("crosshair_color")
        val SHOW_FPS = booleanPreferencesKey("show_fps")
        val DIFFICULTY = stringPreferencesKey("difficulty")
        val SELECTED_MAP = stringPreferencesKey("selected_map")
        val SELECTED_MODE = stringPreferencesKey("selected_mode")
        val PREFERRED_PRIMARY = stringPreferencesKey("preferred_primary")
        val PREFERRED_SECONDARY = stringPreferencesKey("preferred_secondary")
        val PREFERRED_MELEE = stringPreferencesKey("preferred_melee")
        val SELECTED_CHARACTER = stringPreferencesKey("selected_character")
        val SELECTED_WEAPON_SKIN = stringPreferencesKey("selected_weapon_skin")
        val SELECTED_EMOTE = stringPreferencesKey("selected_emote")
        val GRAPHICS_QUALITY = stringPreferencesKey("graphics_quality")
        val ORIENTATION_MODE = stringPreferencesKey("orientation_mode")

        val TOTAL_KILLS = intPreferencesKey("total_kills")
        val TOTAL_HEADSHOTS = intPreferencesKey("total_headshots")
        val TOTAL_DEATHS = intPreferencesKey("total_deaths")
        val MATCHES_PLAYED = intPreferencesKey("matches_played")
        val MATCHES_WON = intPreferencesKey("matches_won")
    }

    private fun readSettings(prefs: Preferences): PlayerSettings = PlayerSettings(
        lookSensitivity = prefs[Keys.LOOK_SENSITIVITY] ?: 1.0f,
        autoFire = prefs[Keys.AUTO_FIRE] ?: false,
        soundVolume = prefs[Keys.SOUND_VOLUME] ?: 0.85f,
        fov = prefs[Keys.FOV] ?: 72f,
        crosshairColorIndex = prefs[Keys.CROSSHAIR_COLOR] ?: 0,
        showFps = prefs[Keys.SHOW_FPS] ?: true,
        difficulty = runCatching {
            BotDifficulty.valueOf(prefs[Keys.DIFFICULTY] ?: BotDifficulty.OPERADOR.name)
        }.getOrDefault(BotDifficulty.OPERADOR),
        selectedMap = runCatching {
            MapId.valueOf(prefs[Keys.SELECTED_MAP] ?: MapId.GM_CONSTRUCT.name)
        }.getOrDefault(MapId.GM_CONSTRUCT),
        selectedMode = runCatching {
            GameMode.valueOf(prefs[Keys.SELECTED_MODE] ?: GameMode.TEAM_DEATHMATCH.name)
        }.getOrDefault(GameMode.TEAM_DEATHMATCH),
        preferredPrimary = runCatching {
            WeaponId.valueOf(prefs[Keys.PREFERRED_PRIMARY] ?: WeaponId.AK47.name)
        }.getOrDefault(WeaponId.AK47),
        preferredSecondary = runCatching {
            WeaponId.valueOf(prefs[Keys.PREFERRED_SECONDARY] ?: WeaponId.DEAGLE.name)
        }.getOrDefault(WeaponId.DEAGLE),
        preferredMelee = runCatching {
            WeaponId.valueOf(prefs[Keys.PREFERRED_MELEE] ?: WeaponId.KNIFE.name)
        }.getOrDefault(WeaponId.KNIFE),
        selectedCharacter = runCatching {
            CharacterId.valueOf(prefs[Keys.SELECTED_CHARACTER] ?: CharacterId.CHAVEZ.name)
        }.getOrDefault(CharacterId.CHAVEZ),
        selectedWeaponSkin = runCatching {
            WeaponSkin.valueOf(prefs[Keys.SELECTED_WEAPON_SKIN] ?: WeaponSkin.ASIIMOV.name)
        }.getOrDefault(WeaponSkin.ASIIMOV),
        selectedEmote = runCatching {
            EmoteType.valueOf(prefs[Keys.SELECTED_EMOTE] ?: EmoteType.VICTORIA.name)
        }.getOrDefault(EmoteType.VICTORIA),
        graphicsQuality = runCatching {
            GraphicsQuality.valueOf(prefs[Keys.GRAPHICS_QUALITY] ?: GraphicsQuality.ALTA.name)
        }.getOrDefault(GraphicsQuality.ALTA),
        orientationMode = runCatching {
            OrientationMode.valueOf(prefs[Keys.ORIENTATION_MODE] ?: OrientationMode.HORIZONTAL.name)
        }.getOrDefault(OrientationMode.HORIZONTAL)
    )

    val settingsFlow: Flow<PlayerSettings> = context.dataStore.data.map { readSettings(it) }

    val careerStatsFlow: Flow<CareerStats> = context.dataStore.data.map { prefs ->
        CareerStats(
            totalKills = prefs[Keys.TOTAL_KILLS] ?: 0,
            totalHeadshots = prefs[Keys.TOTAL_HEADSHOTS] ?: 0,
            totalDeaths = prefs[Keys.TOTAL_DEATHS] ?: 0,
            matchesPlayed = prefs[Keys.MATCHES_PLAYED] ?: 0,
            matchesWon = prefs[Keys.MATCHES_WON] ?: 0
        )
    }

    suspend fun updateSettings(transform: (PlayerSettings) -> PlayerSettings) {
        context.dataStore.edit { prefs ->
            val updated = transform(readSettings(prefs))
            prefs[Keys.LOOK_SENSITIVITY] = updated.lookSensitivity
            prefs[Keys.AUTO_FIRE] = updated.autoFire
            prefs[Keys.SOUND_VOLUME] = updated.soundVolume
            prefs[Keys.FOV] = updated.fov
            prefs[Keys.CROSSHAIR_COLOR] = updated.crosshairColorIndex
            prefs[Keys.SHOW_FPS] = updated.showFps
            prefs[Keys.DIFFICULTY] = updated.difficulty.name
            prefs[Keys.SELECTED_MAP] = updated.selectedMap.name
            prefs[Keys.SELECTED_MODE] = updated.selectedMode.name
            prefs[Keys.PREFERRED_PRIMARY] = updated.preferredPrimary.name
            prefs[Keys.PREFERRED_SECONDARY] = updated.preferredSecondary.name
            prefs[Keys.PREFERRED_MELEE] = updated.preferredMelee.name
            prefs[Keys.SELECTED_CHARACTER] = updated.selectedCharacter.name
            prefs[Keys.SELECTED_WEAPON_SKIN] = updated.selectedWeaponSkin.name
            prefs[Keys.SELECTED_EMOTE] = updated.selectedEmote.name
            prefs[Keys.GRAPHICS_QUALITY] = updated.graphicsQuality.name
            prefs[Keys.ORIENTATION_MODE] = updated.orientationMode.name
        }
    }

    suspend fun recordMatchResult(kills: Int, headshots: Int, deaths: Int, won: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.TOTAL_KILLS] = (prefs[Keys.TOTAL_KILLS] ?: 0) + kills
            prefs[Keys.TOTAL_HEADSHOTS] = (prefs[Keys.TOTAL_HEADSHOTS] ?: 0) + headshots
            prefs[Keys.TOTAL_DEATHS] = (prefs[Keys.TOTAL_DEATHS] ?: 0) + deaths
            prefs[Keys.MATCHES_PLAYED] = (prefs[Keys.MATCHES_PLAYED] ?: 0) + 1
            if (won) {
                prefs[Keys.MATCHES_WON] = (prefs[Keys.MATCHES_WON] ?: 0) + 1
            }
        }
    }
}
