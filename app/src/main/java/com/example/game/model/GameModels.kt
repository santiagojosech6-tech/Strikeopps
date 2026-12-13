package com.example.game.model

enum class CharacterAnimState {
    IDLE,
    MOVE,
    RUN,
    SLIDE,
    CROUCH,
    JUMP,
    FIRE,
    RELOAD,
    INSPECT,
    VICTORY
}

enum class GameMode(
    val title: String,
    val subtitle: String,
    val tag: String,
    val targetScore: Int,
    val isTeamBased: Boolean = true,
    val isBattleRoyale: Boolean = false,
    val isOnlineMode: Boolean = false,
    val isLocalWifiMode: Boolean = false
) {
    BATTLE_ROYALE_ONLINE(
        title = "Battle Royale En Línea",
        subtitle = "Salas en vivo • Tormenta que se cierra • 16 combatientes",
        tag = "ONLINE BR",
        targetScore = 1,
        isTeamBased = false,
        isBattleRoyale = true,
        isOnlineMode = true
    ),
    BATTLE_ROYALE_SOLO(
        title = "Battle Royale Solo",
        subtitle = "16 guerreros • Tormenta activa • Sin aliados",
        tag = "BR SOLO",
        targetScore = 1,
        isTeamBased = false,
        isBattleRoyale = true
    ),
    BATTLE_ROYALE_SQUADS(
        title = "Battle Royale En Equipo",
        subtitle = "Escuadrones 4v4 • Tormenta eléctrica • Poderes anime",
        tag = "BR EQUIPO",
        targetScore = 1,
        isTeamBased = true,
        isBattleRoyale = true
    ),
    ONLINE_MULTIPLAYER(
        title = "Multijugador En Vivo",
        subtitle = "Salas 5v5 por internet con Google + Firestore en tiempo real",
        tag = "ONLINE 5v5",
        targetScore = 25,
        isTeamBased = true,
        isOnlineMode = true
    ),
    LOCAL_WIFI_MULTIPLAYER(
        title = "Multijugador Local Wi-Fi",
        subtitle = "Juega con amigos en tu mismo Wi-Fi o Zona Portátil",
        tag = "LOCAL LAN",
        targetScore = 25,
        isTeamBased = true,
        isLocalWifiMode = true
    ),
    TEAM_DEATHMATCH(
        title = "Duelo por Equipos",
        subtitle = "5v5 Offline • Poderes y voces épicas • Meta 25 bajas",
        tag = "5v5 EQUIPO",
        targetScore = 25,
        isTeamBased = true
    ),
    TACTICAL_ROUNDS(
        title = "Eliminación Táctica",
        subtitle = "5v5 por rondas • Tienda $ estilo CS 1.6",
        tag = "RONDAS CS",
        targetScore = 4,
        isTeamBased = true
    ),
    FREE_FOR_ALL(
        title = "Solo Todos vs Todos",
        subtitle = "8 jugadores • Sin aliados • Meta 20 bajas",
        tag = "SOLO FFA",
        targetScore = 20,
        isTeamBased = false
    ),
    GUN_GAME(
        title = "Carrera de Armas",
        subtitle = "Cada baja mejora tu arma (11 niveles)",
        tag = "PROGRESIÓN",
        targetScore = 11,
        isTeamBased = false
    ),
    DOMINATION(
        title = "Dominación Zonas",
        subtitle = "5v5 • Captura zonas A, B y C hasta 120 pts",
        tag = "ZONAS A/B/C",
        targetScore = 120,
        isTeamBased = true
    ),
    ZOMBIE_HORDE(
        title = "Horda Maldita",
        subtitle = "Oleadas de infectados cuerpo a cuerpo",
        tag = "SUPERVIVENCIA",
        targetScore = 5,
        isTeamBased = true
    ),
    SNIPER_DUEL(
        title = "Duelo Francotirador",
        subtitle = "5v5 • Solo AWP, Barrett .50 y Cuchillo",
        tag = "SOLO SNIPER",
        targetScore = 20,
        isTeamBased = true
    )
}

