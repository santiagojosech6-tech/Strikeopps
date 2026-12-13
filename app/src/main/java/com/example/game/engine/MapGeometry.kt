package com.example.game.engine

import com.example.game.model.MapId
import kotlin.math.max
import kotlin.math.min

enum class TextureType {
    SANDSTONE_BRICK,
    WOOD_CRATE,
    CONTAINER_BLUE,
    CONTAINER_ORANGE,
    SAND_GROUND,
    CONCRETE_FLOOR,
    TECH_WALL,
    HAZARD_BARRIER,
    ASPHALT_ROAD,
    RED_BRICK_URBAN,
    NEON_CONCRETE,
    STONE_DOJO,
    SOURCE_DEV_GRID,
    GRASS_FLATGRASS,
    DARKRP_PLASTER,
    CONSTRUCT_WATER,
    WEAPON_GUNMETAL,
    WEAPON_WOOD_GRIP,
    WEAPON_POLYMER,
    WEAPON_CAMO,
    SKIN_ASIIMOV,
    SKIN_DRAGON_LORE,
    SKIN_HYPER_BEAST,
    SKIN_PRINTSTREAM,
    SKIN_TRICOLOR,
    SKIN_EVO_MAMBO,
    SKIN_EVO_GOLD,
    CHAR_TACTICAL_SUIT,
    CHAR_ARMOR_PLATE
}

data class MapBox(
    val minX: Float,
    val minY: Float,
    val minZ: Float,
    val maxX: Float,
    val maxY: Float,
    val maxZ: Float,
    val texture: TextureType,
    val r: Float = 1f,
    val g: Float = 1f,
    val b: Float = 1f
) {
    val centerX: Float get() = (minX + maxX) * 0.5f
    val centerY: Float get() = (minY + maxY) * 0.5f
    val centerZ: Float get() = (minZ + maxZ) * 0.5f
    val sizeX: Float get() = maxX - minX
    val sizeY: Float get() = maxY - minY
    val sizeZ: Float get() = maxZ - minZ
}

data class SpawnPoint(
    val x: Float,
    val y: Float,
    val z: Float,
    val yawDeg: Float,
    val isAlly: Boolean
)

data class PickupSpawn(
    val x: Float,
    val z: Float,
    val isArmor: Boolean
)

enum class MapPropType {
    MOVING_PLATFORM,
    SLIDING_GATE,
    VENT_FAN,
    BEACON_LIGHT
}

data class AnimatedMapProp(
    val id: String,
    val type: MapPropType,
    val baseX: Float,
    val baseY: Float,
    val baseZ: Float,
    val sizeX: Float,
    val sizeY: Float,
    val sizeZ: Float,
    val moveAxisX: Float = 0f,
    val moveAxisY: Float = 0f,
    val moveAxisZ: Float = 0f,
    val amplitude: Float = 0f,
    val speed: Float = 1f,
    val phaseOffset: Float = 0f,
    val r: Float = 0.85f,
    val g: Float = 0.85f,
    val b: Float = 0.90f
) {
    val isSolidCollider: Boolean
        get() = type == MapPropType.MOVING_PLATFORM || type == MapPropType.SLIDING_GATE

    fun phaseWave(timeSec: Float): Float =
        kotlin.math.sin(timeSec * speed + phaseOffset) * amplitude

    fun currentX(timeSec: Float): Float = baseX + moveAxisX * phaseWave(timeSec)
    fun currentY(timeSec: Float): Float = baseY + moveAxisY * phaseWave(timeSec)
    fun currentZ(timeSec: Float): Float = baseZ + moveAxisZ * phaseWave(timeSec)

    fun minXAt(timeSec: Float): Float = currentX(timeSec) - sizeX * 0.5f
    fun maxXAt(timeSec: Float): Float = currentX(timeSec) + sizeX * 0.5f
    fun minYAt(timeSec: Float): Float = currentY(timeSec) - sizeY * 0.5f
    fun maxYAt(timeSec: Float): Float = currentY(timeSec) + sizeY * 0.5f
    fun minZAt(timeSec: Float): Float = currentZ(timeSec) - sizeZ * 0.5f
    fun maxZAt(timeSec: Float): Float = currentZ(timeSec) + sizeZ * 0.5f
}

data class GameMapData(
    val id: MapId,
    val halfWidth: Float,
    val halfDepth: Float,
    val floorTexture: TextureType,
    val skyTopColor: FloatArray,
    val skyHorizonColor: FloatArray,
    val fogColor: FloatArray,
    val boxes: List<MapBox>,
    val spawns: List<SpawnPoint>,
    val pickups: List<PickupSpawn>,
    val waypoints: List<Pair<Float, Float>>,
    val animatedProps: List<AnimatedMapProp> = emptyList()
)

object MapLibrary {

    fun getMap(mapId: MapId): GameMapData = when (mapId) {
        MapId.GM_CONSTRUCT -> buildGmConstruct()
        MapId.GM_FLATGRASS -> buildGmFlatgrass()
        MapId.GM_BIGCITY -> buildGmBigCity()
        MapId.RP_DOWNTOWN -> buildRpDowntown()
        MapId.DUST_ARENA -> buildDustArena()
        MapId.STRIKE_WAREHOUSE -> buildStrikeWarehouse()
        MapId.CARACAS_PLAZA -> buildCaracasPlaza()
        MapId.SHIBUYA_TORNEO -> buildShibuyaTorneo()
    }

    private fun addPerimeter(boxes: MutableList<MapBox>, hw: Float, hd: Float, height: Float, tex: TextureType) {
        boxes += MapBox(-hw - 1f, 0f, -hd - 1f, hw + 1f, height, -hd, tex)
        boxes += MapBox(-hw - 1f, 0f, hd, hw + 1f, height, hd + 1f, tex)
        boxes += MapBox(-hw - 1f, 0f, -hd, -hw, height, hd, tex)
        boxes += MapBox(hw, 0f, -hd, hw + 1f, height, hd, tex)
    }

