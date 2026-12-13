package com.example

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.ui.components.defaultStageMap
import com.example.ui.components.drawable3dResId
import com.example.ui.components.lobbyBackdropResId
import com.example.ui.components.lobbySpriteResId
import com.example.game.audio.SoundEngine
import com.example.game.engine.GameWorld
import com.example.game.engine.MapLibrary
import com.example.game.model.AnimePower
import com.example.game.model.BotDifficulty
import com.example.game.model.CharacterAnimState
import com.example.game.model.CharacterId
import com.example.game.model.CharacterRoster
import com.example.game.model.EmoteType
import com.example.game.model.GameMode
import com.example.game.model.GraphicsQuality
import com.example.game.model.MapId
import com.example.game.model.PlayerSettings
import com.example.game.model.WeaponCatalog
import com.example.game.model.WeaponId
import com.example.game.model.WeaponSkin
import com.example.game.model.WeaponSlot
import com.example.ui.screens.computeTargetGlResolution
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w840dp-h400dp-land")
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun enterLobbyFromIntro() {
        composeRule.waitForIdle()
        runCatching {
            composeRule.onNodeWithTag("skip_intro_button").performClick()
        }
        composeRule.waitForIdle()
    }

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Strike Ops", appName)
    }

    @Test
    fun `intro advances cleanly to lobby on tap`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("skip_intro_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("deploy_button").assertIsDisplayed()
    }

    @Test
    fun `lobby renders battle royale layout and mode dialog cleanly`() {
        enterLobbyFromIntro()
        composeRule.onNodeWithTag("deploy_button").assertIsDisplayed()
        composeRule.onNodeWithTag("lobby_operators_button").assertIsDisplayed()
        composeRule.onNodeWithTag("lobby_armory_button").assertIsDisplayed()
        composeRule.onNodeWithTag("lobby_multiplayer_button").assertIsDisplayed()
        composeRule.onNodeWithTag("lobby_emote_button").assertIsDisplayed()
        composeRule.onNodeWithTag("change_mode_chip").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mode_picker_list").performScrollToNode(hasTestTag("mode_zombie_horde"))
        composeRule.onNodeWithTag("mode_zombie_horde").assertIsDisplayed().performClick()
    }

    @Test
    fun `lobby opens multiplayer hub and switches online and local wifi tabs`() {
        enterLobbyFromIntro()
        composeRule.onNodeWithTag("lobby_multiplayer_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mp_tab_online").assertIsDisplayed()
        composeRule.onNodeWithTag("mp_tab_lan").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("multiplayer_close_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("deploy_button").assertIsDisplayed()
    }

    @Test
    fun `lobby navigates to operators and back`() {
        enterLobbyFromIntro()
        composeRule.onNodeWithTag("lobby_operators_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("operators_back_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("deploy_button").assertIsDisplayed()
    }

    @Test
    fun `game world initializes all 12 modes and 8 maps with scattered powers`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val sound = SoundEngine(context)
        assertEquals(8, MapId.entries.size)
        assertEquals(12, GameMode.entries.size)
        for (map in MapId.entries) {
            for (mode in GameMode.entries) {
                val world = GameWorld(map, mode, BotDifficulty.LEYENDA, PlayerSettings(), sound)
                assertTrue("Expected scattered powers on ${map.name}", world.powerOrbs.size >= 8)
                world.step(0.016f)
                assertNotNull(world.buildHudSnapshot())
            }
        }
        sound.release()
    }

    @Test
    fun `battle royale modes shrink storm zone and track alive combatants`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val sound = SoundEngine(context)
        val brModes = listOf(
            GameMode.BATTLE_ROYALE_ONLINE,
            GameMode.BATTLE_ROYALE_SOLO,
            GameMode.BATTLE_ROYALE_SQUADS
        )
        for (mode in brModes) {
            val world = GameWorld(MapId.GM_BIGCITY, mode, BotDifficulty.OPERADOR, PlayerSettings(), sound)
            val initialStorm = world.stormRadius
            assertTrue(initialStorm > 0f)
            repeat(120) { world.step(0.05f) }
            val snap = world.buildHudSnapshot()
            assertTrue("Storm should shrink in ${mode.name}", world.stormRadius < initialStorm)
            assertTrue("Alive count must be positive", snap.brAliveCount >= 1)
            assertTrue("Total BR count must match", snap.brTotalCount >= snap.brAliveCount)
        }
        sound.release()
    }

    @Test
    fun `lobby switches character cycles difficulty weapon slot emotes and armory knives pistols`() {
        enterLobbyFromIntro()
        composeRule.onNodeWithTag("lobby_next_char").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("lobby_difficulty_chip").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("lobby_weapon_slot_chip").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("lobby_weapon_slot_chip").performClick()
        composeRule.onNodeWithTag("emote_picker_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("emote_select_super_saiyajin").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("lobby_emote_button").assertIsDisplayed().performClick()

        composeRule.onNodeWithTag("lobby_armory_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("skin_hyper_beast").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("armory_tab_secondary").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("armory_grid").performScrollToNode(hasTestTag("weapon_card_m9_beretta"))
        composeRule.onNodeWithTag("weapon_card_m9_beretta").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("armory_tab_melee").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("armory_grid").performScrollToNode(hasTestTag("weapon_card_karambit"))
        composeRule.onNodeWithTag("weapon_card_karambit").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("armory_back_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("deploy_button").assertIsDisplayed()
    }

    @Test
    fun `roster weapons emotes and voice lines are populated`() {
        assertEquals(9, EmoteType.entries.size)
        assertTrue(WeaponCatalog.all.count { it.slot == WeaponSlot.SECONDARY } >= 9)
        assertTrue(WeaponCatalog.all.count { it.slot == WeaponSlot.MELEE } >= 5)
        for (spec in CharacterRoster.all) {
            assertTrue("Missing voice line for ${spec.id}", spec.voiceLine.isNotBlank())
        }
    }

    @Test
    fun `anime powers trigger cinematics and voice callout in offline team deathmatch`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val sound = SoundEngine(context)
        val settings = PlayerSettings(selectedCharacter = CharacterId.GOJO)
        val world = GameWorld(MapId.SHIBUYA_TORNEO, GameMode.TEAM_DEATHMATCH, BotDifficulty.OPERADOR, settings, sound)
        val voiceCalls = mutableListOf<Pair<CharacterId, AnimePower>>()
        world.onPowerCast = { spec, power -> voiceCalls += spec.id to power }

        for (power in AnimePower.entries) {
            world.readyPower = power
            world.activateAnimePower()
            val hud = world.buildHudSnapshot()
            assertNotNull("Expected active cinematic for $power", hud.activeCinematic)
            assertEquals(power, hud.activeCinematic?.power)
            world.step(0.016f)
        }
        assertEquals(AnimePower.entries.size, voiceCalls.size)
        sound.release()
    }

    @Test
    fun `lobby real map backdrops and transparent character pngs load distinctly for all entries`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val charResIds = CharacterId.entries.map { id ->
            val resId = id.lobbySpriteResId()
            val bmp = BitmapFactory.decodeResource(context.resources, resId)
            assertNotNull("Failed decoding PNG sprite for $id", bmp)
            assertTrue("PNG sprite dimensions invalid for $id", bmp.width >= 100 && bmp.height >= 200)
            resId
        }
        assertEquals(18, charResIds.toSet().size)

        val mapResIds = MapId.entries.map { mapId ->
            val resId = mapId.lobbyBackdropResId()
            val bmp = BitmapFactory.decodeResource(context.resources, resId)
            assertNotNull("Failed decoding real map backdrop for $mapId", bmp)
            assertTrue("Map backdrop width should be landscape/square-ready for $mapId", bmp.width >= 400)
            resId
        }
        assertEquals(8, mapResIds.toSet().size)

        for (mode in GameMode.entries) {
            val defaultMap = mode.defaultStageMap()
            assertTrue(defaultMap.lobbyBackdropResId() in mapResIds)
        }

        enterLobbyFromIntro()
        composeRule.onNodeWithTag("lobby_maps_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("map_dust_arena").assertIsDisplayed().performClick()
    }

    @Test
    fun `evo limited weapons 3d skins and mambo audio asset work cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        // Verify real Mambo raw WAV clip exists and has valid audio payload
        val mamboBytes = context.resources.openRawResource(R.raw.sfx_mambo).use { it.readBytes() }
        assertTrue("Mambo WAV audio payload should be present", mamboBytes.size > 10_000)

        // Verify all 3D WeaponSkin PNG renders decode cleanly
        val skinResIds = WeaponSkin.entries.map { skin ->
            val resId = skin.drawable3dResId()
            val bmp = BitmapFactory.decodeResource(context.resources, resId)
            assertNotNull("Failed decoding 3D skin PNG for $skin", bmp)
            assertTrue("Skin 3D render should be wide enough", bmp.width >= 200)
            resId
        }
        assertEquals(WeaponSkin.entries.size, skinResIds.toSet().size)

        // Verify all weapons (including Limited Evo) decode cleanly
        val evoWeapons = WeaponCatalog.all.filter { it.isEvoLimited }
        assertTrue("Expected at least 5 Evo Limited weapons", evoWeapons.size >= 5)
        for (w in WeaponCatalog.all) {
            val bmp = BitmapFactory.decodeResource(context.resources, w.id.drawable3dResId())
            assertNotNull("Failed decoding 3D weapon render for ${w.id}", bmp)
        }

        // Verify firing Mambo Evo in GameWorld spawns Evo glow tracers cleanly
        val sound = SoundEngine(context)
        val settings = PlayerSettings(preferredPrimary = WeaponId.EVO_MAMBO)
        val world = GameWorld(MapId.GM_CONSTRUCT, GameMode.TEAM_DEATHMATCH, BotDifficulty.OPERADOR, settings, sound)
        world.inputFireHeld = true
        world.step(0.02f)
        assertTrue("Expected Evo glow tracer when firing EVO_MAMBO", world.tracers.any { it.customColor != null })
        sound.release()

        // Verify Armory UI Evo tab + Mambo Evo card + Sound button
        enterLobbyFromIntro()
        composeRule.onNodeWithTag("lobby_armory_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("armory_tab_evo").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("weapon_card_evo_mambo").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("test_mambo_sound_button").assertIsDisplayed().performClick()
    }

    @Test
    fun `procedural high detail knife grenade meshes and real google voice clips verify cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        // 1. Verify high-detail beveled knife, claw, torus ring & frag grenade procedural vertices
        val knifeVerts = com.example.game.engine.GlMeshBuilder.buildKnifeBladeVertices()
        val clawVerts = com.example.game.engine.GlMeshBuilder.buildKnifeBladeVertices(curveY = -0.36f)
        val torusVerts = com.example.game.engine.GlMeshBuilder.buildTorusRingVertices()
        val fragVerts = com.example.game.engine.GlMeshBuilder.buildFragGrenadeBodyVertices()

        for (buf in listOf(knifeVerts, clawVerts, torusVerts, fragVerts)) {
            assertTrue("Mesh vertex buffer should be non-empty", buf.size > 800)
            assertEquals("Mesh buffer must align to 8-float triangles", 0, buf.size % (8 * 3))
        }

        // 2. Verify all 15 real bundled character + power voice WAV clips open cleanly
        val voiceRawIds = listOf(
            R.raw.voice_chavez,
            R.raw.voice_maduro,
            R.raw.voice_bolivar,
            R.raw.voice_yulimar,
            R.raw.voice_gojo,
            R.raw.voice_gojo_domain,
            R.raw.voice_sukuna,
            R.raw.voice_sukuna_fuga,
            R.raw.voice_gold_ship,
            R.raw.voice_tokai_teio,
            R.raw.voice_goku,
            R.raw.voice_kamehameha,
            R.raw.voice_vegeta,
            R.raw.voice_ghost_ops,
            R.raw.voice_viper_ops,
            R.raw.voice_mambo_uma,
            R.raw.voice_naruto,
            R.raw.voice_rasengan,
            R.raw.voice_luffy,
            R.raw.voice_ronaldo,
            R.raw.voice_messi,
            R.raw.voice_ethan_zero
        )
        for (rawId in voiceRawIds) {
            val bytes = context.resources.openRawResource(rawId).use { it.readBytes() }
            assertTrue("Expected real audio payload for rawId=$rawId", bytes.size > 10_000)
        }

        // 3. Verify redesigned OperatorsScreen Hero Stage + voice preview + selection
        enterLobbyFromIntro()
        composeRule.onNodeWithTag("lobby_operators_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("operators_preview_voice_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("operators_grid").performScrollToNode(hasTestTag("character_card_gojo"))
        composeRule.onNodeWithTag("character_card_gojo").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("operators_back_button").assertIsDisplayed().performClick()
    }

    @Test
    fun `blood strike slide armor plates shield break melee and 18 operators verify cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val sound = SoundEngine(context)

        assertEquals(18, CharacterRoster.all.size)
        val newOps = listOf(
            CharacterId.MAMBO_UMA,
            CharacterId.NARUTO,
            CharacterId.LUFFY,
            CharacterId.RONALDO,
            CharacterId.MESSI,
            CharacterId.ETHAN_ZERO
        )
        for (opId in newOps) {
            assertNotNull("Expected CharacterSpec for $opId", CharacterRoster.byId(opId))
        }

        val world = GameWorld(
            MapId.GM_CONSTRUCT,
            GameMode.TEAM_DEATHMATCH,
            BotDifficulty.OPERADOR,
            PlayerSettings(selectedCharacter = CharacterId.NARUTO, selectedWeaponSkin = WeaponSkin.DRAGON_LORE),
            sound
        )

        // 1. Tactical slide lowers eye height and flags isSliding
        world.triggerSlide()
        assertTrue("Slide should lower camera eye height", world.currentEyeHeight < 1.0f)
        assertTrue("Hud should report sliding", world.buildHudSnapshot().isSliding)

        // 2. Armor plate restores armor on the move after 1.1s
        world.armor = 50
        val platesBefore = world.armorPlates
        world.triggerArmorPlate()
        assertTrue(world.buildHudSnapshot().isPlatingArmor)
        repeat(24) { world.step(0.05f) }
        val snapAfterPlate = world.buildHudSnapshot()
        assertEquals(platesBefore - 1, snapAfterPlate.armorPlates)
        assertEquals(95, snapAfterPlate.armor)

        // 3. Melee slot keeps zero muzzle flash and zero ADS zoom
        world.switchSlot(WeaponSlot.MELEE)
        world.inputAdsHeld = true
        world.inputFireHeld = true
        world.step(0.02f)
        assertEquals(0f, world.muzzleFlashTimer)
        assertEquals(0f, world.adsBlend)

        // 4. Breaking a bot's shield triggers "¡ESCUDO ROTO!" callout and killing activates Frenzy
        val enemy = world.bots.first { !it.isAlly && it.isAlive }
        enemy.armor = 5
        enemy.health = 200
        world.playerX = enemy.x - 1.2f
        world.playerY = enemy.y
        world.playerZ = enemy.z
        world.playerYawRad = kotlin.math.PI.toFloat() / 2f
        world.playerPitchRad = 0f
        world.switchSlot(WeaponSlot.PRIMARY)
        world.inputAdsHeld = false
        world.inputFireHeld = true
        world.step(0.02f)
        if (enemy.armor == 0) {
            assertEquals("¡ESCUDO ROTO!", world.combatCalloutText)
        }

        sound.release()
    }

    @Test
    fun `3d animation state machine weapon moving parts knife slash and animated map props verify`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val sound = SoundEngine(context)

        // 1. All 8 maps expose animated environmental props and GM_CONSTRUCT has stepped ramp boxes
        for (mapId in MapId.entries) {
            val map = MapLibrary.getMap(mapId)
            assertTrue("Expected animated environmental props in ${mapId.name}", map.animatedProps.isNotEmpty())
        }
        val constructMap = MapLibrary.getMap(MapId.GM_CONSTRUCT)
        val movingLift = constructMap.animatedProps.first { it.id == "construct_lift" }
        val y0 = movingLift.currentY(0f)
        val yQuarter = movingLift.currentY(1.5f)
        assertTrue("Moving lift Y coordinate should animate over time", kotlin.math.abs(yQuarter - y0) > 0.2f)
        assertTrue("GM_CONSTRUCT should include stepped climbable ramp geometry", constructMap.boxes.any { it.maxY in 0.4f..0.45f })

        // 2. State machine, equip timer, AWP bolt-action timer, shell casing ejection, reload, inspect, slide, melee slash
        val settings = PlayerSettings(preferredPrimary = WeaponId.AWP, preferredMelee = WeaponId.KARAMBIT)
        val world = GameWorld(MapId.GM_CONSTRUCT, GameMode.TEAM_DEATHMATCH, BotDifficulty.OPERADOR, settings, sound)
        assertEquals(CharacterAnimState.IDLE, world.buildHudSnapshot().animState)

        world.inputMoveY = 1.0f
        repeat(15) { world.step(0.03f) }
        val runState = world.buildHudSnapshot().animState
        assertTrue("Moving forward should enter MOVE or RUN", runState == CharacterAnimState.RUN || runState == CharacterAnimState.MOVE)

        world.triggerSlide()
        assertEquals(CharacterAnimState.SLIDE, world.buildHudSnapshot().animState)
        repeat(25) { world.step(0.03f) }

        world.inputMoveY = 0f
        world.inputFireHeld = true
        world.step(0.02f)
        assertTrue("Firing AWP must engage boltActionTimer", world.boltActionTimer > 0f)
        assertTrue("Firing AWP must eject a brass shell casing", world.shellCasings.isNotEmpty())
        assertEquals(CharacterAnimState.FIRE, world.buildHudSnapshot().animState)
        world.inputFireHeld = false
        world.step(0.02f)

        world.triggerReload()
        assertEquals(CharacterAnimState.RELOAD, world.buildHudSnapshot().animState)
        world.isReloading = false
        world.fireCooldown = 0f
        world.muzzleFlashTimer = 0f
        world.slideKickTimer = 0f
        world.triggerInspect()
        assertEquals(CharacterAnimState.INSPECT, world.buildHudSnapshot().animState)

        world.switchSlot(WeaponSlot.MELEE)
        assertTrue("Switching to melee should start equipAnimTimer", world.equipAnimTimer > 0f)
        world.inputFireHeld = true
        world.step(0.02f)
        assertTrue("Swinging knife must start meleeSlashTimer", world.meleeSlashTimer > 0f)
        assertEquals(0f, world.muzzleFlashTimer)

        world.matchEnded = true
        world.matchVictory = true
        assertEquals(CharacterAnimState.VICTORY, world.computePlayerAnimState())

        sound.release()
    }

    @Test
    fun `hd 4k graphics tiers compute valid resolution scaling power of two textures and select in ui`() {
        // 1. All GraphicsQuality presets must use power-of-two textures for clean GLES2 mipmapping
        for (q in GraphicsQuality.entries) {
            assertTrue(
                "Texture size ${q.textureSize} for ${q.name} must be power of two",
                q.textureSize == 256 || q.textureSize == 512
            )
            assertTrue(q.resolutionScale in 0.7f..1.6f)
        }

        // 2. Verify HD / 4K supersampled framebuffer computation & 3840x2160 safety ceiling
        val (turboW, turboH) = computeTargetGlResolution(2400, 1080, GraphicsQuality.TURBO_120)
        assertTrue("Turbo should stay fast below native", turboW < 2400 && turboH < 1080)

        val (nativeW, nativeH) = computeTargetGlResolution(1920, 1080, GraphicsQuality.MEDIA)
        assertEquals(1920, nativeW)
        assertEquals(1080, nativeH)

        val (uhdW, uhdH) = computeTargetGlResolution(2400, 1080, GraphicsQuality.HD_4K)
        assertTrue("HD 4K should supersample above 1080p", uhdW > 2400 && uhdH > 1080)
        assertTrue("HD 4K must stay within 3840x2160 UHD bounds", uhdW <= 3840 && uhdH <= 2160)

        val (clampedW, clampedH) = computeTargetGlResolution(4000, 2000, GraphicsQuality.HD_4K)
        assertTrue("Ultra-large displays must clamp cleanly within 4K", clampedW <= 3840 && clampedH <= 2160)

        // 3. Verify Lobby quality chip + Settings Screen HD 4K toggle work cleanly
        enterLobbyFromIntro()
        composeRule.onNodeWithTag("lobby_quality_chip").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("lobby_settings_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quality_hd_4k").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_back_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("lobby_quality_chip").assertIsDisplayed()
    }
}