data class PowerCinematicState(
    val power: AnimePower,
    val casterCharacterId: CharacterId,
    val casterName: String,
    val casterPhrase: String,
    val progress: Float,
    val isAlly: Boolean = true
)

enum class AnimePower(
    val title: String,
    val animeOrigin: String,
    val shortAction: String,
    val colorR: Float,
    val colorG: Float,
    val colorB: Float,
    val durationSec: Float
) {
    VACIO_PURPURA(
        title = "Vacío Púrpura",
        animeOrigin = "JJK • Gojo",
        shortAction = "Esfera + Infinito",
        colorR = 0.68f,
        colorG = 0.22f,
        colorB = 1.0f,
        durationSec = 6.0f
    ),
    SANTUARIO_MALDITO(
        title = "Santuario Maldito",
        animeOrigin = "JJK • Sukuna",
        shortAction = "Cortes en Área",
        colorR = 0.96f,
        colorG = 0.14f,
        colorB = 0.24f,
        durationSec = 3.0f
    ),
    KAMEHAMEHA(
        title = "Kamehameha",
        animeOrigin = "DBZ • Goku",
        shortAction = "Rayo Ki Masivo",
        colorR = 0.15f,
        colorG = 0.78f,
        colorB = 1.0f,
        durationSec = 2.0f
    ),
    SUPER_SAIYAJIN(
        title = "Super Saiyajin",
        animeOrigin = "DBZ • Vegeta",
        shortAction = "+Daño y Aura Ki",
        colorR = 1.0f,
        colorG = 0.84f,
        colorB = 0.12f,
        durationSec = 8.0f
    ),
    TURBO_UMAMUSUME(
        title = "Turbo Triple Corona",
        animeOrigin = "UMA • Gold/Teio",
        shortAction = "Velocidad + Salto",
        colorR = 0.12f,
        colorG = 0.94f,
        colorB = 0.68f,
        durationSec = 8.0f
    )
}

enum class MapId(val title: String, val subtitle: String, val themeTag: String) {
    GM_CONSTRUCT(
        title = "gm_construct",
        subtitle = "Mapa original de Garry's Mod: plaza de ladrillo, piscina, rampa y búnker",
        themeTag = "GMOD ORIGINAL"
    ),
    GM_FLATGRASS(
        title = "gm_flatgrass",
        subtitle = "Pradera infinita clásica de GMod con plataforma central y cobertura",
        themeTag = "GMOD SANDBOX"
    ),
    GM_BIGCITY(
        title = "gm_bigcity",
        subtitle = "Metrópolis enorme de GMod con rascacielos, túneles y avenidas largas",
        themeTag = "GMOD CIUDAD"
    ),
    RP_DOWNTOWN(
        title = "rp_downtown_v4c",
        subtitle = "Plaza DarkRP original con edificios, callejones, banco y fuente central",
        themeTag = "DARKRP MOD"
    ),
    DUST_ARENA(
        title = "Dust Arena XL",
        subtitle = "Desierto ampliado estilo CS 1.6 con pasillos largos, cajas y sitios",
        themeTag = "DESIERTO 1.6"
    ),
    STRIKE_WAREHOUSE(
        title = "Almacén Strike XL",
        subtitle = "Hangar industrial gigante con contenedores y combate CQB",
        themeTag = "HANGAR CQB"
    ),
    CARACAS_PLAZA(
        title = "Plaza Caracas XL",
        subtitle = "Avenida amplia con obelisco central, edificios y estaciones de metro",
        themeTag = "URBANO VNZL"
    ),
    SHIBUYA_TORNEO(
        title = "Arena Shibuya XL",
        subtitle = "Cruce neón nocturno expandido y plataforma de torneo de artes marciales",
        themeTag = "ANIME ARENA"
    )
}