    private fun addSteppedRampZ(
        boxes: MutableList<MapBox>,
        minX: Float,
        maxX: Float,
        startZ: Float,
        endZ: Float,
        targetHeight: Float,
        steps: Int,
        tex: TextureType
    ) {
        val stepZ = (endZ - startZ) / steps
        val stepH = targetHeight / steps
        for (i in 0 until steps) {
            val zA = startZ + stepZ * i
            val zB = startZ + stepZ * (i + 1)
            boxes += MapBox(
                minX = minX,
                minY = 0f,
                minZ = min(zA, zB),
                maxX = maxX,
                maxY = stepH * (i + 1),
                maxZ = max(zA, zB),
                texture = tex
            )
        }
    }

    private fun buildGmConstruct(): GameMapData {
        val hw = 44f
        val hd = 44f
        val boxes = mutableListOf<MapBox>()
        addPerimeter(boxes, hw, hd, 9f, TextureType.RED_BRICK_URBAN)

        // Iconic central concrete courtyard slab (walkable step-up 0.18m)
        boxes += MapBox(-14f, 0f, -14f, 14f, 0.18f, 14f, TextureType.CONCRETE_FLOOR)

        // Classic gm_construct cyan water canal/pool on west plaza
        boxes += MapBox(-28f, 0f, -10f, -16f, 0.20f, 10f, TextureType.CONSTRUCT_WATER)
        boxes += MapBox(-29f, 0f, -11f, -28f, 0.75f, 11f, TextureType.CONCRETE_FLOOR)
        boxes += MapBox(-16f, 0f, -11f, -15f, 0.75f, 11f, TextureType.CONCRETE_FLOOR)

        // Iconic Red-Brick Apartment Tower (NE) & Concrete Dark-Room Bunker (NW)
        boxes += MapBox(18f, 0f, -22f, 30f, 11f, -10f, TextureType.RED_BRICK_URBAN)
        boxes += MapBox(-32f, 0f, -28f, -18f, 5.8f, -16f, TextureType.TECH_WALL)

        // Iconic Sandbox Dev-Measure Ramp & Observation Tower (SE & SW) with climbable stepped stairs!
        boxes += MapBox(20f, 0f, 14f, 30f, 4.2f, 24f, TextureType.SOURCE_DEV_GRID)
        addSteppedRampZ(boxes, minX = 17.2f, maxX = 20.0f, startZ = 24f, endZ = 14f, targetHeight = 4.2f, steps = 10, tex = TextureType.SOURCE_DEV_GRID)
        boxes += MapBox(-28f, 0f, 16f, -19f, 3.2f, 24f, TextureType.DARKRP_PLASTER)
        addSteppedRampZ(boxes, minX = -19.0f, maxX = -16.5f, startZ = 24f, endZ = 16f, targetHeight = 3.2f, steps = 8, tex = TextureType.CONCRETE_FLOOR)

        // Mid-court Source crates & shipping containers
        boxes += MapBox(-4f, 0.18f, -4f, -1.2f, 1.8f, -1.2f, TextureType.WOOD_CRATE)
        boxes += MapBox(1.5f, 0.18f, 1.5f, 4.5f, 2.0f, 4.5f, TextureType.WOOD_CRATE)
        boxes += MapBox(-1.2f, 2.0f, 1.8f, 1.2f, 3.3f, 3.8f, TextureType.WOOD_CRATE)
        boxes += MapBox(-10f, 0.18f, 5f, -5.5f, 2.9f, 10.5f, TextureType.CONTAINER_BLUE)
        boxes += MapBox(6f, 0.18f, -10.5f, 10.5f, 2.9f, -5f, TextureType.CONTAINER_ORANGE)

        // Flank barriers & cover
        boxes += MapBox(-9f, 0f, 23f, -2f, 1.45f, 24.8f, TextureType.HAZARD_BARRIER)
        boxes += MapBox(2f, 0f, 23f, 9f, 1.45f, 24.8f, TextureType.HAZARD_BARRIER)
        boxes += MapBox(-9f, 0f, -24.8f, -2f, 1.45f, -23f, TextureType.HAZARD_BARRIER)
        boxes += MapBox(2f, 0f, -24.8f, 9f, 1.45f, -23f, TextureType.HAZARD_BARRIER)
        boxes += MapBox(32f, 0f, -3f, 37f, 2.8f, 3f, TextureType.CONTAINER_BLUE)
        boxes += MapBox(-37f, 0f, -3f, -32f, 2.8f, 3f, TextureType.CONTAINER_ORANGE)

        val props = listOf(
            AnimatedMapProp("construct_lift", MapPropType.MOVING_PLATFORM, 13.5f, 1.8f, 14f, 3.4f, 0.35f, 3.4f, moveAxisY = 1f, amplitude = 1.6f, speed = 0.9f, r = 0.25f, g = 0.78f, b = 0.94f),
            AnimatedMapProp("construct_gate", MapPropType.SLIDING_GATE, 0f, 1.4f, -14.2f, 4.8f, 2.6f, 0.35f, moveAxisX = 1f, amplitude = 3.2f, speed = 0.65f, r = 0.92f, g = 0.56f, b = 0.18f),
            AnimatedMapProp("construct_fan_1", MapPropType.VENT_FAN, -17.8f, 3.6f, -22f, 2.0f, 2.0f, 0.24f, speed = 3.8f, r = 0.78f, g = 0.82f, b = 0.88f),
            AnimatedMapProp("construct_beacon_ne", MapPropType.BEACON_LIGHT, 24f, 11.4f, -16f, 0.65f, 0.65f, 0.65f, speed = 3.2f, r = 1.0f, g = 0.35f, b = 0.22f),
            AnimatedMapProp("construct_beacon_se", MapPropType.BEACON_LIGHT, 25f, 4.6f, 19f, 0.55f, 0.55f, 0.55f, speed = 2.6f, phaseOffset = 1.4f, r = 0.18f, g = 0.90f, b = 1.0f)
        )

        return GameMapData(
            id = MapId.GM_CONSTRUCT,
            halfWidth = hw,
            halfDepth = hd,
            floorTexture = TextureType.GRASS_FLATGRASS,
            skyTopColor = floatArrayOf(0.24f, 0.56f, 0.88f),
            skyHorizonColor = floatArrayOf(0.76f, 0.88f, 0.96f),
            fogColor = floatArrayOf(0.72f, 0.84f, 0.92f),
            boxes = boxes,
            spawns = standardSpawns(36f),
            pickups = listOf(
                PickupSpawn(0f, 0f, true),
                PickupSpawn(-22f, 0f, false),
                PickupSpawn(22f, 0f, true),
                PickupSpawn(0f, 17f, false),
                PickupSpawn(0f, -17f, true),
                PickupSpawn(-16f, 16f, false),
                PickupSpawn(16f, -16f, false)
            ),
            waypoints = listOf(
                0f to 0f, -12f to 0f, 12f to 0f, 0f to 15f, 0f to -15f,
                -22f to 0f, 24f to 0f, -15f to 16f, 15f to 16f,
                -15f to -16f, 15f to -16f, 0f to 28f, 0f to -28f,
                -33f to 14f, 33f to -14f, -33f to -14f, 33f to 14f
            ),
            animatedProps = props
        )
    }

