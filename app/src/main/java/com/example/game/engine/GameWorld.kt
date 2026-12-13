package com.example.game.engine

import com.example.data.multiplayer.ActiveMultiplayerSession
import com.example.data.multiplayer.RemoteCombatantSnapshot
import com.example.game.audio.SoundEngine
import com.example.game.model.AnimePower
import com.example.game.model.BotDifficulty
import com.example.game.model.CharacterAnimState
import com.example.game.model.CharacterId
import com.example.game.model.CharacterRoster
import com.example.game.model.CharacterSpec
import com.example.game.model.CharacterVoiceHelper
import com.example.game.model.GameMode
import com.example.game.model.GraphicsQuality
import com.example.game.model.HudState
import com.example.game.model.KillFeedEntry
import com.example.game.model.MapId
import com.example.game.model.MinimapBlip
import com.example.game.model.PlayerSettings
import com.example.game.model.PowerCinematicState
import com.example.game.model.PowerOrbBlip
import com.example.game.model.ScoreboardRow
import com.example.game.model.WeaponCatalog
import com.example.game.model.WeaponId
import com.example.game.model.WeaponSkin
import com.example.game.model.WeaponSlot
import com.example.game.model.WeaponSpec
import com.example.game.model.ZoneHudStatus
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class GameWorld(
    private val mapId: MapId,
    private val mode: GameMode,
    private val difficulty: BotDifficulty,
    private val initialSettings: PlayerSettings,
    private val soundEngine: SoundEngine
) {
    val mapData: GameMapData = MapLibrary.getMap(mapId)
    val playerCharacter = CharacterRoster.byId(initialSettings.selectedCharacter)
    val gameMode: GameMode get() = mode

    private val isFreeForAllLike: Boolean
        get() = !mode.isTeamBased

    private val gunGameLadder = listOf(
        WeaponId.GLOCK,
        WeaponId.USPS,
        WeaponId.PYTHON,
        WeaponId.DEAGLE,
        WeaponId.MP5,
        WeaponId.P90,
        WeaponId.SPAS12,
        WeaponId.FAMAS,
        WeaponId.AK47,
        WeaponId.AWP,
        initialSettings.preferredMelee
    )

    var playerX = 0f
    var playerY = 0f
    var playerZ = 24f
    var playerVx = 0f
    var playerVy = 0f
    var playerVz = 0f
    var playerYawRad = PI.toFloat()
    var playerPitchRad = 0f
    var isGrounded = true
    var isCrouching = false
    var playerAlive = true
    var respawnTimer = 0f

    var health = 100
    var armor = 50
    var cash = if (mode == GameMode.TACTICAL_ROUNDS) 1000 else 2500

    var primaryWeapon: WeaponSpec = WeaponCatalog.byId(initialSettings.preferredPrimary)
    var secondaryWeapon: WeaponSpec = WeaponCatalog.byId(initialSettings.preferredSecondary)
    val meleeWeapon: WeaponSpec = WeaponCatalog.byId(initialSettings.preferredMelee)
    var activeSlot: WeaponSlot = WeaponSlot.PRIMARY

    private val magAmmo = mutableMapOf<WeaponSlot, Int>()
    private val reserveAmmo = mutableMapOf<WeaponSlot, Int>()

    var worldTime = 0f
    var fireCooldown = 0f
    var isReloading = false
    var reloadElapsed = 0f
    var equipAnimTimer = 0f
    val equipAnimDuration = 0.36f
    var boltActionTimer = 0f
    val boltActionDuration = 0.68f
    var slideKickTimer = 0f
    var meleeSlashTimer = 0f
    val meleeSlashDuration = 0.26f
    var inspectTimer = 0f
    val inspectDuration = 3.2f
    var recoilKickPitch = 0f
    var recoilKickBack = 0f
    var muzzleFlashTimer = 0f
    var adsBlend = 0f
    var walkBobPhase = 0f
    var walkSpeedFactor = 0f
    var grenadesLeft = 1
    var killStreak = 0
    var uavActiveTimer = 0f

    // Blood Strike Tactical Mechanics State
    var armorPlates = 2
    private val maxArmorPlates = 3
    var isPlatingArmor = false
    var plateElapsed = 0f
    private val plateDuration = 1.05f
    var slideTimer = 0f
    var slideCooldownTimer = 0f
    private var slideDirX = 0f
    private var slideDirZ = 0f
    var bloodFrenzyTimer = 0f
    var combatCalloutText: String? = null
    private var combatCalloutTimer = 0f

    // Anime Powers & Cinematic State
    var readyPower: AnimePower? = null
    var activePower: AnimePower? = null
    var activePowerTimer = 0f
    var activeCinematic: PowerCinematicState? = null
    private var cinematicTimer = 0f
    private val cinematicDuration = 1.35f
    @Volatile var onPowerCast: ((CharacterSpec, AnimePower) -> Unit)? = null
    @Volatile var multiplayerSession: ActiveMultiplayerSession? = null
    private var bannerTimer = 3.2f

    // Battle Royale Storm State
    var stormCenterX = 0f
    var stormCenterZ = 0f
    private val initialStormRadius = max(mapData.halfWidth, mapData.halfDepth) * 1.30f
    var stormRadius = initialStormRadius
    private var stormTickAccum = 0f

    // Mode-specific state
    var gunGameTier = 0
    var dominationTickAccum = 0f
    var waveTransitionTimer = 0f

    @Volatile var inputMoveX = 0f
    @Volatile var inputMoveY = 0f
    @Volatile var inputFireHeld = false
    @Volatile var inputAdsHeld = false
    @Volatile var lookSensitivity = initialSettings.lookSensitivity
    @Volatile var baseFov = initialSettings.fov
    @Volatile var autoFireEnabled = initialSettings.autoFire
    @Volatile var graphicsQuality: GraphicsQuality = initialSettings.graphicsQuality
    @Volatile var weaponSkin: WeaponSkin = initialSettings.selectedWeaponSkin

    private var semiAutoReleased = true

    var allyScore = 0
    var enemyScore = 0
    var roundNumber = 1
    var matchTimer = when (mode) {
        GameMode.TACTICAL_ROUNDS -> 120f
        GameMode.ZOMBIE_HORDE -> 300f
        else -> 240f
    }
    var buyPhaseTimer = if (mode == GameMode.TACTICAL_ROUNDS) 7f else 0f
    var roundOverTimer = 0f
    var roundBannerText: String? = null
    var matchEnded = false
    var matchVictory = false

    var playerKills = 0
    var playerDeaths = 0
    var playerHeadshots = 0

    var hitmarkerTimer = 0f
    var hitmarkerHeadshot = false
    var lastDamageDealt = 0
    var damageFlashTimer = 0f
    var damageDirectionAngle: Float? = null
    var aimingAtEnemy = false
    var currentFps = 60
    var currentFrameTimeMs = 16.6f

    val bots = mutableListOf<BotAgent>()
    val tracers = mutableListOf<BulletTracer>()
    val energyBeams = mutableListOf<EnergyBeamEffect>()
    val sparks = mutableListOf<ImpactSpark>()
    val shellCasings = mutableListOf<ShellCasingEntity>()
    val grenades = mutableListOf<GrenadeEntity>()
    val explosions = mutableListOf<ExplosionEffect>()
    val pickups = mutableListOf<PickupEntity>()
    val powerOrbs = mutableListOf<PowerOrbEntity>()
    val captureZones = mutableListOf<CaptureZoneEntity>()
    private val killFeed = mutableListOf<KillFeedEntry>()
    private var killFeedSeq = 1L

    private val rng = Random(System.currentTimeMillis())

    val currentWeapon: WeaponSpec
        get() = when (activeSlot) {
            WeaponSlot.PRIMARY -> primaryWeapon
            WeaponSlot.SECONDARY -> secondaryWeapon
            WeaponSlot.MELEE -> meleeWeapon
        }

    val currentEyeHeight: Float
        get() = when {
            slideTimer > 0f -> 0.92f
            isCrouching -> 1.12f
            else -> 1.65f
        }

    val currentFov: Float
        get() {
            val base = if (adsBlend > 0.05f) {
                val weaponFov = currentWeapon.adsZoomFov
                baseFov + (weaponFov - baseFov) * adsBlend
            } else {
                baseFov
            }
            val cinematicPunch = if (cinematicTimer > 0.85f) {
                ((cinematicTimer - 0.85f) / 0.50f) * -7.5f
            } else 0f
            return (base + cinematicPunch).coerceIn(16f, 95f)
        }

    init {
        initMatch()
    }

    private fun startingAnimePowerForCharacter(): AnimePower? = when (playerCharacter.id) {
        CharacterId.GOJO -> AnimePower.VACIO_PURPURA
        CharacterId.SUKUNA, CharacterId.ETHAN_ZERO -> AnimePower.SANTUARIO_MALDITO
        CharacterId.GOKU, CharacterId.NARUTO -> AnimePower.KAMEHAMEHA
        CharacterId.VEGETA, CharacterId.LUFFY -> AnimePower.SUPER_SAIYAJIN
        CharacterId.GOLD_SHIP,
        CharacterId.TOKAI_TEIO,
        CharacterId.MAMBO_UMA,
        CharacterId.RONALDO,
        CharacterId.MESSI -> AnimePower.TURBO_UMAMUSUME
        else -> null
    }

    private fun initMatch() {
        bots.clear()
        pickups.clear()
        powerOrbs.clear()
        captureZones.clear()

        mapData.pickups.forEach { p ->
            pickups += PickupEntity(p.x, p.z, p.isArmor, active = true, respawnTimer = 0f)
        }

        spawnPowerOrbsOnMap()
        if (mode == GameMode.DOMINATION) {
            spawnDominationZones()
        }

        readyPower = startingAnimePowerForCharacter()

        when (mode) {
            GameMode.BATTLE_ROYALE_ONLINE,
            GameMode.BATTLE_ROYALE_SOLO,
            GameMode.BATTLE_ROYALE_SQUADS -> {
                primaryWeapon = WeaponCatalog.byId(initialSettings.preferredPrimary)
                secondaryWeapon = WeaponCatalog.byId(initialSettings.preferredSecondary)
                activeSlot = WeaponSlot.PRIMARY
                armor = 75
                cash = 4000
                val brMsg = when (mode) {
                    GameMode.BATTLE_ROYALE_ONLINE -> "BATTLE ROYALE EN LÍNEA • ¡ÚLTIMO EN PIE GANA!"
                    GameMode.BATTLE_ROYALE_SQUADS -> "BR EN EQUIPO • ¡DESPLIEGUE DE ESCUADRÓN!"
                    else -> "BATTLE ROYALE SOLO • ¡SOBREVIVE A LA TORMENTA!"
                }
                showBanner(brMsg, 3.8f)
            }
            GameMode.ONLINE_MULTIPLAYER -> {
                primaryWeapon = WeaponCatalog.byId(initialSettings.preferredPrimary)
                secondaryWeapon = WeaponCatalog.byId(initialSettings.preferredSecondary)
                activeSlot = WeaponSlot.PRIMARY
                armor = 50
                cash = 3500
                showBanner("MULTIJUGADOR EN VIVO • SALA ACTIVA", 3.2f)
            }
            GameMode.LOCAL_WIFI_MULTIPLAYER -> {
                primaryWeapon = WeaponCatalog.byId(initialSettings.preferredPrimary)
                secondaryWeapon = WeaponCatalog.byId(initialSettings.preferredSecondary)
                activeSlot = WeaponSlot.PRIMARY
                armor = 50
                cash = 3500
                showBanner("MULTIJUGADOR WI-FI LOCAL • ¡A COMBATIR!", 3.2f)
            }
            GameMode.TACTICAL_ROUNDS -> {
                primaryWeapon = WeaponCatalog.byId(WeaponId.MP5)
                secondaryWeapon = WeaponCatalog.byId(WeaponId.GLOCK)
                activeSlot = WeaponSlot.SECONDARY
                armor = 0
                cash = 1000
                showBanner("RONDA 1 • FASE DE COMPRA", 4.0f)
            }
            GameMode.GUN_GAME -> {
                gunGameTier = 0
                val firstId = gunGameLadder[0]
                secondaryWeapon = WeaponCatalog.byId(firstId)
                primaryWeapon = WeaponCatalog.byId(WeaponId.AK47)
                activeSlot = WeaponSlot.SECONDARY
                armor = 50
                cash = 2000
                showBanner("CARRERA DE ARMAS • NIVEL 1/${gunGameLadder.size}", 3.5f)
            }
            GameMode.SNIPER_DUEL -> {
                val sniperId = if (initialSettings.preferredPrimary == WeaponId.BARRETT50) WeaponId.BARRETT50 else WeaponId.AWP
                primaryWeapon = WeaponCatalog.byId(sniperId)
                secondaryWeapon = WeaponCatalog.byId(WeaponId.PYTHON)
                activeSlot = WeaponSlot.PRIMARY
                armor = 50
                cash = 3500
                showBanner("DUELO DE FRANCOTIRADORES • ¡A LA CABEZA!", 3.5f)
            }
            GameMode.DOMINATION -> {
                primaryWeapon = WeaponCatalog.byId(initialSettings.preferredPrimary)
                secondaryWeapon = WeaponCatalog.byId(initialSettings.preferredSecondary)
                activeSlot = WeaponSlot.PRIMARY
                armor = 50
                cash = 3500
                showBanner("DOMINACIÓN • ¡CAPTURA LAS ZONAS A, B Y C!", 3.8f)
            }
            GameMode.ZOMBIE_HORDE -> {
                primaryWeapon = WeaponCatalog.byId(initialSettings.preferredPrimary)
                secondaryWeapon = WeaponCatalog.byId(initialSettings.preferredSecondary)
                activeSlot = WeaponSlot.PRIMARY
                armor = 75
                cash = 4000
                roundNumber = 1
                showBanner("HORDA MALDITA • OLEADA 1/${mode.targetScore}", 3.8f)
            }
            GameMode.TEAM_DEATHMATCH -> {
                primaryWeapon = WeaponCatalog.byId(initialSettings.preferredPrimary)
                secondaryWeapon = WeaponCatalog.byId(initialSettings.preferredSecondary)
                activeSlot = WeaponSlot.PRIMARY
                armor = 50
                cash = 3500
                showBanner("DUELO POR EQUIPOS • ¡A COMBATIR!", 3.2f)
            }
            GameMode.FREE_FOR_ALL -> {
                primaryWeapon = WeaponCatalog.byId(initialSettings.preferredPrimary)
                secondaryWeapon = WeaponCatalog.byId(initialSettings.preferredSecondary)
                activeSlot = WeaponSlot.PRIMARY
                armor = 50
                cash = 3500
                showBanner("TODOS CONTRA TODOS • SIN ALIADOS", 3.2f)
            }
        }

        refillAllAmmo()
        spawnPlayer()
        spawnInitialBots()
    }

    private fun spawnPowerOrbsOnMap() {
        val powers = AnimePower.entries
        val waypoints = mapData.waypoints
        val desiredCount = min(10, waypoints.size)
        val step = (waypoints.size.toFloat() / desiredCount).coerceAtLeast(1f)
        for (i in 0 until desiredCount) {
            val wpIdx = ((i * step).toInt()).coerceIn(0, waypoints.lastIndex)
            val (wx, wz) = waypoints[wpIdx]
            powerOrbs += PowerOrbEntity(
                x = wx,
                z = wz,
                power = powers[i % powers.size],
                active = true,
                respawnTimer = 0f
            )
        }
    }

    private fun spawnDominationZones() {
        val targetDist = (mapData.halfDepth * 0.42f).coerceIn(11f, 19f)
        val wpA = mapData.waypoints.minByOrNull { abs(it.second - targetDist) + abs(it.first) } ?: (0f to targetDist)
        val wpB = mapData.waypoints.minByOrNull { abs(it.first) + abs(it.second) } ?: (0f to 0f)
        val wpC = mapData.waypoints.minByOrNull { abs(it.second + targetDist) + abs(it.first) } ?: (0f to -targetDist)
        captureZones += CaptureZoneEntity("A", wpA.first, wpA.second, ownerTeam = 0, progress = 0f)
        captureZones += CaptureZoneEntity("B", wpB.first, wpB.second, ownerTeam = 0, progress = 0f)
        captureZones += CaptureZoneEntity("C", wpC.first, wpC.second, ownerTeam = 0, progress = 0f)
    }

    private fun showBanner(text: String, durationSec: Float = 3.0f) {
        roundBannerText = text
        bannerTimer = durationSec
    }

    private fun refillAllAmmo() {
        magAmmo[WeaponSlot.PRIMARY] = primaryWeapon.magSize
        reserveAmmo[WeaponSlot.PRIMARY] = primaryWeapon.reserveAmmo
        magAmmo[WeaponSlot.SECONDARY] = secondaryWeapon.magSize
        reserveAmmo[WeaponSlot.SECONDARY] = secondaryWeapon.reserveAmmo
        magAmmo[WeaponSlot.MELEE] = 0
        reserveAmmo[WeaponSlot.MELEE] = 0
    }

    private fun spawnPlayer() {
        val allySpawns = mapData.spawns.filter { it.isAlly }
        val spawn = if (isFreeForAllLike) mapData.spawns.random(rng) else allySpawns.first()
        playerX = spawn.x
        playerY = spawn.y
        playerZ = spawn.z
        playerVx = 0f
        playerVy = 0f
        playerVz = 0f
        playerYawRad = Math.toRadians(spawn.yawDeg.toDouble()).toFloat()
        playerPitchRad = 0f
        health = 100
        if (mode != GameMode.TACTICAL_ROUNDS) armor = 50
        playerAlive = true
        isReloading = false
        reloadElapsed = 0f
        equipAnimTimer = equipAnimDuration
        boltActionTimer = 0f
        slideKickTimer = 0f
        meleeSlashTimer = 0f
        grenadesLeft = 1
        armorPlates = 2
        isPlatingArmor = false
        plateElapsed = 0f
        slideTimer = 0f
        slideCooldownTimer = 0f
        bloodFrenzyTimer = 0f
        combatCalloutText = null
        combatCalloutTimer = 0f
    }

    private fun spawnInitialBots() {
        val rosterPool = CharacterRoster.all
            .filter { it.id != playerCharacter.id }
            .shuffled(rng)
            .toMutableList()
        var rosterCursor = 0
        fun nextCharacter() = rosterPool[rosterCursor++ % rosterPool.size]

        val botWeapons = when (mode) {
            GameMode.SNIPER_DUEL -> listOf(WeaponCatalog.byId(WeaponId.AWP), WeaponCatalog.byId(WeaponId.BARRETT50))
            GameMode.GUN_GAME -> listOf(WeaponCatalog.byId(WeaponId.GLOCK), WeaponCatalog.byId(WeaponId.MP5))
            else -> listOf(
                WeaponCatalog.byId(WeaponId.AK47),
                WeaponCatalog.byId(WeaponId.M4A1),
                WeaponCatalog.byId(WeaponId.FAMAS),
                WeaponCatalog.byId(WeaponId.SCAR_L),
                WeaponCatalog.byId(WeaponId.MP5),
                WeaponCatalog.byId(WeaponId.P90),
                WeaponCatalog.byId(WeaponId.SPAS12)
            )
        }

        if (mode.isBattleRoyale) {
            val spawns = mapData.spawns.shuffled(rng)
            if (mode == GameMode.BATTLE_ROYALE_SQUADS) {
                for (i in 0 until 3) {
                    val sp = spawns[i % spawns.size]
                    val charSpec = nextCharacter()
                    bots += BotAgent(
                        id = "br_ally_$i",
                        name = charSpec.name,
                        character = charSpec,
                        isAlly = true,
                        x = sp.x, y = 0f, z = sp.z,
                        yawRad = Math.toRadians(sp.yawDeg.toDouble()).toFloat(),
                        weapon = botWeapons[i % botWeapons.size],
                        waypointIndex = rng.nextInt(mapData.waypoints.size),
                        botPowerCooldown = 6f + i * 3.5f
                    )
                }
                for (i in 0 until 12) {
                    val wp = mapData.waypoints[(i * 3) % mapData.waypoints.size]
                    val charSpec = nextCharacter()
                    bots += BotAgent(
                        id = "br_enemy_$i",
                        name = charSpec.name,
                        character = charSpec,
                        isAlly = false,
                        x = wp.first, y = 0f, z = wp.second,
                        yawRad = rng.nextFloat() * 6.28f,
                        weapon = botWeapons[i % botWeapons.size],
                        waypointIndex = rng.nextInt(mapData.waypoints.size),
                        botPowerCooldown = 11f + i * 2.5f
                    )
                }
            } else {
                val botCount = if (mode.isOnlineMode) 8 else 15
                for (i in 0 until botCount) {
                    val wp = mapData.waypoints[(i * 2) % mapData.waypoints.size]
                    val charSpec = nextCharacter()
                    bots += BotAgent(
                        id = "br_solo_$i",
                        name = charSpec.name,
                        character = charSpec,
                        isAlly = false,
                        x = wp.first, y = 0f, z = wp.second,
                        yawRad = rng.nextFloat() * 6.28f,
                        weapon = botWeapons[i % botWeapons.size],
                        waypointIndex = rng.nextInt(mapData.waypoints.size),
                        botPowerCooldown = 12f + i * 3f
                    )
                }
            }
        } else if (isFreeForAllLike) {
            val spawns = mapData.spawns.shuffled(rng)
            for (i in 0 until 7) {
                val sp = spawns[(i + 1) % spawns.size]
                val charSpec = nextCharacter()
                bots += BotAgent(
                    id = "bot_ffa_$i",
                    name = charSpec.name,
                    character = charSpec,
                    isAlly = false,
                    x = sp.x,
                    y = 0f,
                    z = sp.z,
                    yawRad = Math.toRadians(sp.yawDeg.toDouble()).toFloat(),
                    weapon = botWeapons[i % botWeapons.size],
                    waypointIndex = rng.nextInt(mapData.waypoints.size),
                    botPowerCooldown = 12f + i * 2.5f
                )
            }
        } else if (mode == GameMode.ZOMBIE_HORDE) {
            val allySpawns = mapData.spawns.filter { it.isAlly }
            for (i in 0 until 2) {
                val sp = allySpawns[(i + 1) % allySpawns.size]
                val charSpec = nextCharacter()
                bots += BotAgent(
                    id = "bot_ally_$i",
                    name = charSpec.name,
                    character = charSpec,
                    isAlly = true,
                    x = sp.x,
                    y = 0f,
                    z = sp.z,
                    yawRad = Math.toRadians(sp.yawDeg.toDouble()).toFloat(),
                    weapon = WeaponCatalog.byId(WeaponId.M4A1),
                    waypointIndex = rng.nextInt(mapData.waypoints.size),
                    botPowerCooldown = 8f + i * 4f
                )
            }
            spawnZombieWave(wave = 1)
        } else {
            val allySpawns = mapData.spawns.filter { it.isAlly }
            val enemySpawns = mapData.spawns.filter { !it.isAlly }
            val allyCount = if (mode.isOnlineMode || mode.isLocalWifiMode) 2 else 4
            val enemyCount = if (mode.isOnlineMode || mode.isLocalWifiMode) 3 else 5

            for (i in 0 until allyCount) {
                val sp = allySpawns[(i + 1) % allySpawns.size]
                val charSpec = nextCharacter()
                bots += BotAgent(
                    id = "bot_ally_$i",
                    name = charSpec.name,
                    character = charSpec,
                    isAlly = true,
                    x = sp.x,
                    y = 0f,
                    z = sp.z,
                    yawRad = Math.toRadians(sp.yawDeg.toDouble()).toFloat(),
                    weapon = botWeapons[i % botWeapons.size],
                    waypointIndex = rng.nextInt(mapData.waypoints.size),
                    botPowerCooldown = 7f + i * 4.5f
                )
            }

            for (i in 0 until enemyCount) {
                val sp = enemySpawns[i % enemySpawns.size]
                val charSpec = nextCharacter()
                bots += BotAgent(
                    id = "bot_enemy_$i",
                    name = charSpec.name,
                    character = charSpec,
                    isAlly = false,
                    x = sp.x,
                    y = 0f,
                    z = sp.z,
                    yawRad = Math.toRadians(sp.yawDeg.toDouble()).toFloat(),
                    weapon = botWeapons[(i + 2) % botWeapons.size],
                    waypointIndex = rng.nextInt(mapData.waypoints.size),
                    botPowerCooldown = 10f + i * 4f
                )
            }
        }
    }

    private fun spawnZombieWave(wave: Int) {
        bots.removeAll { !it.isAlly }
        val enemySpawns = mapData.spawns.filter { !it.isAlly }
        val count = 5 + wave * 2
        val cursePool = listOf(
            CharacterRoster.byId(CharacterId.SUKUNA),
            CharacterRoster.byId(CharacterId.GOJO),
            CharacterRoster.byId(CharacterId.VEGETA)
        )
        val zombieKnife = WeaponCatalog.byId(WeaponId.KNIFE).copy(damage = 18 + wave * 3, range = 2.4f, fireRateMs = 650)
        for (i in 0 until count) {
            val sp = enemySpawns[i % enemySpawns.size]
            val c = cursePool[i % cursePool.size]
            bots += BotAgent(
                id = "zombie_${wave}_$i",
                name = "Maldición #${i + 1}",
                character = c,
                isAlly = false,
                x = sp.x + rng.nextFloat() * 2f - 1f,
                y = 0f,
                z = sp.z + rng.nextFloat() * 2f - 1f,
                yawRad = 0f,
                health = 90 + wave * 22,
                armor = 0,
                weapon = zombieKnife,
                waypointIndex = rng.nextInt(mapData.waypoints.size),
                isZombie = true
            )
        }
    }

    fun applyLookDelta(dxPx: Float, dyPx: Float) {
        if (!playerAlive || matchEnded) return
        val adsScale = if (adsBlend > 0.3f && currentWeapon.hasScopeOverlay) 0.40f else if (adsBlend > 0.3f) 0.72f else 1.0f
        val factor = 0.0028f * lookSensitivity * adsScale
        playerYawRad -= dxPx * factor
        playerPitchRad = (playerPitchRad - dyPx * factor).coerceIn(-1.42f, 1.42f)
    }

    fun triggerJump() {
        if (playerAlive && isGrounded && !matchEnded) {
            val jumpBoost = if (activePower == AnimePower.TURBO_UMAMUSUME) 1.38f else 1.0f
            playerVy = 6.3f * jumpBoost
            isGrounded = false
            isCrouching = false
        }
    }

    fun toggleCrouch() {
        if (playerAlive && !matchEnded) {
            isCrouching = !isCrouching
            if (isCrouching) slideTimer = 0f
        }
    }

    fun triggerSlide() {
        if (!playerAlive || matchEnded || !isGrounded || slideTimer > 0f || slideCooldownTimer > 0f) return
        val fx = sin(playerYawRad)
        val fz = cos(playerYawRad)
        val rx = -fz
        val rz = fx
        val mag = sqrt(inputMoveX * inputMoveX + inputMoveY * inputMoveY)
        val dirX: Float
        val dirZ: Float
        if (mag > 0.2f) {
            val nx = inputMoveX / mag
            val ny = inputMoveY / mag
            val wx = fx * ny + rx * nx
            val wz = fz * ny + rz * nx
            val wLen = sqrt(wx * wx + wz * wz).coerceAtLeast(1e-4f)
            dirX = wx / wLen
            dirZ = wz / wLen
        } else {
            dirX = fx
            dirZ = fz
        }
        slideDirX = dirX
        slideDirZ = dirZ
        slideTimer = 0.55f
        slideCooldownTimer = 1.25f
        isCrouching = false
        inspectTimer = 0f
        soundEngine.playSlide()
    }

    fun triggerArmorPlate() {
        if (!playerAlive || matchEnded || isPlatingArmor || armorPlates <= 0 || armor >= 100) return
        isPlatingArmor = true
        plateElapsed = 0f
        inputAdsHeld = false
        inspectTimer = 0f
        soundEngine.playReload()
    }

    fun switchSlot(slot: WeaponSlot) {
        if (!playerAlive || activeSlot == slot) return
        isReloading = false
        reloadElapsed = 0f
        inspectTimer = 0f
        boltActionTimer = 0f
        slideKickTimer = 0f
        meleeSlashTimer = 0f
        equipAnimTimer = equipAnimDuration
        semiAutoReleased = true
        if (slot == WeaponSlot.MELEE) fireCooldown = 0f
        activeSlot = slot
        inputAdsHeld = false
    }

    fun triggerInspect() {
        if (playerAlive && !isReloading && !inputAdsHeld && !matchEnded) {
            inspectTimer = if (inspectTimer > 0f) 0f else inspectDuration
        }
    }

    fun triggerReload() {
        if (!playerAlive || isReloading || activeSlot == WeaponSlot.MELEE) return
        val curMag = magAmmo[activeSlot] ?: 0
        val res = reserveAmmo[activeSlot] ?: 0
        if (curMag < currentWeapon.magSize && res > 0) {
            isReloading = true
            reloadElapsed = 0f
            inspectTimer = 0f
            inputAdsHeld = false
            soundEngine.playReload()
        }
    }

    fun throwGrenade() {
        if (!playerAlive || matchEnded || grenadesLeft <= 0) return
        grenadesLeft--
        val pitch = playerPitchRad + 0.18f
        val dirX = cos(pitch) * sin(playerYawRad)
        val dirY = sin(pitch)
        val dirZ = cos(pitch) * cos(playerYawRad)
        val speed = 15.5f
        grenades += GrenadeEntity(
            x = playerX + dirX * 0.6f,
            y = playerY + currentEyeHeight - 0.15f,
            z = playerZ + dirZ * 0.6f,
            vx = dirX * speed + playerVx * 0.3f,
            vy = dirY * speed + 2.2f,
            vz = dirZ * speed + playerVz * 0.3f,
            fuseTimer = 1.65f,
            ownerIsPlayer = true,
            ownerIsAlly = true,
            ownerName = playerCharacter.name
        )
    }

    fun activateUav() {
        if (killStreak >= 3 && uavActiveTimer <= 0f && !matchEnded) {
            killStreak = 0
            uavActiveTimer = 16f
            soundEngine.playUav()
        }
    }

    fun triggerPowerCinematicAndVoice(
        caster: CharacterSpec,
        power: AnimePower,
        isAlly: Boolean
    ) {
        val phrase = CharacterVoiceHelper.powerCalloutText(caster, power)
        cinematicTimer = cinematicDuration
        activeCinematic = PowerCinematicState(
            power = power,
            casterCharacterId = caster.id,
            casterName = caster.name,
            casterPhrase = phrase,
            progress = 0f,
            isAlly = isAlly
        )
        onPowerCast?.invoke(caster, power)
    }

    fun buildLocalCombatantSnapshot(
        playerId: String,
        displayName: String,
        teamSide: Int
    ): RemoteCombatantSnapshot {
        return RemoteCombatantSnapshot(
            playerId = playerId,
            displayName = displayName,
            characterId = playerCharacter.id,
            weaponId = currentWeapon.id,
            teamSide = teamSide,
            posX = playerX,
            posY = playerY,
            posZ = playerZ,
            yawRad = playerYawRad,
            hp = health,
            kills = playerKills,
            deaths = playerDeaths,
            alive = playerAlive
        )
    }

    fun syncRemotePlayers(remotes: List<RemoteCombatantSnapshot>) {
        val sess = multiplayerSession ?: return
        val incomingIds = HashSet<String>(remotes.size)
        for (remote in remotes) {
            if (remote.playerId == sess.localPlayerId) continue
            val agentId = "remote_${remote.playerId}"
            incomingIds += agentId
            val isAlly = when {
                !mode.isTeamBased -> false
                sess.localTeamSide == 0 -> false
                else -> remote.teamSide == sess.localTeamSide
            }
            val charSpec = CharacterRoster.byId(remote.characterId)
            val weaponSpec = WeaponCatalog.byId(remote.weaponId)
            val existing = bots.firstOrNull { it.id == agentId }
            if (existing != null) {
                val moved = abs(existing.x - remote.posX) + abs(existing.z - remote.posZ) > 0.04f
                existing.x = remote.posX
                existing.y = remote.posY
                existing.z = remote.posZ
                existing.yawRad = remote.yawRad
                existing.health = remote.hp
                existing.kills = remote.kills
                existing.deaths = remote.deaths
                existing.isAlive = remote.alive
                existing.weapon = weaponSpec
                if (moved) existing.walkPhase += 0.35f
            } else {
                bots += BotAgent(
                    id = agentId,
                    name = remote.displayName,
                    character = charSpec,
                    isAlly = isAlly,
                    x = remote.posX,
                    y = remote.posY,
                    z = remote.posZ,
                    yawRad = remote.yawRad,
                    health = remote.hp,
                    armor = 50,
                    weapon = weaponSpec,
                    kills = remote.kills,
                    deaths = remote.deaths,
                    isAlive = remote.alive,
                    isRemotePlayer = true
                )
            }
        }
        bots.removeAll { it.isRemotePlayer && it.id !in incomingIds }
    }

    fun activateAnimePower() {
        val power = readyPower ?: return
        if (!playerAlive || matchEnded) return
        readyPower = null
        inspectTimer = 0f
        soundEngine.playPowerCast()
        triggerPowerCinematicAndVoice(playerCharacter, power, isAlly = true)

        val ox = playerX
        val oy = playerY + currentEyeHeight - 0.08f
        val oz = playerZ
        val dx = cos(playerPitchRad) * sin(playerYawRad)
        val dy = sin(playerPitchRad)
        val dz = cos(playerPitchRad) * cos(playerYawRad)

        when (power) {
            AnimePower.VACIO_PURPURA -> {
                val maxRange = 40f
                val wallDist = MapLibrary.raycastBoxes(ox, oy, oz, dx, dy, dz, maxRange, mapData.boxes) ?: maxRange
                val ex = ox + dx * wallDist
                val ey = max(0.5f, oy + dy * wallDist)
                val ez = oz + dz * wallDist
                energyBeams += EnergyBeamEffect(ox, oy, oz, ex, ey, ez, radius = 0.55f, life = 0.75f, maxLife = 0.75f, r = power.colorR, g = power.colorG, b = power.colorB)
                explosions += ExplosionEffect(ex, ey, ez, life = 0.75f, maxLife = 0.75f, r = power.colorR, g = power.colorG, b = power.colorB, maxScale = 9.5f)
                damageBotsInSphere(ex, ey, ez, radius = 9.0f, maxDmg = 185, weaponTag = "VACÍO PÚRPURA")
                armor = min(100, armor + 50)
                activePower = power
                activePowerTimer = power.durationSec
                showBanner("¡VACÍO PÚRPURA + INFINITO ACTIVO!", 2.5f)
            }
            AnimePower.SANTUARIO_MALDITO -> {
                explosions += ExplosionEffect(ox, playerY + 0.6f, oz, life = 0.65f, maxLife = 0.65f, r = power.colorR, g = power.colorG, b = power.colorB, maxScale = 11.5f)
                damageBotsInSphere(ox, playerY + 0.9f, oz, radius = 12.0f, maxDmg = 145, weaponTag = "SANTUARIO")
                health = min(100, health + 25)
                activePower = power
                activePowerTimer = power.durationSec
                showBanner("¡EXTENSIÓN DE DOMINIO: SANTUARIO!", 2.5f)
            }
            AnimePower.KAMEHAMEHA -> {
                val maxRange = 46f
                val wallDist = MapLibrary.raycastBoxes(ox, oy, oz, dx, dy, dz, maxRange, mapData.boxes) ?: maxRange
                val ex = ox + dx * wallDist
                val ey = max(0.5f, oy + dy * wallDist)
                val ez = oz + dz * wallDist
                energyBeams += EnergyBeamEffect(ox, oy, oz, ex, ey, ez, radius = 0.45f, life = 0.85f, maxLife = 0.85f, r = power.colorR, g = power.colorG, b = power.colorB)
                explosions += ExplosionEffect(ex, ey, ez, life = 0.65f, maxLife = 0.65f, r = power.colorR, g = power.colorG, b = power.colorB, maxScale = 8.5f)
                for (bot in bots.toList()) {
                    if (!bot.isAlive) continue
                    if (!isFreeForAllLike && bot.isAlly) continue
                    val tx = bot.x - ox
                    val ty = (bot.y + 1.0f) - oy
                    val tz = bot.z - oz
                    val proj = tx * dx + ty * dy + tz * dz
                    if (proj in 0.5f..wallDist + 2f) {
                        val px = ox + dx * proj - bot.x
                        val py = oy + dy * proj - (bot.y + 1.0f)
                        val pz = oz + dz * proj - bot.z
                        val perp = sqrt(px * px + py * py + pz * pz)
                        if (perp < 2.2f) {
                            applyPowerDamageToBot(bot, 175, "KAMEHAMEHA")
                        }
                    }
                }
                damageBotsInSphere(ex, ey, ez, radius = 6.5f, maxDmg = 135, weaponTag = "KAMEHAMEHA")
                activePower = power
                activePowerTimer = power.durationSec
                showBanner("¡KAMEHAMEHA!", 2.5f)
            }
            AnimePower.SUPER_SAIYAJIN -> {
                health = min(100, health + 45)
                explosions += ExplosionEffect(ox, playerY + 0.8f, oz, life = 0.55f, maxLife = 0.55f, r = power.colorR, g = power.colorG, b = power.colorB, maxScale = 5.5f)
                activePower = power
                activePowerTimer = power.durationSec
                showBanner("¡SUPER SAIYAJIN: +45% DAÑO Y VELOCIDAD!", 2.8f)
            }
            AnimePower.TURBO_UMAMUSUME -> {
                magAmmo[activeSlot] = currentWeapon.magSize
                isReloading = false
                explosions += ExplosionEffect(ox, playerY + 0.5f, oz, life = 0.45f, maxLife = 0.45f, r = power.colorR, g = power.colorG, b = power.colorB, maxScale = 4.5f)
                activePower = power
                activePowerTimer = power.durationSec
                showBanner("¡TURBO TRIPLE CORONA ACTIVO!", 2.8f)
            }
        }
    }

    private fun damageBotsInSphere(cx: Float, cy: Float, cz: Float, radius: Float, maxDmg: Int, weaponTag: String) {
        for (bot in bots.toList()) {
            if (!bot.isAlive) continue
            if (!isFreeForAllLike && bot.isAlly) continue
            val d = dist3d(cx, cy, cz, bot.x, bot.y + 0.9f, bot.z)
            if (d <= radius) {
                val falloff = 1f - (d / radius) * 0.55f
                applyPowerDamageToBot(bot, (maxDmg * falloff).toInt().coerceAtLeast(35), weaponTag)
            }
        }
    }

    private fun applyPowerDamageToBot(bot: BotAgent, dmg: Int, weaponTag: String) {
        if (!bot.isAlive) return
        bot.health -= dmg
        bot.hitFlashTimer = 0.22f
        hitmarkerTimer = 0.28f
        hitmarkerHeadshot = true
        lastDamageDealt = dmg
        soundEngine.playHitmarker(true)
        if (bot.health <= 0) {
            killBot(bot, weaponTag, isHeadshot = true, killerIsPlayer = true, killerIsAlly = true, killerName = playerCharacter.name)
        }
    }

    fun buyWeapon(weaponId: WeaponId): Boolean {
        val spec = WeaponCatalog.byId(weaponId)
        if (cash < spec.cost) return false
        cash -= spec.cost
        when (spec.slot) {
            WeaponSlot.PRIMARY -> {
                primaryWeapon = spec
                magAmmo[WeaponSlot.PRIMARY] = spec.magSize
                reserveAmmo[WeaponSlot.PRIMARY] = spec.reserveAmmo
                activeSlot = WeaponSlot.PRIMARY
            }
            WeaponSlot.SECONDARY -> {
                secondaryWeapon = spec
                magAmmo[WeaponSlot.SECONDARY] = spec.magSize
                reserveAmmo[WeaponSlot.SECONDARY] = spec.reserveAmmo
                activeSlot = WeaponSlot.SECONDARY
            }
            WeaponSlot.MELEE -> Unit
        }
        isReloading = false
        equipAnimTimer = equipAnimDuration
        boltActionTimer = 0f
        slideKickTimer = 0f
        meleeSlashTimer = 0f
        soundEngine.playReload()
        return true
    }

    fun buyArmor(): Boolean {
        if (cash < 650 || armor >= 100) return false
        cash -= 650
        armor = 100
        soundEngine.playReload()
        return true
    }

    fun buyGrenade(): Boolean {
        if (cash < 300 || grenadesLeft >= 2) return false
        cash -= 300
        grenadesLeft++
        soundEngine.playReload()
        return true
    }

    fun step(rawDt: Float) {
        val dt = rawDt.coerceIn(0.001f, 0.05f)
        worldTime += dt
        if (matchEnded) return

        if (hitmarkerTimer > 0f) hitmarkerTimer = max(0f, hitmarkerTimer - dt)
        if (damageFlashTimer > 0f) damageFlashTimer = max(0f, damageFlashTimer - dt)
        if (muzzleFlashTimer > 0f) muzzleFlashTimer = max(0f, muzzleFlashTimer - dt)
        if (uavActiveTimer > 0f) uavActiveTimer = max(0f, uavActiveTimer - dt)
        if (fireCooldown > 0f) fireCooldown = max(0f, fireCooldown - dt)
        if (equipAnimTimer > 0f) equipAnimTimer = max(0f, equipAnimTimer - dt)
        if (boltActionTimer > 0f) boltActionTimer = max(0f, boltActionTimer - dt)
        if (slideKickTimer > 0f) slideKickTimer = max(0f, slideKickTimer - dt)
        if (meleeSlashTimer > 0f) meleeSlashTimer = max(0f, meleeSlashTimer - dt)
        if (inspectTimer > 0f) inspectTimer = max(0f, inspectTimer - dt)
        if (slideCooldownTimer > 0f) slideCooldownTimer = max(0f, slideCooldownTimer - dt)
        if (bloodFrenzyTimer > 0f) bloodFrenzyTimer = max(0f, bloodFrenzyTimer - dt)
        if (combatCalloutTimer > 0f) {
            combatCalloutTimer = max(0f, combatCalloutTimer - dt)
            if (combatCalloutTimer <= 0f) combatCalloutText = null
        }
        if (isPlatingArmor) {
            plateElapsed += dt
            if (plateElapsed >= plateDuration) {
                isPlatingArmor = false
                plateElapsed = 0f
                if (armorPlates > 0) {
                    armorPlates--
                    armor = min(100, armor + 45)
                    soundEngine.playPowerPickup()
                }
            }
        }
        if (inputFireHeld || inputAdsHeld) inspectTimer = 0f

        if (activePowerTimer > 0f) {
            activePowerTimer = max(0f, activePowerTimer - dt)
            if (activePowerTimer <= 0f) activePower = null
        }

        if (cinematicTimer > 0f) {
            cinematicTimer = max(0f, cinematicTimer - dt)
            if (cinematicTimer <= 0f) {
                activeCinematic = null
            } else {
                activeCinematic = activeCinematic?.copy(
                    progress = (1f - cinematicTimer / cinematicDuration).coerceIn(0f, 1f)
                )
            }
        }

        if (bannerTimer > 0f) {
            bannerTimer -= dt
            if (bannerTimer <= 0f && mode != GameMode.TACTICAL_ROUNDS) {
                roundBannerText = null
            }
        }

        if (mode == GameMode.TACTICAL_ROUNDS) {
            if (buyPhaseTimer > 0f) {
                buyPhaseTimer = max(0f, buyPhaseTimer - dt)
                roundBannerText = "FASE DE COMPRA • ${buyPhaseTimer.toInt() + 1}s"
                if (buyPhaseTimer <= 0f) roundBannerText = null
            }
            if (roundOverTimer > 0f) {
                roundOverTimer -= dt
                if (roundOverTimer <= 0f) startNextRound()
                return
            }
        }

        if (mode == GameMode.ZOMBIE_HORDE && waveTransitionTimer > 0f) {
            waveTransitionTimer -= dt
            if (waveTransitionTimer <= 0f) {
                roundNumber++
                health = min(100, health + 40)
                armor = min(100, armor + 35)
                refillAllAmmo()
                spawnZombieWave(roundNumber)
                showBanner("HORDA MALDITA • OLEADA $roundNumber/${mode.targetScore}", 3.2f)
            }
        }

        if (mode.isBattleRoyale) {
            updateBattleRoyaleStorm(dt)
        }

        if (buyPhaseTimer <= 0f) {
            matchTimer -= dt
            if (matchTimer <= 0f) {
                matchTimer = 0f
                if (mode == GameMode.TACTICAL_ROUNDS) {
                    val aliveEnemies = bots.count { !it.isAlly && it.isAlive }
                    val aliveAllies = bots.count { it.isAlly && it.isAlive } + if (playerAlive) 1 else 0
                    endRound(allyWon = aliveAllies >= aliveEnemies)
                } else {
                    finishMatchByScore()
                }
                return
            }
        }

        if (!playerAlive) {
            if (mode != GameMode.TACTICAL_ROUNDS && !mode.isBattleRoyale) {
                respawnTimer -= dt
                if (respawnTimer <= 0f) spawnPlayer()
            }
        } else {
            updatePlayerMovement(dt)
            updatePlayerWeapon(dt)
            checkPickups(dt)
            checkPowerOrbs(dt)
        }

        if (mode == GameMode.DOMINATION) {
            updateDominationZones(dt)
        }

        updateAimTargetIndicator()
        updateBots(dt)
        updateGrenades(dt)
        updateEffects(dt)

        if (mode == GameMode.TACTICAL_ROUNDS && roundOverTimer <= 0f) {
            checkRoundElimination()
        } else if (mode.isBattleRoyale) {
            checkBattleRoyaleVictory()
        } else if (mode == GameMode.ZOMBIE_HORDE && waveTransitionTimer <= 0f) {
            val aliveZombies = bots.count { !it.isAlly && it.isAlive }
            if (aliveZombies == 0) {
                allyScore = roundNumber
                if (roundNumber >= mode.targetScore) {
                    matchEnded = true
                    matchVictory = true
                } else {
                    waveTransitionTimer = 2.6f
                    showBanner("¡OLEADA $roundNumber SUPERADA! PREPARANDO SIGUIENTE...", 2.6f)
                }
            } else if (!playerAlive && bots.none { it.isAlly && it.isAlive }) {
                matchEnded = true
                matchVictory = false
            }
        }
    }

    private fun updateBattleRoyaleStorm(dt: Float) {
        val minRadius = 6.5f
        val shrinkRate = (initialStormRadius - minRadius) / 145f
        stormRadius = max(minRadius, stormRadius - shrinkRate * dt)

        stormTickAccum += dt
        if (stormTickAccum >= 1.0f) {
            stormTickAccum = 0f
            if (playerAlive) {
                val distPlayer = sqrt((playerX - stormCenterX) * (playerX - stormCenterX) + (playerZ - stormCenterZ) * (playerZ - stormCenterZ))
                if (distPlayer > stormRadius) {
                    health = max(0, health - 7)
                    damageFlashTimer = 0.25f
                    if (health <= 0) {
                        playerAlive = false
                        playerDeaths++
                        pushKillFeed("TORMENTA", playerCharacter.name, "ZONA", false, false, true)
                    }
                }
            }
            for (bot in bots) {
                if (!bot.isAlive || bot.isRemotePlayer) continue
                val d = sqrt((bot.x - stormCenterX) * (bot.x - stormCenterX) + (bot.z - stormCenterZ) * (bot.z - stormCenterZ))
                if (d > stormRadius) {
                    bot.health -= 9
                    if (bot.health <= 0) {
                        killBot(bot, "TORMENTA", false, false, false, "TORMENTA")
                    }
                }
            }
        }
    }

    private fun checkBattleRoyaleVictory() {
        val aliveEnemies = bots.count { !it.isAlly && it.isAlive }
        val aliveAllies = bots.count { it.isAlly && it.isAlive } + if (playerAlive) 1 else 0
        if (mode == GameMode.BATTLE_ROYALE_SQUADS) {
            if (aliveEnemies == 0) {
                matchEnded = true
                matchVictory = true
                allyScore = 1
            } else if (aliveAllies == 0) {
                matchEnded = true
                matchVictory = false
            }
        } else {
            if (!playerAlive) {
                matchEnded = true
                matchVictory = false
            } else if (aliveEnemies == 0) {
                matchEnded = true
                matchVictory = true
                allyScore = 1
            }
        }
    }

    private fun updateDominationZones(dt: Float) {
        for (zone in captureZones) {
            var alliesNear = 0
            var enemiesNear = 0
            if (playerAlive) {
                val dx = playerX - zone.x
                val dz = playerZ - zone.z
                if (dx * dx + dz * dz <= 3.9f * 3.9f) alliesNear++
            }
            for (bot in bots) {
                if (!bot.isAlive) continue
                val dx = bot.x - zone.x
                val dz = bot.z - zone.z
                if (dx * dx + dz * dz <= 3.9f * 3.9f) {
                    if (bot.isAlly) alliesNear++ else enemiesNear++
                }
            }
            val diff = alliesNear - enemiesNear
            if (diff != 0) {
                zone.progress = (zone.progress + diff * dt * 0.28f).coerceIn(-1f, 1f)
                val prevOwner = zone.ownerTeam
                zone.ownerTeam = when {
                    zone.progress >= 0.85f -> 1
                    zone.progress <= -0.85f -> -1
                    abs(zone.progress) < 0.2f -> 0
                    else -> zone.ownerTeam
                }
                if (zone.ownerTeam != prevOwner && zone.ownerTeam != 0) {
                    val teamText = if (zone.ownerTeam == 1) "ALIADOS" else "RIVALES"
                    showBanner("¡ZONA ${zone.label} CAPTURADA POR $teamText!", 2.4f)
                    if (zone.ownerTeam == 1) cash += 250
                }
            }
        }

        dominationTickAccum += dt
        if (dominationTickAccum >= 1.2f) {
            dominationTickAccum = 0f
            for (zone in captureZones) {
                if (zone.ownerTeam == 1) allyScore++
                else if (zone.ownerTeam == -1) enemyScore++
            }
            if (allyScore >= mode.targetScore || enemyScore >= mode.targetScore) {
                matchEnded = true
                matchVictory = allyScore >= enemyScore
            }
        }
    }

    private fun updatePlayerMovement(dt: Float) {
        if (activeSlot == WeaponSlot.MELEE) {
            muzzleFlashTimer = 0f
            adsBlend = 0f
            inputAdsHeld = false
        }
        val weaponSpeed = currentWeapon.moveSpeedMultiplier
        val crouchScale = if (isCrouching) 0.56f else 1.0f
        val adsScale = if (inputAdsHeld && activeSlot != WeaponSlot.MELEE) 0.72f else 1.0f
        val frenzyScale = if (bloodFrenzyTimer > 0f) 1.28f else 1.0f
        val powerSpeed = when (activePower) {
            AnimePower.TURBO_UMAMUSUME -> 1.72f
            AnimePower.SUPER_SAIYAJIN -> 1.42f
            else -> 1.0f
        }
        val baseSpeed = 6.8f * weaponSpeed * crouchScale * adsScale * powerSpeed * frenzyScale

        if (slideTimer > 0f) {
            slideTimer = max(0f, slideTimer - dt)
            val slideSpeed = 12.8f * (if (bloodFrenzyTimer > 0f) 1.15f else 1.0f)
            playerVx = slideDirX * slideSpeed
            playerVz = slideDirZ * slideSpeed
        } else {
            val fx = sin(playerYawRad)
            val fz = cos(playerYawRad)
            val rx = -fz
            val rz = fx

            val mag = sqrt(inputMoveX * inputMoveX + inputMoveY * inputMoveY)
            val normX = if (mag > 1f) inputMoveX / mag else inputMoveX
            val normY = if (mag > 1f) inputMoveY / mag else inputMoveY

            val targetVx = (fx * normY + rx * normX) * baseSpeed
            val targetVz = (fz * normY + rz * normX) * baseSpeed

            val accel = if (isGrounded) 14f else 5f
            playerVx += (targetVx - playerVx) * min(1f, accel * dt)
            playerVz += (targetVz - playerVz) * min(1f, accel * dt)
        }

        val radius = 0.42f
        val nextX = playerX + playerVx * dt
        if (!collidesWithWorld(nextX, playerY, playerZ, radius, currentEyeHeight + 0.15f)) {
            playerX = nextX
        } else {
            playerVx = 0f
        }

        val nextZ = playerZ + playerVz * dt
        if (!collidesWithWorld(playerX, playerY, nextZ, radius, currentEyeHeight + 0.15f)) {
            playerZ = nextZ
        } else {
            playerVz = 0f
        }

        playerVy -= 18.5f * dt
        val nextY = playerY + playerVy * dt
        val floorY = getSupportingFloorY(playerX, playerZ, playerY, radius)
        if (nextY <= floorY) {
            playerY = floorY
            playerVy = 0f
            isGrounded = true
        } else {
            playerY = nextY
            isGrounded = false
        }

        val horizSpeed = sqrt(playerVx * playerVx + playerVz * playerVz)
        walkSpeedFactor = (horizSpeed / 6.8f).coerceIn(0f, 1.4f)
        if (isGrounded && horizSpeed > 0.4f) {
            walkBobPhase += dt * (7.5f + horizSpeed * 0.9f)
        }

        recoilKickPitch = max(0f, recoilKickPitch - dt * 11f)
        recoilKickBack = max(0f, recoilKickBack - dt * 6.5f)

        val wantAds = inputAdsHeld && !isReloading && activeSlot != WeaponSlot.MELEE
        adsBlend = if (wantAds) min(1f, adsBlend + dt * 9f) else max(0f, adsBlend - dt * 10f)
    }

    private fun updatePlayerWeapon(dt: Float) {
        if (isReloading) {
            reloadElapsed += dt * 1000f
            if (reloadElapsed >= currentWeapon.reloadTimeMs) {
                val cur = magAmmo[activeSlot] ?: 0
                val res = reserveAmmo[activeSlot] ?: 0
                val needed = currentWeapon.magSize - cur
                val taken = min(needed, res)
                magAmmo[activeSlot] = cur + taken
                reserveAmmo[activeSlot] = res - taken
                isReloading = false
                reloadElapsed = 0f
            }
            return
        }

        if (!inputFireHeld) semiAutoReleased = true

        val shouldAutoFire = autoFireEnabled && aimingAtEnemy
        val triggerActive = if (currentWeapon.isAutomatic) {
            inputFireHeld || shouldAutoFire
        } else {
            (inputFireHeld && semiAutoReleased) || shouldAutoFire
        }

        if (triggerActive && fireCooldown <= 0f) {
            semiAutoReleased = false
            firePlayerWeapon()
        }
    }

    private fun firePlayerWeapon() {
        val w = currentWeapon
        if (w.slot != WeaponSlot.MELEE) {
            val curMag = magAmmo[activeSlot] ?: 0
            if (curMag <= 0) {
                triggerReload()
                return
            }
            magAmmo[activeSlot] = curMag - 1
            if (curMag - 1 == 0 && (reserveAmmo[activeSlot] ?: 0) > 0) triggerReload()
        }

        val fireScale = if (activePower == AnimePower.SUPER_SAIYAJIN) 0.68f else 1.0f
        fireCooldown = (w.fireRateMs / 1000f) * fireScale
        soundEngine.playWeaponFire(w.id)

        if (w.slot != WeaponSlot.MELEE) {
            muzzleFlashTimer = 0.055f
            slideKickTimer = 0.11f
            if (w.id == WeaponId.AWP || w.id == WeaponId.BARRETT50) {
                boltActionTimer = boltActionDuration
            } else if (w.id == WeaponId.SPAS12) {
                boltActionTimer = 0.42f
            }
            recoilKickPitch = min(6f, recoilKickPitch + w.recoilPitch * 0.45f)
            recoilKickBack = min(1f, recoilKickBack + 0.55f)
            playerPitchRad = (playerPitchRad + Math.toRadians((w.recoilPitch * 0.45f).toDouble()).toFloat()).coerceIn(-1.42f, 1.42f)

            val maxCasings = when (graphicsQuality) {
                com.example.game.model.GraphicsQuality.TURBO_120 -> 6
                com.example.game.model.GraphicsQuality.BAJA, com.example.game.model.GraphicsQuality.MEDIA -> 12
                com.example.game.model.GraphicsQuality.ALTA, com.example.game.model.GraphicsQuality.HD_4K -> 18
            }
            if (shellCasings.size < maxCasings && w.id != WeaponId.PYTHON) {
                val fx = cos(playerPitchRad) * sin(playerYawRad)
                val fz = cos(playerPitchRad) * cos(playerYawRad)
                val rx = -cos(playerYawRad)
                val rz = sin(playerYawRad)
                shellCasings += ShellCasingEntity(
                    x = playerX + fx * 0.42f + rx * 0.18f,
                    y = playerY + currentEyeHeight - 0.16f,
                    z = playerZ + fz * 0.42f + rz * 0.18f,
                    vx = rx * (2.0f + rng.nextFloat() * 0.9f) + fx * 0.4f,
                    vy = 2.1f + rng.nextFloat() * 0.8f,
                    vz = rz * (2.0f + rng.nextFloat() * 0.9f) + fz * 0.4f,
                    rotX = rng.nextFloat() * 360f,
                    rotY = rng.nextFloat() * 360f,
                    life = 0.95f,
                    maxLife = 0.95f
                )
            }
        } else {
            muzzleFlashTimer = 0f
            meleeSlashTimer = meleeSlashDuration
            recoilKickBack = 0.95f
        }

        val ox = playerX
        val oy = playerY + currentEyeHeight
        val oz = playerZ
        val movePenalty = walkSpeedFactor * 0.015f
        val baseSpread = if (adsBlend > 0.5f) w.spreadAds else w.spreadHip
        val totalSpread = baseSpread + movePenalty

        val baseDx = cos(playerPitchRad) * sin(playerYawRad)
        val baseDy = sin(playerPitchRad)
        val baseDz = cos(playerPitchRad) * cos(playerYawRad)

        for (p in 0 until w.pellets) {
            val spreadYaw = (rng.nextFloat() * 2f - 1f) * totalSpread
            val spreadPitch = (rng.nextFloat() * 2f - 1f) * totalSpread
            val dx = baseDx + cos(playerYawRad) * spreadYaw
            val dy = baseDy + spreadPitch
            val dz = baseDz - sin(playerYawRad) * spreadYaw
            val len = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(1e-5f)
            castShotRay(
                ox = ox, oy = oy, oz = oz,
                dx = dx / len, dy = dy / len, dz = dz / len,
                weapon = w,
                shooterIsPlayer = true,
                shooterIsAlly = true,
                shooterName = playerCharacter.name
            )
        }
    }

    private fun castShotRay(
        ox: Float, oy: Float, oz: Float,
        dx: Float, dy: Float, dz: Float,
        weapon: WeaponSpec,
        shooterIsPlayer: Boolean,
        shooterIsAlly: Boolean,
        shooterName: String,
        ignoreBotId: String? = null
    ) {
        val wallDist = MapLibrary.raycastBoxes(ox, oy, oz, dx, dy, dz, weapon.range, mapData.boxes) ?: weapon.range
        var bestDist = wallDist
        var hitBot: BotAgent? = null
        var hitHead = false
        var hitPlayer = false

        for (bot in bots) {
            if (!bot.isAlive || bot.id == ignoreBotId) continue
            if (!isFreeForAllLike && bot.isAlly == shooterIsAlly) continue

            val headDist = MapLibrary.rayVsBoxBounds(
                ox, oy, oz, dx, dy, dz,
                bot.x - 0.24f, bot.y + 1.42f, bot.z - 0.24f,
                bot.x + 0.24f, bot.y + 1.84f, bot.z + 0.24f
            )
            if (headDist != null && headDist < bestDist) {
                bestDist = headDist
                hitBot = bot
                hitHead = true
                hitPlayer = false
            }

            val bodyDist = MapLibrary.rayVsBoxBounds(
                ox, oy, oz, dx, dy, dz,
                bot.x - 0.38f, bot.y, bot.z - 0.38f,
                bot.x + 0.38f, bot.y + 1.42f, bot.z + 0.38f
            )
            if (bodyDist != null && bodyDist < bestDist) {
                bestDist = bodyDist
                hitBot = bot
                hitHead = false
                hitPlayer = false
            }
        }

        if (!shooterIsPlayer && playerAlive && (isFreeForAllLike || !shooterIsAlly)) {
            val pTop = playerY + currentEyeHeight + 0.16f
            val pHeadMin = playerY + currentEyeHeight - 0.22f
            val pHead = MapLibrary.rayVsBoxBounds(
                ox, oy, oz, dx, dy, dz,
                playerX - 0.24f, pHeadMin, playerZ - 0.24f,
                playerX + 0.24f, pTop, playerZ + 0.24f
            )
            if (pHead != null && pHead < bestDist) {
                bestDist = pHead
                hitBot = null
                hitPlayer = true
                hitHead = true
            }
            val pBody = MapLibrary.rayVsBoxBounds(
                ox, oy, oz, dx, dy, dz,
                playerX - 0.38f, playerY, playerZ - 0.38f,
                playerX + 0.38f, pHeadMin, playerZ + 0.38f
            )
            if (pBody != null && pBody < bestDist) {
                bestDist = pBody
                hitBot = null
                hitPlayer = true
                hitHead = false
            }
        }

        val ex = ox + dx * bestDist
        val ey = oy + dy * bestDist
        val ez = oz + dz * bestDist

        if (weapon.slot != WeaponSlot.MELEE) {
            val fx = ox + dx * 0.65f
            val fy = oy - 0.12f + dy * 0.65f
            val fz = oz + dz * 0.65f
            val evoGlow = if (shooterIsPlayer) weapon.evoGlowColor else null
            tracers += BulletTracer(fx, fy, fz, ex, ey, ez, 0.08f, 0.08f, shooterIsPlayer, shooterIsAlly, evoGlow)

            if (graphicsQuality.enableSparks && sparks.size < 40) {
                val isEnemyHit = hitBot != null || hitPlayer
                val sr = evoGlow?.getOrNull(0) ?: 1.0f
                val sg = evoGlow?.getOrNull(1) ?: if (isEnemyHit) 0.22f else 0.78f
                val sb = evoGlow?.getOrNull(2) ?: if (isEnemyHit) 0.16f else 0.35f
                val count = when {
                    graphicsQuality == GraphicsQuality.HD_4K -> 4
                    graphicsQuality == GraphicsQuality.ALTA || evoGlow != null -> 3
                    else -> 1
                }
                for (s in 0 until count) {
                    sparks += ImpactSpark(
                        x = ex, y = ey, z = ez,
                        vx = (rng.nextFloat() * 2f - 1f) * 3.5f - dx * 2f,
                        vy = rng.nextFloat() * 3.2f,
                        vz = (rng.nextFloat() * 2f - 1f) * 3.5f - dz * 2f,
                        life = 0.24f,
                        maxLife = 0.24f,
                        r = sr, g = sg, b = sb
                    )
                }
            }
        }

        if (hitBot != null) {
            applyDamageToBot(hitBot, weapon, hitHead, shooterIsPlayer, shooterIsAlly, shooterName)
        } else if (hitPlayer) {
            applyDamageToPlayer(weapon, hitHead, ox, oz, shooterIsAlly, shooterName)
        }
    }

    private fun applyDamageToBot(
        bot: BotAgent,
        weapon: WeaponSpec,
        isHeadshot: Boolean,
        shooterIsPlayer: Boolean,
        shooterIsAlly: Boolean,
        shooterName: String
    ) {
        val powerMult = if (shooterIsPlayer && activePower == AnimePower.SUPER_SAIYAJIN) 1.45f else 1.0f
        val rawDmg = if (isHeadshot) (weapon.damage * weapon.headshotMultiplier * powerMult).toInt() else (weapon.damage * powerMult).toInt()
        val hadArmor = bot.armor > 0
        val armorMitigation = if (hadArmor) (rawDmg * 0.28f).toInt().coerceAtLeast(if (bot.armor > 0) 4 else 0) else 0
        bot.armor = max(0, bot.armor - armorMitigation)
        val finalDmg = max(1, rawDmg - armorMitigation)
        bot.health -= finalDmg
        bot.hitFlashTimer = 0.14f

        if (shooterIsPlayer) {
            hitmarkerTimer = 0.22f
            hitmarkerHeadshot = isHeadshot
            lastDamageDealt = finalDmg
            soundEngine.playHitmarker(isHeadshot)
            if (hadArmor && bot.armor == 0 && bot.health > 0) {
                combatCalloutText = "¡ESCUDO ROTO!"
                combatCalloutTimer = 1.4f
                soundEngine.playArmorBreak()
            }
        }

        if (bot.health <= 0) {
            killBot(bot, weapon.shortName, isHeadshot, shooterIsPlayer, shooterIsAlly, shooterName)
        }
    }

    private fun killBot(
        bot: BotAgent,
        weaponShortName: String,
        isHeadshot: Boolean,
        killerIsPlayer: Boolean,
        killerIsAlly: Boolean,
        killerName: String
    ) {
        bot.isAlive = false
        bot.health = 0
        bot.deaths++
        bot.respawnTimer = 2.6f

        if (killerIsPlayer) {
            playerKills++
            if (isHeadshot) playerHeadshots++
            killStreak++
            bloodFrenzyTimer = 3.5f
            if (armorPlates < maxArmorPlates) armorPlates++
            combatCalloutText = when {
                killStreak >= 4 -> "¡RACHA IMPARABLE!"
                killStreak == 3 -> "¡TRIPLE BAJA!"
                killStreak == 2 -> "¡DOBLE BAJA!"
                else -> combatCalloutText
            }
            if (killStreak >= 2) combatCalloutTimer = 1.6f
            cash += 300 + if (isHeadshot) 150 else 0
            if (mode == GameMode.GUN_GAME) {
                advanceGunGameTier()
            }
        } else {
            bots.firstOrNull { it.name == killerName }?.let { killerBot ->
                killerBot.kills++
                if (isHeadshot) killerBot.headshots++
            }
        }

        if (mode.isTeamBased && !mode.isBattleRoyale && mode != GameMode.TACTICAL_ROUNDS && mode != GameMode.DOMINATION && mode != GameMode.ZOMBIE_HORDE) {
            if (killerIsAlly) allyScore++ else enemyScore++
            checkScoreVictory()
        } else if (mode == GameMode.FREE_FOR_ALL) {
            if (killerIsPlayer) allyScore = playerKills
            enemyScore = max(enemyScore, bots.maxOfOrNull { it.kills } ?: 0)
            checkScoreVictory()
        }

        pushKillFeed(killerName, bot.name, weaponShortName, isHeadshot, killerIsAlly, bot.isAlly)
    }

    private fun advanceGunGameTier() {
        gunGameTier++
        allyScore = gunGameTier
        if (gunGameTier >= gunGameLadder.size) {
            matchEnded = true
            matchVictory = true
            return
        }
        val nextSpec = WeaponCatalog.byId(gunGameLadder[gunGameTier])
        when (nextSpec.slot) {
            WeaponSlot.PRIMARY -> {
                primaryWeapon = nextSpec
                magAmmo[WeaponSlot.PRIMARY] = nextSpec.magSize
                reserveAmmo[WeaponSlot.PRIMARY] = nextSpec.reserveAmmo
                activeSlot = WeaponSlot.PRIMARY
            }
            WeaponSlot.SECONDARY -> {
                secondaryWeapon = nextSpec
                magAmmo[WeaponSlot.SECONDARY] = nextSpec.magSize
                reserveAmmo[WeaponSlot.SECONDARY] = nextSpec.reserveAmmo
                activeSlot = WeaponSlot.SECONDARY
            }
            WeaponSlot.MELEE -> {
                activeSlot = WeaponSlot.MELEE
            }
        }
        isReloading = false
        equipAnimTimer = equipAnimDuration
        boltActionTimer = 0f
        slideKickTimer = 0f
        meleeSlashTimer = 0f
        soundEngine.playPowerPickup()
        showBanner("CARRERA NIVEL ${gunGameTier + 1}/${gunGameLadder.size}: ${nextSpec.shortName}", 2.6f)
    }

    private fun applyDamageToPlayer(
        weapon: WeaponSpec,
        isHeadshot: Boolean,
        attackerX: Float,
        attackerZ: Float,
        attackerIsAlly: Boolean,
        attackerName: String
    ) {
        val rawBase = if (isHeadshot) (weapon.damage * 1.45f).toInt() else (weapon.damage * 0.72f).toInt()
        val rawDmg = if (activePower == AnimePower.VACIO_PURPURA) (rawBase * 0.55f).toInt() else rawBase
        val armorMitigation = if (armor > 0) (rawDmg * 0.35f).toInt() else 0
        armor = max(0, armor - armorMitigation)
        val finalDmg = max(3, rawDmg - armorMitigation)
        health -= finalDmg
        damageFlashTimer = 0.35f
        damageDirectionAngle = atan2(attackerX - playerX, attackerZ - playerZ) - playerYawRad

        if (health <= 0) {
            health = 0
            playerAlive = false
            playerDeaths++
            killStreak = 0
            activePower = null
            activePowerTimer = 0f
            respawnTimer = 2.8f

            bots.firstOrNull { it.name == attackerName }?.let { it.kills++ }
            if (mode.isTeamBased && !mode.isBattleRoyale && mode != GameMode.TACTICAL_ROUNDS && mode != GameMode.DOMINATION && mode != GameMode.ZOMBIE_HORDE) {
                enemyScore++
                checkScoreVictory()
            } else if (mode == GameMode.FREE_FOR_ALL) {
                enemyScore = max(enemyScore, bots.maxOfOrNull { it.kills } ?: 0)
                checkScoreVictory()
            }
            pushKillFeed(attackerName, playerCharacter.name, weapon.shortName, isHeadshot, attackerIsAlly, true)
        }
    }

    private fun pushKillFeed(
        killer: String,
        victim: String,
        weapon: String,
        isHeadshot: Boolean,
        killerIsAlly: Boolean,
        victimIsAlly: Boolean
    ) {
        killFeed.add(
            0,
            KillFeedEntry(
                id = killFeedSeq++,
                killerName = killer,
                victimName = victim,
                weaponShortName = weapon,
                isHeadshot = isHeadshot,
                killerIsAlly = killerIsAlly,
                victimIsAlly = victimIsAlly,
                timestampMs = System.currentTimeMillis()
            )
        )
        if (killFeed.size > 4) killFeed.removeAt(killFeed.lastIndex)
    }

    private fun checkScoreVictory() {
        if (mode.isTeamBased && !mode.isBattleRoyale && mode != GameMode.TACTICAL_ROUNDS && mode != GameMode.DOMINATION && mode != GameMode.ZOMBIE_HORDE) {
            if (allyScore >= mode.targetScore) { matchEnded = true; matchVictory = true }
            else if (enemyScore >= mode.targetScore) { matchEnded = true; matchVictory = false }
        } else if (mode == GameMode.FREE_FOR_ALL) {
            if (playerKills >= mode.targetScore) { matchEnded = true; matchVictory = true }
            else if ((bots.maxOfOrNull { it.kills } ?: 0) >= mode.targetScore) { matchEnded = true; matchVictory = false }
        }
    }

    private fun finishMatchByScore() {
        matchEnded = true
        matchVictory = when {
            mode.isBattleRoyale -> playerAlive && (bots.none { !it.isAlly && it.isAlive })
            mode == GameMode.FREE_FOR_ALL -> playerKills >= (bots.maxOfOrNull { it.kills } ?: 0)
            mode == GameMode.GUN_GAME -> gunGameTier >= (bots.maxOfOrNull { it.kills } ?: 0)
            mode == GameMode.ZOMBIE_HORDE -> playerAlive
            else -> allyScore >= enemyScore
        }
    }

    private fun checkRoundElimination() {
        val aliveAllies = bots.count { it.isAlly && it.isAlive } + if (playerAlive) 1 else 0
        val aliveEnemies = bots.count { !it.isAlly && it.isAlive }
        if (aliveEnemies == 0) endRound(allyWon = true)
        else if (aliveAllies == 0) endRound(allyWon = false)
    }

    private fun endRound(allyWon: Boolean) {
        if (allyWon) {
            allyScore++
            cash += 1600
            showBanner("¡RONDA GANADA POR ALIADOS!", 3.2f)
        } else {
            enemyScore++
            cash += 950
            showBanner("RONDA GANADA POR RIVALES", 3.2f)
        }
        if (allyScore >= mode.targetScore || enemyScore >= mode.targetScore) {
            matchEnded = true
            matchVictory = allyScore >= mode.targetScore
        } else {
            roundOverTimer = 3.2f
        }
    }

    private fun startNextRound() {
        roundNumber++
        matchTimer = 120f
        buyPhaseTimer = 7f
        roundOverTimer = 0f
        if (readyPower == null) readyPower = startingAnimePowerForCharacter()
        spawnPlayer()
        val allySpawns = mapData.spawns.filter { it.isAlly }
        val enemySpawns = mapData.spawns.filter { !it.isAlly }
        var aIdx = 1
        var eIdx = 0
        bots.forEach { bot ->
            val sp = if (bot.isAlly) allySpawns[aIdx++ % allySpawns.size] else enemySpawns[eIdx++ % enemySpawns.size]
            bot.x = sp.x
            bot.y = 0f
            bot.z = sp.z
            bot.yawRad = Math.toRadians(sp.yawDeg.toDouble()).toFloat()
            bot.health = 100
            bot.armor = 50
            bot.isAlive = true
            bot.respawnTimer = 0f
        }
    }

    private fun updateAimTargetIndicator() {
        if (!playerAlive) { aimingAtEnemy = false; return }
        val ox = playerX
        val oy = playerY + currentEyeHeight
        val oz = playerZ
        val dx = cos(playerPitchRad) * sin(playerYawRad)
        val dy = sin(playerPitchRad)
        val dz = cos(playerPitchRad) * cos(playerYawRad)

        val wallDist = MapLibrary.raycastBoxes(ox, oy, oz, dx, dy, dz, currentWeapon.range, mapData.boxes) ?: currentWeapon.range
        var found = false
        for (bot in bots) {
            if (!bot.isAlive) continue
            if (!isFreeForAllLike && bot.isAlly) continue
            val d = MapLibrary.rayVsBoxBounds(
                ox, oy, oz, dx, dy, dz,
                bot.x - 0.42f, bot.y, bot.z - 0.42f,
                bot.x + 0.42f, bot.y + 1.84f, bot.z + 0.42f
            )
            if (d != null && d < wallDist) { found = true; break }
        }
        aimingAtEnemy = found
    }

    private fun updateBots(dt: Float) {
        val canFight = buyPhaseTimer <= 0f
        for (bot in bots) {
            if (bot.hitFlashTimer > 0f) bot.hitFlashTimer = max(0f, bot.hitFlashTimer - dt)
            if (bot.revealedTimer > 0f) bot.revealedTimer = max(0f, bot.revealedTimer - dt)
            if (bot.muzzleFlashTimer > 0f) bot.muzzleFlashTimer = max(0f, bot.muzzleFlashTimer - dt)

            if (bot.isRemotePlayer) continue

            if (!bot.isAlive) {
                if (mode != GameMode.TACTICAL_ROUNDS && mode != GameMode.ZOMBIE_HORDE && !mode.isBattleRoyale) {
                    bot.respawnTimer -= dt
                    if (bot.respawnTimer <= 0f) {
                        val sp = if (isFreeForAllLike) {
                            mapData.spawns.random(rng)
                        } else if (bot.isAlly) {
                            mapData.spawns.filter { it.isAlly }.random(rng)
                        } else {
                            mapData.spawns.filter { !it.isAlly }.random(rng)
                        }
                        bot.x = sp.x + rng.nextFloat() * 1.4f - 0.7f
                        bot.z = sp.z + rng.nextFloat() * 1.4f - 0.7f
                        bot.y = 0f
                        bot.health = 100
                        bot.armor = 50
                        bot.isAlive = true
                    }
                }
                continue
            }

            if (bot.fireCooldown > 0f) bot.fireCooldown = max(0f, bot.fireCooldown - dt)
            if (bot.botPowerCooldown > 0f) bot.botPowerCooldown = max(0f, bot.botPowerCooldown - dt)

            // Zombie Horde AI rushes directly toward nearest living human/ally!
            if (bot.isZombie) {
                var tx = playerX
                var tz = playerZ
                var bestD = if (playerAlive) dist3d(bot.x, bot.y, bot.z, playerX, playerY, playerZ) else 999f
                for (ally in bots) {
                    if (ally.isAlly && ally.isAlive) {
                        val ad = dist3d(bot.x, bot.y, bot.z, ally.x, ally.y, ally.z)
                        if (ad < bestD) { bestD = ad; tx = ally.x; tz = ally.z }
                    }
                }
                if (bestD < 200f) {
                    val dx = tx - bot.x
                    val dz = tz - bot.z
                    val desiredYaw = atan2(dx, dz)
                    bot.yawRad = lerpAngle(bot.yawRad, desiredYaw, dt * 8f)
                    val speed = 4.6f + roundNumber * 0.2f
                    val dist = sqrt(dx * dx + dz * dz).coerceAtLeast(0.1f)
                    if (dist > 1.5f) {
                        moveBotWithCollision(bot, (dx / dist) * speed * dt, (dz / dist) * speed * dt)
                        bot.moveSpeed = speed
                        bot.walkPhase += dt * 11f
                    } else if (bot.fireCooldown <= 0f) {
                        bot.moveSpeed = 0f
                        bot.fireCooldown = bot.weapon.fireRateMs / 1000f
                        castShotRay(
                            ox = bot.x, oy = bot.y + 1.35f, oz = bot.z,
                            dx = dx / dist, dy = 0f, dz = dz / dist,
                            weapon = bot.weapon,
                            shooterIsPlayer = false,
                            shooterIsAlly = false,
                            shooterName = bot.name,
                            ignoreBotId = bot.id
                        )
                    } else {
                        bot.moveSpeed = 0f
                    }
                } else {
                    bot.moveSpeed = 0f
                }
                continue
            }

            var targetX = 0f
            var targetY = 0f
            var targetZ = 0f
            var hasTarget = false
            var bestTargetDist = 48f

            if (canFight) {
                if (playerAlive && (isFreeForAllLike || !bot.isAlly)) {
                    val d = dist3d(bot.x, bot.y + 1.4f, bot.z, playerX, playerY + currentEyeHeight, playerZ)
                    if (d < bestTargetDist && hasLineOfSight(bot.x, bot.y + 1.45f, bot.z, playerX, playerY + currentEyeHeight - 0.1f, playerZ)) {
                        bestTargetDist = d
                        targetX = playerX
                        targetY = playerY + currentEyeHeight - 0.15f
                        targetZ = playerZ
                        hasTarget = true
                    }
                }
                for (other in bots) {
                    if (!other.isAlive || other.id == bot.id) continue
                    if (!isFreeForAllLike && other.isAlly == bot.isAlly) continue
                    val d = dist3d(bot.x, bot.y + 1.4f, bot.z, other.x, other.y + 1.4f, other.z)
                    if (d < bestTargetDist && hasLineOfSight(bot.x, bot.y + 1.45f, bot.z, other.x, other.y + 1.35f, other.z)) {
                        bestTargetDist = d
                        targetX = other.x
                        targetY = other.y + 1.35f
                        targetZ = other.z
                        hasTarget = true
                    }
                }
            }

            if (hasTarget) {
                val dx = targetX - bot.x
                val dz = targetZ - bot.z
                val desiredYaw = atan2(dx, dz)
                bot.yawRad = lerpAngle(bot.yawRad, desiredYaw, dt * 8f)

                bot.strafeTimer -= dt
                if (bot.strafeTimer <= 0f) {
                    bot.strafeDir = if (rng.nextBoolean()) 1f else -1f
                    bot.strafeTimer = 0.7f + rng.nextFloat() * 1.1f
                }

                val rx = -cos(bot.yawRad) * bot.strafeDir
                val rz = sin(bot.yawRad) * bot.strafeDir
                val approach = if (bestTargetDist > 12f) 0.55f else if (bestTargetDist < 5f) -0.45f else 0f
                val moveSpeed = 3.2f
                val mx = (rx * 0.75f + sin(bot.yawRad) * approach) * moveSpeed * dt
                val mz = (rz * 0.75f + cos(bot.yawRad) * approach) * moveSpeed * dt
                val moved = moveBotWithCollision(bot, mx, mz)
                bot.moveSpeed = if (moved) moveSpeed else 0f
                bot.walkPhase += dt * 7f

                bot.reactionTimer -= dt
                if (bot.botPowerCooldown <= 0f && bot.isAlly && mode.isTeamBased && !mode.isOnlineMode && activeCinematic == null) {
                    val botPower = when (bot.character.id) {
                        CharacterId.GOJO -> AnimePower.VACIO_PURPURA
                        CharacterId.SUKUNA, CharacterId.ETHAN_ZERO -> AnimePower.SANTUARIO_MALDITO
                        CharacterId.GOKU, CharacterId.NARUTO -> AnimePower.KAMEHAMEHA
                        CharacterId.VEGETA, CharacterId.LUFFY -> AnimePower.SUPER_SAIYAJIN
                        CharacterId.GOLD_SHIP,
                        CharacterId.TOKAI_TEIO,
                        CharacterId.MAMBO_UMA,
                        CharacterId.RONALDO,
                        CharacterId.MESSI -> AnimePower.TURBO_UMAMUSUME
                        else -> AnimePower.entries[bot.character.id.ordinal % AnimePower.entries.size]
                    }
                    bot.botPowerCooldown = 18f + rng.nextFloat() * 8f
                    energyBeams += EnergyBeamEffect(
                        bot.x, bot.y + 1.35f, bot.z,
                        targetX, targetY, targetZ,
                        radius = 0.32f, life = 0.65f, maxLife = 0.65f,
                        r = botPower.colorR, g = botPower.colorG, b = botPower.colorB
                    )
                    explosions += ExplosionEffect(
                        targetX, targetY, targetZ,
                        life = 0.55f, maxLife = 0.55f,
                        r = botPower.colorR, g = botPower.colorG, b = botPower.colorB,
                        maxScale = 5.5f
                    )
                    soundEngine.playPowerCast()
                    triggerPowerCinematicAndVoice(bot.character, botPower, isAlly = true)
                    showBanner("${bot.character.name.uppercase()}: ¡${botPower.title.uppercase()}!", 2.5f)
                } else if (bot.reactionTimer <= 0f && bot.fireCooldown <= 0f) {
                    val baseCd = (bot.weapon.fireRateMs / 1000f) * difficulty.fireIntervalScale * 1.85f
                    bot.fireCooldown = baseCd + rng.nextFloat() * 0.14f
                    bot.muzzleFlashTimer = 0.06f
                    bot.revealedTimer = 2.2f

                    val ex = targetX - bot.x
                    val ey = targetY - (bot.y + 1.42f)
                    val ez = targetZ - bot.z
                    val dist = sqrt(ex * ex + ey * ey + ez * ez).coerceAtLeast(0.1f)
                    val inaccuracy = (1f - difficulty.accuracy) * 0.11f
                    val sdx = ex / dist + (rng.nextFloat() * 2f - 1f) * inaccuracy
                    val sdy = ey / dist + (rng.nextFloat() * 2f - 1f) * inaccuracy * 0.6f
                    val sdz = ez / dist + (rng.nextFloat() * 2f - 1f) * inaccuracy
                    val slen = sqrt(sdx * sdx + sdy * sdy + sdz * sdz).coerceAtLeast(1e-5f)

                    castShotRay(
                        ox = bot.x, oy = bot.y + 1.42f, oz = bot.z,
                        dx = sdx / slen, dy = sdy / slen, dz = sdz / slen,
                        weapon = bot.weapon,
                        shooterIsPlayer = false,
                        shooterIsAlly = bot.isAlly,
                        shooterName = bot.name,
                        ignoreBotId = bot.id
                    )
                }
            } else {
                bot.reactionTimer = difficulty.reactionMs / 1000f
                val targetPair = if (mode == GameMode.DOMINATION && captureZones.isNotEmpty() && rng.nextFloat() < 0.65f) {
                    val z = captureZones[bot.waypointIndex % captureZones.size]
                    z.x to z.z
                } else {
                    mapData.waypoints[bot.waypointIndex % mapData.waypoints.size]
                }
                val dx = targetPair.first - bot.x
                val dz = targetPair.second - bot.z
                val dist = sqrt(dx * dx + dz * dz)
                bot.waypointTimer -= dt
                if (dist < 1.6f || bot.waypointTimer <= 0f) {
                    bot.waypointIndex = rng.nextInt(mapData.waypoints.size)
                    bot.waypointTimer = 4f + rng.nextFloat() * 4f
                    bot.moveSpeed = 0f
                } else {
                    val desiredYaw = atan2(dx, dz)
                    bot.yawRad = lerpAngle(bot.yawRad, desiredYaw, dt * 5f)
                    val speed = 4.1f * dt
                    val moved = moveBotWithCollision(bot, (dx / dist) * speed, (dz / dist) * speed)
                    if (!moved) {
                        bot.waypointIndex = rng.nextInt(mapData.waypoints.size)
                        bot.moveSpeed = 0f
                    } else {
                        bot.moveSpeed = 4.1f
                    }
                    bot.walkPhase += dt * 8.5f
                }
            }
        }
    }

    private fun moveBotWithCollision(bot: BotAgent, mx: Float, mz: Float): Boolean {
        var moved = false
        val radius = 0.40f
        if (!collidesWithWorld(bot.x + mx, bot.y, bot.z, radius, 1.75f)) {
            bot.x += mx; moved = true
        }
        if (!collidesWithWorld(bot.x, bot.y, bot.z + mz, radius, 1.75f)) {
            bot.z += mz; moved = true
        }
        bot.y = getSupportingFloorY(bot.x, bot.z, bot.y, radius)
        return moved
    }

    private fun updateGrenades(dt: Float) {
        val iter = grenades.iterator()
        while (iter.hasNext()) {
            val g = iter.next()
            g.fuseTimer -= dt
            g.vy -= 18f * dt

            val nx = g.x + g.vx * dt
            if (!collidesWithWorld(nx, g.y - 0.1f, g.z, 0.16f, 0.2f)) g.x = nx else g.vx = -g.vx * 0.5f

            val nz = g.z + g.vz * dt
            if (!collidesWithWorld(g.x, g.y - 0.1f, nz, 0.16f, 0.2f)) g.z = nz else g.vz = -g.vz * 0.5f

            val ny = g.y + g.vy * dt
            if (ny <= 0.15f) {
                g.y = 0.15f
                g.vy = abs(g.vy) * 0.42f
                g.vx *= 0.72f
                g.vz *= 0.72f
            } else {
                g.y = ny
            }

            if (g.fuseTimer <= 0f) {
                explodeGrenade(g)
                iter.remove()
            }
        }
    }

    private fun explodeGrenade(g: GrenadeEntity) {
        soundEngine.playExplosion()
        explosions += ExplosionEffect(g.x, g.y + 0.3f, g.z, 0.45f, 0.45f)

        val blastRadius = 7.5f
        for (bot in bots) {
            if (!bot.isAlive) continue
            if (!isFreeForAllLike && bot.isAlly == g.ownerIsAlly) continue
            val d = dist3d(g.x, g.y, g.z, bot.x, bot.y + 0.9f, bot.z)
            if (d < blastRadius) {
                val falloff = 1f - (d / blastRadius)
                val dmg = (115f * falloff).toInt().coerceAtLeast(15)
                bot.health -= dmg
                bot.hitFlashTimer = 0.2f
                if (g.ownerIsPlayer) {
                    hitmarkerTimer = 0.28f
                    hitmarkerHeadshot = dmg >= 80
                    lastDamageDealt = dmg
                    soundEngine.playHitmarker(false)
                }
                if (bot.health <= 0) {
                    killBot(bot, "GRANADA", false, g.ownerIsPlayer, g.ownerIsAlly, g.ownerName)
                }
            }
        }
    }

    private fun checkPickups(dt: Float) {
        for (p in pickups) {
            if (!p.active) {
                p.respawnTimer -= dt
                if (p.respawnTimer <= 0f) p.active = true
                continue
            }
            val dx = playerX - p.x
            val dz = playerZ - p.z
            if (dx * dx + dz * dz < 1.35f * 1.35f) {
                if (p.isArmor && (armor < 100 || armorPlates < maxArmorPlates)) {
                    armor = min(100, armor + 50)
                    if (armorPlates < maxArmorPlates) armorPlates++
                    p.active = false
                    p.respawnTimer = 18f
                    soundEngine.playReload()
                } else if (!p.isArmor && health < 100) {
                    health = min(100, health + 45)
                    p.active = false
                    p.respawnTimer = 16f
                    soundEngine.playUav()
                }
            }
        }
    }

    private fun checkPowerOrbs(dt: Float) {
        val powers = AnimePower.entries
        for (orb in powerOrbs) {
            if (!orb.active) {
                orb.respawnTimer -= dt
                if (orb.respawnTimer <= 0f) {
                    orb.power = powers[(orb.power.ordinal + 1) % powers.size]
                    orb.active = true
                }
                continue
            }
            val dx = playerX - orb.x
            val dz = playerZ - orb.z
            if (dx * dx + dz * dz < 1.75f * 1.75f) {
                readyPower = orb.power
                orb.active = false
                orb.respawnTimer = 10f
                soundEngine.playPowerPickup()
                showBanner("¡PODER OBTENIDO: ${orb.power.title.uppercase()} (${orb.power.animeOrigin})!", 2.8f)
            }
        }
    }

    private fun updateEffects(dt: Float) {
        val tIter = tracers.iterator()
        while (tIter.hasNext()) {
            val t = tIter.next()
            t.life -= dt
            if (t.life <= 0f) tIter.remove()
        }
        val bIter = energyBeams.iterator()
        while (bIter.hasNext()) {
            val b = bIter.next()
            b.life -= dt
            if (b.life <= 0f) bIter.remove()
        }
        val sIter = sparks.iterator()
        while (sIter.hasNext()) {
            val s = sIter.next()
            s.life -= dt
            s.vy -= 9.5f * dt
            s.x += s.vx * dt
            s.y = max(0.05f, s.y + s.vy * dt)
            s.z += s.vz * dt
            if (s.life <= 0f) sIter.remove()
        }
        val eIter = explosions.iterator()
        while (eIter.hasNext()) {
            val e = eIter.next()
            e.life -= dt
            if (e.life <= 0f) eIter.remove()
        }
        val cIter = shellCasings.iterator()
        while (cIter.hasNext()) {
            val c = cIter.next()
            c.life -= dt
            c.vy -= 14.5f * dt
            c.x += c.vx * dt
            c.y += c.vy * dt
            c.z += c.vz * dt
            c.rotX += 540f * dt
            c.rotY += 720f * dt
            if (c.y <= 0.03f) {
                c.y = 0.03f
                c.vy = abs(c.vy) * 0.36f
                c.vx *= 0.68f
                c.vz *= 0.68f
            }
            if (c.life <= 0f) cIter.remove()
        }
    }

    private fun collidesWithWorld(x: Float, y: Float, z: Float, radius: Float, height: Float): Boolean {
        val hw = mapData.halfWidth - radius
        val hd = mapData.halfDepth - radius
        if (x < -hw || x > hw || z < -hd || z > hd) return true

        val stepTolerance = 0.42f
        for (b in mapData.boxes) {
            if (y + stepTolerance < b.maxY && y + height > b.minY) {
                if (x + radius > b.minX && x - radius < b.maxX &&
                    z + radius > b.minZ && z - radius < b.maxZ
                ) {
                    return true
                }
            }
        }
        for (p in mapData.animatedProps) {
            if (!p.isSolidCollider) continue
            val minY = p.minYAt(worldTime)
            val maxY = p.maxYAt(worldTime)
            if (y + stepTolerance < maxY && y + height > minY) {
                if (x + radius > p.minXAt(worldTime) && x - radius < p.maxXAt(worldTime) &&
                    z + radius > p.minZAt(worldTime) && z - radius < p.maxZAt(worldTime)
                ) {
                    return true
                }
            }
        }
        return false
    }

    private fun getSupportingFloorY(x: Float, z: Float, currentY: Float, radius: Float): Float {
        var floor = 0f
        for (b in mapData.boxes) {
            if (x + radius > b.minX && x - radius < b.maxX &&
                z + radius > b.minZ && z - radius < b.maxZ
            ) {
                if (b.maxY <= currentY + 0.48f && b.maxY > floor) {
                    floor = b.maxY
                }
            }
        }
        for (p in mapData.animatedProps) {
            if (p.type != MapPropType.MOVING_PLATFORM) continue
            if (x + radius > p.minXAt(worldTime) && x - radius < p.maxXAt(worldTime) &&
                z + radius > p.minZAt(worldTime) && z - radius < p.maxZAt(worldTime)
            ) {
                val maxY = p.maxYAt(worldTime)
                if (maxY <= currentY + 0.56f && maxY > floor) {
                    floor = maxY
                }
            }
        }
        return floor
    }

    fun computePlayerAnimState(): CharacterAnimState = when {
        matchEnded && matchVictory -> CharacterAnimState.VICTORY
        slideTimer > 0f -> CharacterAnimState.SLIDE
        isReloading -> CharacterAnimState.RELOAD
        inspectTimer > 0f -> CharacterAnimState.INSPECT
        muzzleFlashTimer > 0f || meleeSlashTimer > 0f || slideKickTimer > 0f -> CharacterAnimState.FIRE
        !isGrounded -> CharacterAnimState.JUMP
        isCrouching -> CharacterAnimState.CROUCH
        walkSpeedFactor > 0.85f -> CharacterAnimState.RUN
        walkSpeedFactor > 0.15f -> CharacterAnimState.MOVE
        else -> CharacterAnimState.IDLE
    }

    private fun hasLineOfSight(x1: Float, y1: Float, z1: Float, x2: Float, y2: Float, z2: Float): Boolean {
        val dx = x2 - x1
        val dy = y2 - y1
        val dz = z2 - z1
        val dist = sqrt(dx * dx + dy * dy + dz * dz)
        if (dist < 0.1f) return true
        return MapLibrary.raycastBoxes(x1, y1, z1, dx / dist, dy / dist, dz / dist, dist, mapData.boxes) == null
    }

    private fun dist3d(x1: Float, y1: Float, z1: Float, x2: Float, y2: Float, z2: Float): Float {
        val dx = x2 - x1
        val dy = y2 - y1
        val dz = z2 - z1
        return sqrt(dx * dx + dy * dy + dz * dz)
    }

    private fun lerpAngle(a: Float, b: Float, t: Float): Float {
        var diff = (b - a) % (2f * PI.toFloat())
        if (diff > PI) diff -= 2f * PI.toFloat()
        if (diff < -PI) diff += 2f * PI.toFloat()
        return a + diff * min(1f, t)
    }

    fun buildHudSnapshot(): HudState {
        val curW = currentWeapon
        val reloadProg = if (isReloading && curW.reloadTimeMs > 0) {
            (reloadElapsed / curW.reloadTimeMs.toFloat()).coerceIn(0f, 1f)
        } else 0f

        val uavActive = uavActiveTimer > 0f
        val blips = bots.map { b ->
            MinimapBlip(
                x = b.x,
                z = b.z,
                isAlly = if (isFreeForAllLike) false else b.isAlly,
                isAlive = b.isAlive,
                isRevealed = (b.isAlly && !isFreeForAllLike) || uavActive || b.revealedTimer > 0f || b.isZombie
            )
        }

        val orbBlips = powerOrbs.filter { it.active }.map { orb ->
            PowerOrbBlip(x = orb.x, z = orb.z, power = orb.power)
        }

        val zoneStatuses = captureZones.map { z ->
            ZoneHudStatus(label = z.label, ownerTeam = z.ownerTeam, progress = z.progress)
        }

        val rows = buildList {
            add(
                ScoreboardRow(
                    id = "player",
                    name = "${playerCharacter.name} (Tú)",
                    characterName = playerCharacter.originTag,
                    isPlayer = true,
                    isAlly = true,
                    kills = playerKills,
                    deaths = playerDeaths,
                    headshots = playerHeadshots,
                    isAlive = playerAlive
                )
            )
            bots.forEach { b ->
                add(
                    ScoreboardRow(
                        id = b.id,
                        name = b.name,
                        characterName = b.character.originTag,
                        isPlayer = false,
                        isAlly = if (isFreeForAllLike) false else b.isAlly,
                        kills = b.kills,
                        deaths = b.deaths,
                        headshots = b.headshots,
                        isAlive = b.isAlive
                    )
                )
            }
        }.sortedByDescending { it.kills }

        val activeP = activePower
        val activeProg = if (activeP != null && activeP.durationSec > 0f) {
            (activePowerTimer / activeP.durationSec).coerceIn(0f, 1f)
        } else 0f

        val aliveTotal = bots.count { it.isAlive } + if (playerAlive) 1 else 0
        val totalCombatants = bots.size + 1

        return HudState(
            health = health,
            armor = armor,
            cash = cash,
            ammoInMag = magAmmo[activeSlot] ?: 0,
            reserveAmmo = reserveAmmo[activeSlot] ?: 0,
            activeSlot = activeSlot,
            primaryWeapon = primaryWeapon,
            secondaryWeapon = secondaryWeapon,
            meleeWeapon = meleeWeapon,
            isReloading = isReloading,
            reloadProgress = reloadProg,
            isAds = adsBlend > 0.45f,
            isScoped = adsBlend > 0.65f && curW.hasScopeOverlay,
            isCrouching = isCrouching,
            crosshairSpread = (if (adsBlend > 0.5f) curW.spreadAds else curW.spreadHip) + walkSpeedFactor * 0.018f + recoilKickBack * 0.015f,
            aimingAtEnemy = aimingAtEnemy,
            hitmarkerAlpha = (hitmarkerTimer / 0.22f).coerceIn(0f, 1f),
            hitmarkerHeadshot = hitmarkerHeadshot,
            lastDamageDealt = lastDamageDealt,
            damageFlashAlpha = (damageFlashTimer / 0.35f).coerceIn(0f, 1f),
            damageDirectionAngle = damageDirectionAngle,
            grenadesLeft = grenadesLeft,
            killStreak = killStreak,
            uavReady = killStreak >= 3 && uavActiveTimer <= 0f,
            uavActiveSeconds = uavActiveTimer.toInt(),
            readyPower = readyPower,
            activePower = activeP,
            activePowerSeconds = activePowerTimer,
            activePowerProgress = activeProg,
            allyScore = allyScore,
            enemyScore = enemyScore,
            roundNumber = roundNumber,
            gunGameTier = gunGameTier + 1,
            timeRemainingSec = matchTimer.toInt(),
            buyPhaseSeconds = buyPhaseTimer.toInt(),
            roundBannerText = roundBannerText,
            playerAlive = playerAlive,
            respawnSeconds = respawnTimer,
            matchEnded = matchEnded,
            matchVictory = matchVictory,
            playerKills = playerKills,
            playerDeaths = playerDeaths,
            playerHeadshots = playerHeadshots,
            fps = currentFps,
            frameTimeMs = currentFrameTimeMs,
            isInspecting = inspectTimer > 0f,
            killFeed = killFeed.toList(),
            minimapBlips = blips,
            powerOrbBlips = orbBlips,
            dominationZones = zoneStatuses,
            playerPosX = playerX,
            playerPosZ = playerZ,
            playerYawRad = playerYawRad,
            scoreboard = rows,
            activeMapId = mapId,
            activeMode = mode,
            stormRadius = if (mode.isBattleRoyale) stormRadius else 0f,
            stormCenterX = stormCenterX,
            stormCenterZ = stormCenterZ,
            brAliveCount = aliveTotal,
            brTotalCount = totalCombatants,
            activeCinematic = activeCinematic,
            isSliding = slideTimer > 0f,
            slideCooldownFraction = (slideCooldownTimer / 1.25f).coerceIn(0f, 1f),
            armorPlates = armorPlates,
            isPlatingArmor = isPlatingArmor,
            plateProgress = if (isPlatingArmor) (plateElapsed / plateDuration).coerceIn(0f, 1f) else 0f,
            bloodFrenzyActive = bloodFrenzyTimer > 0f,
            combatCalloutText = combatCalloutText,
            animState = computePlayerAnimState()
        )
    }
}