enum class BotDifficulty(val title: String, val accuracy: Float, val reactionMs: Long, val fireIntervalScale: Float) {
    RECLUTA("Recluta", 0.36f, 680L, 1.38f),
    OPERADOR("Operador", 0.56f, 400L, 1.0f),
    VETERANO("Veterano", 0.75f, 230L, 0.76f),
    LEYENDA("Leyenda", 0.90f, 130L, 0.58f)
}

enum class GraphicsQuality(
    val title: String,
    val shortLabel: String,
    val subtitle: String,
    val resolutionScale: Float,
    val maxLongSidePx: Int,
    val textureSize: Int,
    val useHighColorTextures: Boolean,
    val trilinearMipmaps: Boolean,
    val anisotropy: Float,
    val enableSpecular: Boolean,
    val enableShadows: Boolean,
    val enableSparks: Boolean
) {
    TURBO_120(
        title = "120 FPS Turbo",
        shortLabel = "120 FPS",
        subtitle = "Máxima fluidez hasta 120 FPS con bordes nítidos y bajo consumo GPU",
        resolutionScale = 0.80f,
        maxLongSidePx = 1920,
        textureSize = 256,
        useHighColorTextures = false,
        trilinearMipmaps = false,
        anisotropy = 2f,
        enableSpecular = false,
        enableShadows = false,
        enableSparks = false
    ),
    BAJA(
        title = "60 FPS Ligero",
        shortLabel = "60 FPS",
        subtitle = "Alto rendimiento estable con texturas nítidas de 256px",
        resolutionScale = 0.86f,
        maxLongSidePx = 1920,
        textureSize = 256,
        useHighColorTextures = false,
        trilinearMipmaps = true,
        anisotropy = 2f,
        enableSpecular = false,
        enableShadows = false,
        enableSparks = false
    ),
    MEDIA(
        title = "HD Nativo",
        shortLabel = "HD",
        subtitle = "Resolución nativa 100%, sombras dinámicas y reflejos",
        resolutionScale = 1.0f,
        maxLongSidePx = 2400,
        textureSize = 256,
        useHighColorTextures = false,
        trilinearMipmaps = true,
        anisotropy = 4f,
        enableSpecular = true,
        enableShadows = true,
        enableSparks = true
    ),
    ALTA(
        title = "Full HD+",
        shortLabel = "FHD+",
        subtitle = "Supersampling 1.15x, skins 512px reales, anisotropía 8x y chispas",
        resolutionScale = 1.15f,
        maxLongSidePx = 2880,
        textureSize = 512,
        useHighColorTextures = true,
        trilinearMipmaps = true,
        anisotropy = 8f,
        enableSpecular = true,
        enableShadows = true,
        enableSparks = true
    ),
    HD_4K(
        title = "Ultra HD 4K",
        shortLabel = "HD 4K",
        subtitle = "Máxima nitidez 4K (hasta 2160p), texturas 512px ARGB y anisotropía 16x",
        resolutionScale = 1.45f,
        maxLongSidePx = 3840,
        textureSize = 512,
        useHighColorTextures = true,
        trilinearMipmaps = true,
        anisotropy = 16f,
        enableSpecular = true,
        enableShadows = true,
        enableSparks = true
    )
}