    private fun buildGmFlatgrass(): GameMapData {
        val hw = 46f
        val hd = 46f
        val boxes = mutableListOf<MapBox>()
        addPerimeter(boxes, hw, hd, 6f, TextureType.SOURCE_DEV_GRID)

        // Iconic Center Concrete Raised Structure (two-tier climbable center stage!)
        boxes += MapBox(-12f, 0f, -12f, 12f, 0.38f, 12f, TextureType.CONCRETE_FLOOR)
        boxes += MapBox(-7f, 0.38f, -7f, 7f, 0.72f, 7f, TextureType.CONCRETE_FLOOR)
        // Four corner concrete pillars on center platform
        boxes += MapBox(-6.6f, 0.72f, -6.6f, -4.8f, 5.2f, -4.8f, TextureType.CONCRETE_FLOOR)
        boxes += MapBox(4.8f, 0.72f, -6.6f, 6.6f, 5.2f, -4.8f, TextureType.CONCRETE_FLOOR)
        boxes += MapBox(-6.6f, 0.72f, 4.8f, -4.8f, 5.2f, 6.6f, TextureType.CONCRETE_FLOOR)
        boxes += MapBox(4.8f, 0.72f, 4.8f, 6.6f, 5.2f, 6.6f, TextureType.CONCRETE_FLOOR)

        // Sandbox cover props spawned around flatgrass
        boxes += MapBox(-24f, 0f, -4f, -18f, 2.8f, 4f, TextureType.CONTAINER_BLUE)
        boxes += MapBox(18f, 0f, -4f, 24f, 2.8f, 4f, TextureType.CONTAINER_ORANGE)
        boxes += MapBox(-26f, 0f, 18f, -19f, 3.6f, 23f, TextureType.SOURCE_DEV_GRID)
        boxes += MapBox(19f, 0f, -23f, 26f, 3.6f, -18f, TextureType.SOURCE_DEV_GRID)
        boxes += MapBox(19f, 0f, 18f, 26f, 2.8f, 23f, TextureType.CONTAINER_BLUE)
        boxes += MapBox(-26f, 0f, -23f, -19f, 2.8f, -18f, TextureType.CONTAINER_ORANGE)

        // Scattered wooden crates & barriers for long-range fights
        boxes += MapBox(-14f, 0f, 24f, -7f, 1.45f, 25.8f, TextureType.HAZARD_BARRIER)
        boxes += MapBox(7f, 0f, 24f, 14f, 1.45f, 25.8f, TextureType.HAZARD_BARRIER)
        boxes += MapBox(-14f, 0f, -25.8f, -7f, 1.45f, -24f, TextureType.HAZARD_BARRIER)
        boxes += MapBox(7f, 0f, -25.8f, 14f, 1.45f, -24f, TextureType.HAZARD_BARRIER)
        boxes += MapBox(-2.2f, 0.72f, -2.2f, 0.2f, 2.1f, 0.2f, TextureType.WOOD_CRATE)
        boxes += MapBox(1.5f, 0.72f, 1.2f, 3.8f, 2.0f, 3.5f, TextureType.WOOD_CRATE)
        boxes += MapBox(-36f, 0f, -14f, -33f, 2.2f, -11f, TextureType.WOOD_CRATE)
        boxes += MapBox(33f, 0f, 11f, 36f, 2.2f, 14f, TextureType.WOOD_CRATE)

        return GameMapData(
            id = MapId.GM_FLATGRASS,
            halfWidth = hw,
            halfDepth = hd,
            floorTexture = TextureType.GRASS_FLATGRASS,
            skyTopColor = floatArrayOf(0.20f, 0.54f, 0.90f),
            skyHorizonColor = floatArrayOf(0.78f, 0.90f, 0.98f),
            fogColor = floatArrayOf(0.75f, 0.87f, 0.95f),
            boxes = boxes,
            spawns = standardSpawns(38f),
            pickups = listOf(
                PickupSpawn(0f, 0f, true),
                PickupSpawn(-16f, 0f, false),
                PickupSpawn(16f, 0f, true),
                PickupSpawn(0f, 18f, false),
                PickupSpawn(0f, -18f, true),
                PickupSpawn(-30f, 0f, false),
                PickupSpawn(30f, 0f, false)
            ),
            waypoints = listOf(
                0f to 0f, -14f to 0f, 14f to 0f, 0f to 16f, 0f to -16f,
                -30f to 0f, 30f to 0f, -16f to 20f, 16f to 20f,
                -16f to -20f, 16f to -20f, 0f to 31f, 0f to -31f,
                -33f to 26f, 33f to -26f, -33f to -26f, 33f to 26f
            ),
            animatedProps = listOf(
                AnimatedMapProp("flat_hover_n", MapPropType.MOVING_PLATFORM, 0f, 1.8f, 15f, 3.6f, 0.35f, 3.6f, moveAxisY = 1f, amplitude = 1.1f, speed = 1.0f, r = 0.16f, g = 0.85f, b = 0.95f),
                AnimatedMapProp("flat_beacon_c", MapPropType.BEACON_LIGHT, -5.7f, 5.5f, -5.7f, 0.55f, 0.55f, 0.55f, speed = 3.0f, r = 0.2f, g = 0.95f, b = 1.0f),
                AnimatedMapProp("flat_beacon_d", MapPropType.BEACON_LIGHT, 5.7f, 5.5f, 5.7f, 0.55f, 0.55f, 0.55f, speed = 3.0f, phaseOffset = 1.5f, r = 1.0f, g = 0.55f, b = 0.15f)
            )
        )
    }

    private fun buildGmBigCity(): GameMapData {
        val hw = 46f
        val hd = 46f
        val boxes = mutableListOf<MapBox>()
        addPerimeter(boxes, hw, hd, 12f, TextureType.RED_BRICK_URBAN)

        // Towering Skyscraper City Blocks creating authentic gm_bigcity streets & alleys
        boxes += MapBox(-34f, 0f, -26f, -20f, 14f, -12f, TextureType.RED_BRICK_URBAN)
        boxes += MapBox(20f, 0f, -26f, 34f, 14f, -12f, TextureType.TECH_WALL)
        boxes += MapBox(-34f, 0f, 12f, -20f, 14f, 26f, TextureType.TECH_WALL)
        boxes += MapBox(20f, 0f, 12f, 34f, 14f, 26f, TextureType.RED_BRICK_URBAN)

        // Mid-city Overpass Pillars & Commercial Plaza Blocks
        boxes += MapBox(-12f, 0f, -10f, -5f, 8.5f, -4f, TextureType.DARKRP_PLASTER)
        boxes += MapBox(5f, 0f, 4f, 12f, 8.5f, 10f, TextureType.DARKRP_PLASTER)
        boxes += MapBox(-12f, 0f, 4f, -6f, 6.5f, 10f, TextureType.CONCRETE_FLOOR)
        boxes += MapBox(6f, 0f, -10f, 12f, 6.5f, -4f, TextureType.CONCRETE_FLOOR)

        // Center Square Container Barricades & Street Props
        boxes += MapBox(-2.2f, 0f, -1.8f, 2.2f, 2.7f, 1.8f, TextureType.CONTAINER_ORANGE)
        boxes += MapBox(-26f, 0f, -3f, -20f, 2.8f, 3f, TextureType.CONTAINER_BLUE)
        boxes += MapBox(20f, 0f, -3f, 26f, 2.8f, 3f, TextureType.CONTAINER_BLUE)
        boxes += MapBox(-5f, 0f, 22f, 5f, 1.45f, 23.8f, TextureType.HAZARD_BARRIER)
        boxes += MapBox(-5f, 0f, -23.8f, 5f, 1.45f, -22f, TextureType.HAZARD_BARRIER)
        boxes += MapBox(-16f, 0f, 0f, -14f, 1.6f, 2f, TextureType.WOOD_CRATE)
        boxes += MapBox(14f, 0f, -2f, 16f, 1.6f, 0f, TextureType.WOOD_CRATE)

        return GameMapData(
            id = MapId.GM_BIGCITY,
            halfWidth = hw,
            halfDepth = hd,
            floorTexture = TextureType.ASPHALT_ROAD,
            skyTopColor = floatArrayOf(0.16f, 0.24f, 0.36f),
            skyHorizonColor = floatArrayOf(0.58f, 0.66f, 0.76f),
            fogColor = floatArrayOf(0.54f, 0.62f, 0.70f),
            boxes = boxes,
            spawns = standardSpawns(38f),
            pickups = listOf(
                PickupSpawn(-16f, 8f, false),
                PickupSpawn(16f, -8f, true),
                PickupSpawn(0f, 14f, true),
                PickupSpawn(0f, -14f, false),
                PickupSpawn(-32f, 0f, true),
                PickupSpawn(32f, 0f, false)
            ),
            waypoints = listOf(
                0f to 12f, 0f to -12f, -16f to 0f, 16f to 0f,
                -29f to 0f, 29f to 0f, -16f to 18f, 16f to 18f,
                -16f to -18f, 16f to -18f, 0f to 30f, 0f to -30f,
                -39f to 18f, 39f to -18f, -39f to -18f, 39f to 18f
            ),
            animatedProps = listOf(
                AnimatedMapProp("bigcity_fan_1", MapPropType.VENT_FAN, -8.5f, 6.2f, -10.2f, 2.2f, 2.2f, 0.25f, speed = 3.5f, r = 0.72f, g = 0.76f, b = 0.82f),
                AnimatedMapProp("bigcity_beacon_nw", MapPropType.BEACON_LIGHT, -27f, 14.4f, -19f, 0.75f, 0.75f, 0.75f, speed = 2.8f, r = 1.0f, g = 0.25f, b = 0.20f),
                AnimatedMapProp("bigcity_beacon_se", MapPropType.BEACON_LIGHT, 27f, 14.4f, 19f, 0.75f, 0.75f, 0.75f, speed = 2.8f, phaseOffset = 1.5f, r = 0.20f, g = 0.75f, b = 1.0f)
            )
        )
    }