enum class WeaponSkin(
    val title: String,
    val tag: String,
    val bodyColor: FloatArray,
    val accentColor: FloatArray,
    val specBoost: Float
) {
    ORIGINAL(
        title = "Original",
        tag = "CLÁSICA",
        bodyColor = floatArrayOf(0f, 0f, 0f),
        accentColor = floatArrayOf(0f, 0f, 0f),
        specBoost = 0f
    ),
    ASIIMOV(
        title = "Asiimov",
        tag = "CIENCIA FICCIÓN",
        bodyColor = floatArrayOf(0.95f, 0.96f, 0.98f),
        accentColor = floatArrayOf(1.0f, 0.42f, 0.05f),
        specBoost = 0.22f
    ),
    DRAGON_LORE(
        title = "Dragon Lore",
        tag = "MÍTICA",
        bodyColor = floatArrayOf(0.92f, 0.72f, 0.16f),
        accentColor = floatArrayOf(0.18f, 0.26f, 0.16f),
        specBoost = 0.28f
    ),
    HYPER_BEAST(
        title = "Hyper Beast",
        tag = "NEÓN",
        bodyColor = floatArrayOf(0.12f, 0.84f, 0.90f),
        accentColor = floatArrayOf(0.92f, 0.16f, 0.58f),
        specBoost = 0.25f
    ),
    PRINTSTREAM(
        title = "Printstream",
        tag = "PERLADO",
        bodyColor = floatArrayOf(0.93f, 0.94f, 0.99f),
        accentColor = floatArrayOf(0.14f, 0.16f, 0.22f),
        specBoost = 0.30f
    ),
    TRICOLOR_VNZL(
        title = "Tricolor VNZL",
        tag = "ESPECIAL",
        bodyColor = floatArrayOf(0.95f, 0.76f, 0.12f),
        accentColor = floatArrayOf(0.12f, 0.34f, 0.86f),
        specBoost = 0.22f
    )
}

enum class EmoteType(val title: String, val tag: String) {
    VICTORIA("Victoria", "VICTORIA"),
    KAMEHAMEHA("Ki Blast", "DBZ"),
    DOMINIO("Dominio", "JJK"),
    GALOPE("Baile Uma", "UMA"),
    SALUDO_TACTICO("Saludo", "TÁCTICO"),
    SUPER_SAIYAJIN("Aura SSJ", "DBZ"),
    FLEX_CHAMPION("Fuerza", "FLEX"),
    INSPECCION_ARMA("Lucir Arma", "SKIN"),
    BAILE_TACTICO("Breakdance", "BAILE")
}

enum class OrientationMode(val title: String) {
    HORIZONTAL("Horizontal (Recomendado)"),
    AUTO("Automático")
}

data class PlayerSettings(
    val lookSensitivity: Float = 1.0f,
    val autoFire: Boolean = false,
    val soundVolume: Float = 0.85f,
    val fov: Float = 72f,
    val crosshairColorIndex: Int = 0,
    val showFps: Boolean = true,
    val difficulty: BotDifficulty = BotDifficulty.OPERADOR,
    val selectedMap: MapId = MapId.GM_CONSTRUCT,
    val selectedMode: GameMode = GameMode.TEAM_DEATHMATCH,
    val preferredPrimary: WeaponId = WeaponId.AK47,
    val preferredSecondary: WeaponId = WeaponId.DEAGLE,
    val preferredMelee: WeaponId = WeaponId.KNIFE,
    val selectedCharacter: CharacterId = CharacterId.CHAVEZ,
    val selectedWeaponSkin: WeaponSkin = WeaponSkin.ASIIMOV,
    val selectedEmote: EmoteType = EmoteType.VICTORIA,
    val graphicsQuality: GraphicsQuality = GraphicsQuality.ALTA,
    val orientationMode: OrientationMode = OrientationMode.HORIZONTAL
)

data class CareerStats(
    val totalKills: Int = 0,
    val totalHeadshots: Int = 0,
    val totalDeaths: Int = 0,
    val matchesPlayed: Int = 0,
    val matchesWon: Int = 0
) {
    val kdRatio: Float
        get() = if (totalDeaths == 0) totalKills.toFloat() else totalKills.toFloat() / totalDeaths.toFloat()
}

data class KillFeedEntry(
    val id: Long,
    val killerName: String,
    val victimName: String,
    val weaponShortName: String,
    val isHeadshot: Boolean,
    val killerIsAlly: Boolean,
    val victimIsAlly: Boolean,
    val timestampMs: Long
)

data class MinimapBlip(
    val x: Float,
    val z: Float,
    val isAlly: Boolean,
    val isAlive: Boolean,
    val isRevealed: Boolean
)

data class PowerOrbBlip(
    val x: Float,
    val z: Float,
    val power: AnimePower
)