    private fun buildRpDowntown(): GameMapData {
        val hw = 42f
        val hd = 42f
        val boxes = mutableListOf<MapBox>()
        addPerimeter(boxes, hw, hd, 9.5f, TextureType.DARKRP_PLASTER)

        // Town Square Fountain Plaza (classic DarkRP spawn landmark!)
        boxes += MapBox(-5.5f, 0f, -5.5f, 5.5f, 0.35f, 5.5f, TextureType.CONCRETE_FLOOR)
        boxes += MapBox(-3.6f, 0.35f, -3.6f, 3.6f, 0.72f, 3.6f, TextureType.CONSTRUCT_WATER)
        boxes += MapBox(-1.1f, 0.72f, -1.1f, 1.1f, 3.4f, 1.1f, TextureType.STONE_DOJO)

        // Bank, Police Department, Gun Shop & Hotel Buildings
        boxes += MapBox(-28f, 0f, -24f, -14f, 7.2f, -10f, TextureType.DARKRP_PLASTER)
        boxes += MapBox(14f, 0f, -24f, 28f, 7.2f, -10f, TextureType.RED_BRICK_URBAN)
        boxes += MapBox(-28f, 0f, 10f, -14f, 7.2f, 24f, TextureType.RED_BRICK_URBAN)
        boxes += MapBox(14f, 0f, 10f, 28f, 7.2f, 24f, TextureType.DARKRP_PLASTER)

        // Market Stalls, Alley Crates & Police Roadblocks
        boxes += MapBox(-34f, 0f, -3f, -28f, 2.8f, 3f, TextureType.CONTAINER_BLUE)
        boxes += MapBox(28f, 0f, -3f, 34f, 2.8f, 3f, TextureType.CONTAINER_ORANGE)
        boxes += MapBox(-9f, 0f, 17f, -2f, 1.45f, 18.8f, TextureType.HAZARD_BARRIER)
        boxes += MapBox(2f, 0f, -18.8f, 9f, 1.45f, -17f, TextureType.HAZARD_BARRIER)
        boxes += MapBox(-11f, 0f, -2f, -8.5f, 1.55f, 0.5f, TextureType.WOOD_CRATE)
        boxes += MapBox(8.5f, 0f, -0.5f, 11f, 1.55f, 2f, TextureType.WOOD_CRATE)

        return GameMapData(
            id = MapId.RP_DOWNTOWN,
            halfWidth = hw,
            halfDepth = hd,
            floorTexture = TextureType.ASPHALT_ROAD,
            skyTopColor = floatArrayOf(0.18f, 0.42f, 0.76f),
            skyHorizonColor = floatArrayOf(0.84f, 0.76f, 0.64f),
            fogColor = floatArrayOf(0.76f, 0.72f, 0.66f),
            boxes = boxes,
            spawns = standardSpawns(34f),
            pickups = listOf(
                PickupSpawn(-8f, 0f, true),
                PickupSpawn(8f, 0f, false),
                PickupSpawn(0f, 11f, false),
                PickupSpawn(0f, -11f, true),
                PickupSpawn(-21f, 0f, false),
                PickupSpawn(21f, 0f, true)
            ),
            waypoints = listOf(
                -8f to 0f, 8f to 0f, 0f to 9f, 0f to -9f,
                -21f to 0f, 21f to 0f, -11f to 16f, 11f to 16f,
                -11f to -16f, 11f to -16f, 0f to 27f, 0f to -27f,
                -35f to 14f, 35f to -14f, -35f to -14f, 35f to 14f
            ),
            animatedProps = listOf(
                AnimatedMapProp("rp_beacon_fountain", MapPropType.BEACON_LIGHT, 0f, 3.8f, 0f, 0.60f, 0.60f, 0.60f, speed = 2.4f, r = 0.24f, g = 0.86f, b = 1.0f),
                AnimatedMapProp("rp_fan_bank", MapPropType.VENT_FAN, -21f, 5.2f, -9.8f, 1.9f, 1.9f, 0.24f, speed = 3.2f, r = 0.74f, g = 0.78f, b = 0.84f)
            )
        )
    }

    private fun buildDustArena(): GameMapData {
        val hw = 42f
        val hd = 42f
        val boxes = mutableListOf<MapBox>()
        addPerimeter(boxes, hw, hd, 8f, TextureType.SANDSTONE_BRICK)

        boxes += MapBox(-16f, 0f, -2.5f, -4.5f, 5.5f, 2.5f, TextureType.SANDSTONE_BRICK)
        boxes += MapBox(4.5f, 0f, -2.5f, 16f, 5.5f, 2.5f, TextureType.SANDSTONE_BRICK)
        boxes += MapBox(-1.6f, 0f, -1.6f, 1.6f, 1.45f, 1.6f, TextureType.WOOD_CRATE)
        boxes += MapBox(-1.0f, 1.45f, -1.0f, 1.0f, 2.55f, 1.0f, TextureType.WOOD_CRATE)

        boxes += MapBox(-30f, 0f, -15f, -21f, 5.2f, -9f, TextureType.SANDSTONE_BRICK)
        boxes += MapBox(-30f, 0f, 9f, -21f, 5.2f, 15f, TextureType.SANDSTONE_BRICK)
        boxes += MapBox(-34f, 0f, -3f, -27f, 2.8f, 3f, TextureType.CONTAINER_ORANGE)
        boxes += MapBox(-24f, 0f, -2f, -21.5f, 1.5f, 0.5f, TextureType.WOOD_CRATE)
        boxes += MapBox(-34f, 0f, 20f, -30.5f, 1.8f, 23.5f, TextureType.WOOD_CRATE)
        boxes += MapBox(-34f, 0f, -23.5f, -30.5f, 1.8f, -20f, TextureType.WOOD_CRATE)

        boxes += MapBox(21f, 0f, -15f, 30f, 5.2f, -9f, TextureType.SANDSTONE_BRICK)
        boxes += MapBox(21f, 0f, 9f, 30f, 5.2f, 15f, TextureType.SANDSTONE_BRICK)
        boxes += MapBox(27f, 0f, -3f, 34f, 2.8f, 3f, TextureType.CONTAINER_BLUE)
        boxes += MapBox(21.5f, 0f, 1.0f, 24f, 1.5f, 3.2f, TextureType.WOOD_CRATE)
        boxes += MapBox(30.5f, 0f, -23.5f, 34f, 1.8f, -20f, TextureType.WOOD_CRATE)
        boxes += MapBox(30.5f, 0f, 20f, 34f, 1.8f, 23.5f, TextureType.WOOD_CRATE)

        boxes += MapBox(-10f, 0f, 23f, -3f, 1.45f, 24.8f, TextureType.HAZARD_BARRIER)
        boxes += MapBox(3f, 0f, 23f, 10f, 1.45f, 24.8f, TextureType.HAZARD_BARRIER)
        boxes += MapBox(-10f, 0f, -24.8f, -3f, 1.45f, -23f, TextureType.HAZARD_BARRIER)
        boxes += MapBox(3f, 0f, -24.8f, 10f, 1.45f, -23f, TextureType.HAZARD_BARRIER)

        boxes += MapBox(-11f, 0f, 11f, -8.2f, 1.6f, 13.8f, TextureType.WOOD_CRATE)
        boxes += MapBox(8.2f, 0f, -13.8f, 11f, 1.6f, -11f, TextureType.WOOD_CRATE)
        boxes += MapBox(-11f, 0f, -13.8f, -8.2f, 1.6f, -11f, TextureType.WOOD_CRATE)
        boxes += MapBox(8.2f, 0f, 11f, 11f, 1.6f, 13.8f, TextureType.WOOD_CRATE)

        return GameMapData(
            id = MapId.DUST_ARENA,
            halfWidth = hw,
            halfDepth = hd,
            floorTexture = TextureType.SAND_GROUND,
            skyTopColor = floatArrayOf(0.18f, 0.38f, 0.65f),
            skyHorizonColor = floatArrayOf(0.88f, 0.64f, 0.42f),
            fogColor = floatArrayOf(0.82f, 0.65f, 0.48f),
            boxes = boxes,
            spawns = standardSpawns(34f),
            pickups = listOf(
                PickupSpawn(-18f, 0f, false),
                PickupSpawn(18f, 0f, true),
                PickupSpawn(0f, 16f, false),
                PickupSpawn(0f, -16f, true),
                PickupSpawn(-28f, 18f, false),
                PickupSpawn(28f, -18f, true)
            ),
            waypoints = listOf(
                -36f to 0f, -18f to 0f, 0f to 8f, 0f to -8f,
                18f to 0f, 36f to 0f, -16f to 18f, 16f to 18f,
                -16f to -18f, 16f to -18f, 0f to 28f, 0f to -28f,
                -36f to 18f, 36f to -18f
            ),
            animatedProps = listOf(
                AnimatedMapProp("dust_gate_mid", MapPropType.SLIDING_GATE, 0f, 1.4f, 0f, 3.6f, 2.6f, 0.36f, moveAxisX = 1f, amplitude = 2.6f, speed = 0.6f, r = 0.86f, g = 0.60f, b = 0.24f),
                AnimatedMapProp("dust_beacon_a", MapPropType.BEACON_LIGHT, -25.5f, 5.6f, -12f, 0.55f, 0.55f, 0.55f, speed = 2.9f, r = 1.0f, g = 0.62f, b = 0.16f),
                AnimatedMapProp("dust_beacon_b", MapPropType.BEACON_LIGHT, 25.5f, 5.6f, 12f, 0.55f, 0.55f, 0.55f, speed = 2.9f, phaseOffset = 1.4f, r = 0.20f, g = 0.85f, b = 1.0f)
            )
        )
    }

    private fun buildStrikeWarehouse(): GameMapData {
        val hw = 38f
        val hd = 38f
        val boxes = mutableListOf<MapBox>()
        addPerimeter(boxes, hw, hd, 8.5f, TextureType.TECH_WALL)

        boxes += MapBox(-9f, 0f, -4.5f, -2.5f, 3.0f, 4.5f, TextureType.CONTAINER_BLUE)
        boxes += MapBox(2.5f, 0f, -4.5f, 9f, 3.0f, 4.5f, TextureType.CONTAINER_ORANGE)
        boxes += MapBox(-7.2f, 3.0f, -2.2f, -4.2f, 4.6f, 2.2f, TextureType.WOOD_CRATE)

        boxes += MapBox(-22f, 0f, -20f, -16f, 7.5f, -14f, TextureType.SOURCE_DEV_GRID)
        boxes += MapBox(16f, 0f, -20f, 22f, 7.5f, -14f, TextureType.SOURCE_DEV_GRID)
        boxes += MapBox(-22f, 0f, 14f, -16f, 7.5f, 20f, TextureType.SOURCE_DEV_GRID)
        boxes += MapBox(16f, 0f, 14f, 22f, 7.5f, 20f, TextureType.SOURCE_DEV_GRID)

        boxes += MapBox(-31f, 0f, -5f, -24f, 2.9f, 5f, TextureType.CONTAINER_ORANGE)
        boxes += MapBox(24f, 0f, -5f, 31f, 2.9f, 5f, TextureType.CONTAINER_BLUE)

        boxes += MapBox(-14f, 0f, -1.5f, -11.5f, 1.5f, 1.5f, TextureType.WOOD_CRATE)
        boxes += MapBox(11.5f, 0f, -1.5f, 14f, 1.5f, 1.5f, TextureType.WOOD_CRATE)
        boxes += MapBox(-6f, 0f, 19f, 6f, 1.45f, 21f, TextureType.HAZARD_BARRIER)
        boxes += MapBox(-6f, 0f, -21f, 6f, 1.45f, -19f, TextureType.HAZARD_BARRIER)

        boxes += MapBox(-28f, 0f, 21f, -24.5f, 1.8f, 24.5f, TextureType.WOOD_CRATE)
        boxes += MapBox(24.5f, 0f, -24.5f, 28f, 1.8f, -21f, TextureType.WOOD_CRATE)

        return GameMapData(
            id = MapId.STRIKE_WAREHOUSE,
            halfWidth = hw,
            halfDepth = hd,
            floorTexture = TextureType.CONCRETE_FLOOR,
            skyTopColor = floatArrayOf(0.06f, 0.09f, 0.14f),
            skyHorizonColor = floatArrayOf(0.18f, 0.24f, 0.34f),
            fogColor = floatArrayOf(0.14f, 0.18f, 0.24f),
            boxes = boxes,
            spawns = standardSpawns(30.5f),
            pickups = listOf(
                PickupSpawn(0f, 0f, true),
                PickupSpawn(-18f, 0f, false),
                PickupSpawn(18f, 0f, false),
                PickupSpawn(0f, 13f, true),
                PickupSpawn(0f, -13f, true),
                PickupSpawn(-33f, 0f, false)
            ),
            waypoints = listOf(
                0f to 0f, -18f to 0f, 18f to 0f, -33f to 0f, 33f to 0f,
                0f to 13f, 0f to -13f, -12f to 14f, 12f to 14f, -12f to -14f, 12f to -14f,
                0f to 25f, 0f to -25f
            ),
            animatedProps = listOf(
                AnimatedMapProp("wh_fan_w", MapPropType.VENT_FAN, -37.7f, 5.2f, 0f, 0.28f, 2.8f, 2.8f, speed = 4.5f, r = 0.72f, g = 0.78f, b = 0.85f),
                AnimatedMapProp("wh_fan_e", MapPropType.VENT_FAN, 37.7f, 5.2f, 0f, 0.28f, 2.8f, 2.8f, speed = 4.5f, phaseOffset = 1.1f, r = 0.72f, g = 0.78f, b = 0.85f),
                AnimatedMapProp("wh_gate_n", MapPropType.SLIDING_GATE, 0f, 1.5f, -13.5f, 5.0f, 2.8f, 0.40f, moveAxisX = 1f, amplitude = 4.2f, speed = 0.75f, r = 0.96f, g = 0.64f, b = 0.16f),
                AnimatedMapProp("wh_beacon_1", MapPropType.BEACON_LIGHT, -19f, 7.8f, -17f, 0.6f, 0.6f, 0.6f, speed = 3.6f, r = 1.0f, g = 0.28f, b = 0.18f),
                AnimatedMapProp("wh_beacon_2", MapPropType.BEACON_LIGHT, 19f, 7.8f, 17f, 0.6f, 0.6f, 0.6f, speed = 3.6f, phaseOffset = 1.5f, r = 0.15f, g = 0.88f, b = 1.0f)
            )
        )
    }