data class ZoneHudStatus(
    val label: String,
    val ownerTeam: Int, // 1 = Ally, -1 = Enemy, 0 = Neutral
    val progress: Float
)

data class ScoreboardRow(
    val id: String,
    val name: String,
    val characterName: String,
    val isPlayer: Boolean,
    val isAlly: Boolean,
    val kills: Int,
    val deaths: Int,
    val headshots: Int,
    val isAlive: Boolean
)

data class HudState(
    val health: Int = 100,
    val maxHealth: Int = 100,
    val armor: Int = 50,
    val cash: Int = 1200,
    val ammoInMag: Int = 30,
    val reserveAmmo: Int = 90,
    val activeSlot: WeaponSlot = WeaponSlot.PRIMARY,
    val primaryWeapon: WeaponSpec = WeaponCatalog.byId(WeaponId.AK47),
    val secondaryWeapon: WeaponSpec = WeaponCatalog.byId(WeaponId.DEAGLE),
    val meleeWeapon: WeaponSpec = WeaponCatalog.byId(WeaponId.KNIFE),
    val isReloading: Boolean = false,
    val reloadProgress: Float = 0f,
    val isAds: Boolean = false,
    val isScoped: Boolean = false,
    val isCrouching: Boolean = false,
    val crosshairSpread: Float = 0f,
    val aimingAtEnemy: Boolean = false,
    val hitmarkerAlpha: Float = 0f,
    val hitmarkerHeadshot: Boolean = false,
    val lastDamageDealt: Int = 0,
    val damageFlashAlpha: Float = 0f,
    val damageDirectionAngle: Float? = null,
    val grenadesLeft: Int = 1,
    val killStreak: Int = 0,
    val uavReady: Boolean = false,
    val uavActiveSeconds: Int = 0,
    val readyPower: AnimePower? = null,
    val activePower: AnimePower? = null,
    val activePowerSeconds: Float = 0f,
    val activePowerProgress: Float = 0f,
    val allyScore: Int = 0,
    val enemyScore: Int = 0,
    val roundNumber: Int = 1,
    val gunGameTier: Int = 1,
    val timeRemainingSec: Int = 180,
    val buyPhaseSeconds: Int = 0,
    val roundBannerText: String? = null,
    val playerAlive: Boolean = true,
    val respawnSeconds: Float = 0f,
    val matchEnded: Boolean = false,
    val matchVictory: Boolean = false,
    val playerKills: Int = 0,
    val playerDeaths: Int = 0,
    val playerHeadshots: Int = 0,
    val fps: Int = 60,
    val frameTimeMs: Float = 16.6f,
    val isInspecting: Boolean = false,
    val killFeed: List<KillFeedEntry> = emptyList(),
    val minimapBlips: List<MinimapBlip> = emptyList(),
    val powerOrbBlips: List<PowerOrbBlip> = emptyList(),
    val dominationZones: List<ZoneHudStatus> = emptyList(),
    val playerPosX: Float = 0f,
    val playerPosZ: Float = 0f,
    val playerYawRad: Float = 0f,
    val scoreboard: List<ScoreboardRow> = emptyList(),
    val activeMapId: MapId = MapId.DUST_ARENA,
    val activeMode: GameMode = GameMode.TEAM_DEATHMATCH,
    val stormRadius: Float = 0f,
    val stormCenterX: Float = 0f,
    val stormCenterZ: Float = 0f,
    val brAliveCount: Int = 0,
    val brTotalCount: Int = 0,
    val activeCinematic: PowerCinematicState? = null,
    val isSliding: Boolean = false,
    val slideCooldownFraction: Float = 0f,
    val armorPlates: Int = 2,
    val isPlatingArmor: Boolean = false,
    val plateProgress: Float = 0f,
    val bloodFrenzyActive: Boolean = false,
    val combatCalloutText: String? = null,
    val animState: CharacterAnimState = CharacterAnimState.IDLE
)