    private fun buildCaracasPlaza(): GameMapData {
        val hw = 42f
        val hd = 42f
        val boxes = mutableListOf<MapBox>()
        addPerimeter(boxes, hw, hd, 9.5f, TextureType.RED_BRICK_URBAN)

        boxes += MapBox(-4.5f, 0f, -4.5f, 4.5f, 0.85f, 4.5f, TextureType.CONCRETE_FLOOR)
        boxes += MapBox(-1.6f, 0.85f, -1.6f, 1.6f, 11.5f, 1.6f, TextureType.STONE_DOJO)

        boxes += MapBox(-26f, 0f, -15f, -17f, 2.9f, -10.5f, TextureType.CONTAINER_ORANGE)
        boxes += MapBox(17f, 0f, 10.5f, 26f, 2.9f, 15f, TextureType.CONTAINER_BLUE)
        boxes += MapBox(-27f, 0f, 8f, -16f, 5.6f, 16f, TextureType.RED_BRICK_URBAN)
        boxes += MapBox(16f, 0f, -16f, 27f, 5.6f, -8f, TextureType.RED_BRICK_URBAN)

        boxes += MapBox(-36f, 0f, -3.5f, -29f, 8.5f, 3.5f, TextureType.TECH_WALL)
        boxes += MapBox(29f, 0f, -3.5f, 36f, 8.5f, 3.5f, TextureType.TECH_WALL)

        boxes += MapBox(-11f, 0f, 21f, -4f, 1.45f, 22.8f, TextureType.HAZARD_BARRIER)
        boxes += MapBox(4f, 0f, 21f, 11f, 1.45f, 22.8f, TextureType.HAZARD_BARRIER)
        boxes += MapBox(-11f, 0f, -22.8f, -4f, 1.45f, -21f, TextureType.HAZARD_BARRIER)
        boxes += MapBox(4f, 0f, -22.8f, 11f, 1.45f, -21f, TextureType.HAZARD_BARRIER)
        boxes += MapBox(-9.5f, 0f, -1.4f, -7.2f, 1.55f, 1.4f, TextureType.WOOD_CRATE)
        boxes += MapBox(7.2f, 0f, -1.4f, 9.5f, 1.55f, 1.4f, TextureType.WOOD_CRATE)

        return GameMapData(
            id = MapId.CARACAS_PLAZA,
            halfWidth = hw,
            halfDepth = hd,
            floorTexture = TextureType.ASPHALT_ROAD,
            skyTopColor = floatArrayOf(0.14f, 0.44f, 0.80f),
            skyHorizonColor = floatArrayOf(0.70f, 0.82f, 0.94f),
            fogColor = floatArrayOf(0.66f, 0.76f, 0.86f),
            boxes = boxes,
            spawns = standardSpawns(34f),
            pickups = listOf(
                PickupSpawn(-12f, 0f, false),
                PickupSpawn(12f, 0f, true),
                PickupSpawn(0f, 16f, true),
                PickupSpawn(0f, -16f, false),
                PickupSpawn(-28f, 0f, false),
                PickupSpawn(28f, 0f, true)
            ),
            waypoints = listOf(
                -12f to 0f, 12f to 0f, 0f to 11f, 0f to -11f,
                -26f to 0f, 26f to 0f, -19f to 20f, 19f to 20f,
                -19f to -20f, 19f to -20f, 0f to 28f, 0f to -28f,
                -38f to 16f, 38f to -16f
            ),
            animatedProps = listOf(
                AnimatedMapProp("ccs_beacon_obelisk", MapPropType.BEACON_LIGHT, 0f, 12.0f, 0f, 0.72f, 0.72f, 0.72f, speed = 2.6f, r = 1.0f, g = 0.82f, b = 0.16f),
                AnimatedMapProp("ccs_fan_w", MapPropType.VENT_FAN, -29f, 5.4f, 0f, 0.25f, 2.2f, 2.2f, speed = 3.6f, r = 0.75f, g = 0.80f, b = 0.86f)
            )
        )
    }

    private fun buildShibuyaTorneo(): GameMapData {
        val hw = 40f
        val hd = 40f
        val boxes = mutableListOf<MapBox>()
        addPerimeter(boxes, hw, hd, 10f, TextureType.NEON_CONCRETE)

        boxes += MapBox(-9f, 0f, -9f, 9f, 0.7f, 9f, TextureType.STONE_DOJO)
        boxes += MapBox(-8.6f, 0.7f, -8.6f, -6.8f, 5.2f, -6.8f, TextureType.SOURCE_DEV_GRID)
        boxes += MapBox(6.8f, 0.7f, -8.6f, 8.6f, 5.2f, -6.8f, TextureType.SOURCE_DEV_GRID)
        boxes += MapBox(-8.6f, 0.7f, 6.8f, -6.8f, 5.2f, 8.6f, TextureType.SOURCE_DEV_GRID)
        boxes += MapBox(6.8f, 0.7f, 6.8f, 8.6f, 5.2f, 8.6f, TextureType.SOURCE_DEV_GRID)

        boxes += MapBox(-26f, 0f, -20f, -18f, 8.5f, -12f, TextureType.NEON_CONCRETE)
        boxes += MapBox(18f, 0f, -20f, 26f, 8.5f, -12f, TextureType.NEON_CONCRETE)
        boxes += MapBox(-26f, 0f, 12f, -18f, 8.5f, 20f, TextureType.NEON_CONCRETE)
        boxes += MapBox(18f, 0f, 12f, 26f, 8.5f, 20f, TextureType.NEON_CONCRETE)

        boxes += MapBox(-32f, 0f, -4f, -25f, 2.8f, 4f, TextureType.CONTAINER_BLUE)
        boxes += MapBox(25f, 0f, -4f, 32f, 2.8f, 4f, TextureType.CONTAINER_ORANGE)
        boxes += MapBox(-6f, 0f, 22f, 6f, 1.4f, 23.8f, TextureType.HAZARD_BARRIER)
        boxes += MapBox(-6f, 0f, -23.8f, 6f, 1.4f, -22f, TextureType.HAZARD_BARRIER)

        return GameMapData(
            id = MapId.SHIBUYA_TORNEO,
            halfWidth = hw,
            halfDepth = hd,
            floorTexture = TextureType.NEON_CONCRETE,
            skyTopColor = floatArrayOf(0.03f, 0.04f, 0.12f),
            skyHorizonColor = floatArrayOf(0.14f, 0.10f, 0.28f),
            fogColor = floatArrayOf(0.10f, 0.09f, 0.22f),
            boxes = boxes,
            spawns = standardSpawns(32f),
            pickups = listOf(
                PickupSpawn(0f, 0f, true),
                PickupSpawn(-15f, 0f, false),
                PickupSpawn(15f, 0f, false),
                PickupSpawn(0f, 15f, true),
                PickupSpawn(0f, -15f, false),
                PickupSpawn(-34f, 0f, true)
            ),
            waypoints = listOf(
                0f to 0f, -14f to 0f, 14f to 0f, 0f to 14f, 0f to -14f,
                -34f to 0f, 34f to 0f, -19f to 22f, 19f to 22f,
                -19f to -22f, 19f to -22f, 0f to 28f, 0f to -28f
            ),
            animatedProps = listOf(
                AnimatedMapProp("shibuya_plat_w", MapPropType.MOVING_PLATFORM, -13f, 2.2f, 0f, 3.0f, 0.32f, 3.0f, moveAxisY = 1f, amplitude = 1.35f, speed = 1.15f, r = 0.68f, g = 0.24f, b = 1.0f),
                AnimatedMapProp("shibuya_plat_e", MapPropType.MOVING_PLATFORM, 13f, 2.2f, 0f, 3.0f, 0.32f, 3.0f, moveAxisY = 1f, amplitude = 1.35f, speed = 1.15f, phaseOffset = 2.4f, r = 0.12f, g = 0.92f, b = 1.0f),
                AnimatedMapProp("shibuya_beacon_nw", MapPropType.BEACON_LIGHT, -22f, 8.9f, -16f, 0.7f, 0.7f, 0.7f, speed = 4.0f, r = 0.85f, g = 0.25f, b = 1.0f),
                AnimatedMapProp("shibuya_beacon_se", MapPropType.BEACON_LIGHT, 22f, 8.9f, 16f, 0.7f, 0.7f, 0.7f, speed = 4.0f, phaseOffset = 1.6f, r = 0.14f, g = 0.94f, b = 1.0f)
            )
        )
    }

    private fun standardSpawns(zDist: Float): List<SpawnPoint> = listOf(
        SpawnPoint(0f, 0f, zDist, 180f, true),
        SpawnPoint(-6.5f, 0f, zDist + 0.5f, 175f, true),
        SpawnPoint(6.5f, 0f, zDist + 0.5f, 185f, true),
        SpawnPoint(-13f, 0f, zDist - 1f, 170f, true),
        SpawnPoint(13f, 0f, zDist - 1f, 190f, true),

        SpawnPoint(0f, 0f, -zDist, 0f, false),
        SpawnPoint(-6.5f, 0f, -zDist - 0.5f, 5f, false),
        SpawnPoint(6.5f, 0f, -zDist - 0.5f, -5f, false),
        SpawnPoint(-13f, 0f, -zDist + 1f, 10f, false),
        SpawnPoint(13f, 0f, -zDist + 1f, -10f, false)
    )

    fun raycastBoxes(
        ox: Float, oy: Float, oz: Float,
        dx: Float, dy: Float, dz: Float,
        maxDist: Float,
        boxes: List<MapBox>
    ): Float? {
        var closest = maxDist
        var hit = false
        for (box in boxes) {
            val t = rayVsAabb(ox, oy, oz, dx, dy, dz, box)
            if (t != null && t >= 0f && t < closest) {
                closest = t
                hit = true
            }
        }
        return if (hit) closest else null
    }

    fun rayVsAabb(
        ox: Float, oy: Float, oz: Float,
        dx: Float, dy: Float, dz: Float,
        b: MapBox
    ): Float? = rayVsBoxBounds(ox, oy, oz, dx, dy, dz, b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ)

    fun rayVsBoxBounds(
        ox: Float, oy: Float, oz: Float,
        dx: Float, dy: Float, dz: Float,
        minX: Float, minY: Float, minZ: Float,
        maxX: Float, maxY: Float, maxZ: Float
    ): Float? {
        var tmin = 0f
        var tmax = Float.MAX_VALUE

        if (kotlin.math.abs(dx) < 1e-6f) {
            if (ox < minX || ox > maxX) return null
        } else {
            val invD = 1f / dx
            var t1 = (minX - ox) * invD
            var t2 = (maxX - ox) * invD
            if (t1 > t2) { val tmp = t1; t1 = t2; t2 = tmp }
            tmin = max(tmin, t1)
            tmax = min(tmax, t2)
            if (tmin > tmax) return null
        }

        if (kotlin.math.abs(dy) < 1e-6f) {
            if (oy < minY || oy > maxY) return null
        } else {
            val invD = 1f / dy
            var t1 = (minY - oy) * invD
            var t2 = (maxY - oy) * invD
            if (t1 > t2) { val tmp = t1; t1 = t2; t2 = tmp }
            tmin = max(tmin, t1)
            tmax = min(tmax, t2)
            if (tmin > tmax) return null
        }

        if (kotlin.math.abs(dz) < 1e-6f) {
            if (oz < minZ || oz > maxZ) return null
        } else {
            val invD = 1f / dz
            var t1 = (minZ - oz) * invD
            var t2 = (maxZ - oz) * invD
            if (t1 > t2) { val tmp = t1; t1 = t2; t2 = tmp }
            tmin = max(tmin, t1)
            tmax = min(tmax, t2)
            if (tmin > tmax) return null
        }

        return tmin
    }
}
