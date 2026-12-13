package com.example.game.engine

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.game.model.GameMode
import com.example.game.model.GraphicsQuality
import com.example.game.model.HeadgearStyle
import com.example.game.model.HudState
import com.example.game.model.WeaponId
import com.example.game.model.WeaponSkin
import com.example.game.model.WeaponSlot
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class FpsGlRenderer(
    private val gameWorld: GameWorld,
    private val onHudUpdate: (HudState) -> Unit
) : GLSurfaceView.Renderer {

    @Volatile
    var isPaused: Boolean = false

    private var program = 0
    private var aPosition = 0
    private var aNormal = 0
    private var aTexCoord = 0

    private var uMVPMatrix = 0
    private var uModelMatrix = 0
    private var uTexture = 0
    private var uColorTint = 0
    private var uLightDir = 0
    private var uCameraPos = 0
    private var uFogColor = 0
    private var uFogDensity = 0
    private var uUseTexture = 0
    private var uFlashAmount = 0
    private var uUnlit = 0
    private var uSpecularStrength = 0
    private var uAlpha = 0

    private var textures: Map<TextureType, Int> = emptyMap()
    private lateinit var unitCube: MeshData
    private lateinit var unitCylinder: MeshData
    private lateinit var taperCylinder: MeshData
    private lateinit var coneCylinder: MeshData
    private lateinit var unitSphere: MeshData
    private lateinit var shadowDisc: MeshData
    private lateinit var stormWallMesh: MeshData
    private lateinit var knifeBladeMesh: MeshData
    private lateinit var clawBladeMesh: MeshData
    private lateinit var katanaBladeMesh: MeshData
    private lateinit var torusRingMesh: MeshData
    private lateinit var fragGrenadeMesh: MeshData
    private lateinit var floorMesh: MeshData
    private lateinit var batchedMapMeshes: List<Pair<TextureType, MeshData>>

    private val projectionMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val viewmodelProjMatrix = FloatArray(16)

    private var viewportWidth = 1
    private var viewportHeight = 1
    private var lastFrameNs = 0L
    private var hudAccumSec = 0f
    private var fpsAccumSec = 0f
    private var fpsFrames = 0
    private var animTime = 0f
    private var boundVboId = 0
    private var boundTextureType: TextureType? = null
    private var loadedQuality: GraphicsQuality? = null
    private var lastUseTex = -1f
    private var lastUnlit = -1f
    private var lastSpec = -1f
    private var lastFlash = -1f
    private var lastAlpha = -1f
    private var lastFogDensity = -1f

    private fun setUseTex(v: Float) {
        if (lastUseTex != v) {
            lastUseTex = v
            GLES20.glUniform1f(uUseTexture, v)
        }
    }

    private fun setUnlit(v: Float) {
        if (lastUnlit != v) {
            lastUnlit = v
            GLES20.glUniform1f(uUnlit, v)
        }
    }

    private fun setSpec(v: Float) {
        if (lastSpec != v) {
            lastSpec = v
            GLES20.glUniform1f(uSpecularStrength, v)
        }
    }

    private fun setFlash(v: Float) {
        if (lastFlash != v) {
            lastFlash = v
            GLES20.glUniform1f(uFlashAmount, v)
        }
    }

    private fun setAlpha(v: Float) {
        if (lastAlpha != v) {
            lastAlpha = v
            GLES20.glUniform1f(uAlpha, v)
        }
    }

    private fun setFogDensity(v: Float) {
        if (lastFogDensity != v) {
            lastFogDensity = v
            GLES20.glUniform1f(uFogDensity, v)
        }
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        val sky = gameWorld.mapData.skyHorizonColor
        GLES20.glClearColor(sky[0], sky[1], sky[2], 1f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)

        program = GlShaders.buildProgram(GlShaders.VERTEX_SHADER, GlShaders.FRAGMENT_SHADER)
        aPosition = GLES20.glGetAttribLocation(program, "aPosition")
        aNormal = GLES20.glGetAttribLocation(program, "aNormal")
        aTexCoord = GLES20.glGetAttribLocation(program, "aTexCoord")

        uMVPMatrix = GLES20.glGetUniformLocation(program, "uMVPMatrix")
        uModelMatrix = GLES20.glGetUniformLocation(program, "uModelMatrix")
        uTexture = GLES20.glGetUniformLocation(program, "uTexture")
        uColorTint = GLES20.glGetUniformLocation(program, "uColorTint")
        uLightDir = GLES20.glGetUniformLocation(program, "uLightDir")
        uCameraPos = GLES20.glGetUniformLocation(program, "uCameraPos")
        uFogColor = GLES20.glGetUniformLocation(program, "uFogColor")
        uFogDensity = GLES20.glGetUniformLocation(program, "uFogDensity")
        uUseTexture = GLES20.glGetUniformLocation(program, "uUseTexture")
        uFlashAmount = GLES20.glGetUniformLocation(program, "uFlashAmount")
        uUnlit = GLES20.glGetUniformLocation(program, "uUnlit")
        uSpecularStrength = GLES20.glGetUniformLocation(program, "uSpecularStrength")
        uAlpha = GLES20.glGetUniformLocation(program, "uAlpha")

        loadedQuality = gameWorld.graphicsQuality
        textures = ProceduralTextures.loadAllTextures(gameWorld.graphicsQuality)
        unitCube = GlMeshBuilder.createTexturedBox(1f, 1f, 1f)
        unitCylinder = GlMeshBuilder.createCylinder(segments = 16, topRadius = 0.5f, bottomRadius = 0.5f)
        taperCylinder = GlMeshBuilder.createCylinder(segments = 16, topRadius = 0.36f, bottomRadius = 0.5f)
        coneCylinder = GlMeshBuilder.createCylinder(segments = 12, topRadius = 0.04f, bottomRadius = 0.5f)
        unitSphere = GlMeshBuilder.createSphere(latBands = 10, lonBands = 14)
        shadowDisc = GlMeshBuilder.createDisc(segments = 16)
        stormWallMesh = GlMeshBuilder.createOpenCylinder(segments = 48)
        knifeBladeMesh = GlMeshBuilder.createKnifeBladeMesh(curveY = 0f, widthScale = 1f)
        clawBladeMesh = GlMeshBuilder.createKnifeBladeMesh(curveY = -0.36f, widthScale = 0.92f)
        katanaBladeMesh = GlMeshBuilder.createKnifeBladeMesh(curveY = 0.14f, widthScale = 0.80f)
        torusRingMesh = GlMeshBuilder.createTorusRingMesh(majorRadius = 0.36f, minorRadius = 0.13f)
        fragGrenadeMesh = GlMeshBuilder.createFragGrenadeBodyMesh()

        floorMesh = GlMeshBuilder.createGroundPlane(
            gameWorld.mapData.halfWidth,
            gameWorld.mapData.halfDepth,
            tileSize = 3.5f
        )

        // Batch static world geometry into GPU VBOs by texture (1 draw call per texture!)
        batchedMapMeshes = gameWorld.mapData.boxes
            .groupBy { it.texture }
            .map { (texType, boxes) -> texType to GlMeshBuilder.createBatchedBoxes(boxes) }

        lastFrameNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewportWidth = width.coerceAtLeast(1)
        viewportHeight = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, viewportWidth, viewportHeight)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastFrameNs = now

        fpsAccumSec += dt
        fpsFrames++
        if (fpsAccumSec >= 0.35f) {
            val avgSec = (fpsAccumSec / fpsFrames).coerceAtLeast(0.001f)
            gameWorld.currentFps = (1f / avgSec).toInt().coerceIn(1, 144)
            gameWorld.currentFrameTimeMs = (avgSec * 1000f).coerceIn(1f, 999f)
            fpsAccumSec = 0f
            fpsFrames = 0
        }

        if (!isPaused) gameWorld.step(dt)
        animTime = gameWorld.worldTime

        hudAccumSec += dt
        if (hudAccumSec >= 0.075f) {
            hudAccumSec = 0f
            onHudUpdate(gameWorld.buildHudSnapshot())
        }

        renderScene()
    }

    private fun renderScene() {
        if (program == 0 || aPosition < 0 || aNormal < 0 || aTexCoord < 0) return
        val quality = gameWorld.graphicsQuality
        if (loadedQuality != quality) {
            ProceduralTextures.deleteTextures(textures)
            textures = ProceduralTextures.loadAllTextures(quality)
            loadedQuality = quality
        }
        boundVboId = 0
        boundTextureType = null
        lastUseTex = -1f
        lastUnlit = -1f
        lastSpec = -1f
        lastFlash = -1f
        lastAlpha = -1f
        lastFogDensity = -1f
        val map = gameWorld.mapData
        val specFloor = if (quality.enableSpecular) 0.18f else 0.0f
        val specMetal = if (quality.enableSpecular) 0.48f else 0.20f

        GLES20.glClearColor(map.skyHorizonColor[0], map.skyHorizonColor[1], map.skyHorizonColor[2], 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        GLES20.glUseProgram(program)
        GLES20.glEnableVertexAttribArray(aPosition)
        GLES20.glEnableVertexAttribArray(aNormal)
        GLES20.glEnableVertexAttribArray(aTexCoord)

        val aspect = viewportWidth.toFloat() / viewportHeight.toFloat()
        Matrix.perspectiveM(projectionMatrix, 0, gameWorld.currentFov, aspect, 0.1f, 165f)

        val eyeX = gameWorld.playerX
        val eyeY = gameWorld.playerY + gameWorld.currentEyeHeight
        val eyeZ = gameWorld.playerZ
        val dirX = cos(gameWorld.playerPitchRad) * sin(gameWorld.playerYawRad)
        val dirY = sin(gameWorld.playerPitchRad)
        val dirZ = cos(gameWorld.playerPitchRad) * cos(gameWorld.playerYawRad)

        Matrix.setLookAtM(
            viewMatrix, 0,
            eyeX, eyeY, eyeZ,
            eyeX + dirX, eyeY + dirY, eyeZ + dirZ,
            0f, 1f, 0f
        )
        Matrix.multiplyMM(vpMatrix, 0, projectionMatrix, 0, viewMatrix, 0)

        GLES20.glUniform3f(uLightDir, 0.502f, 0.775f, 0.383f)
        GLES20.glUniform3f(uCameraPos, eyeX, eyeY, eyeZ)
        GLES20.glUniform3f(uFogColor, map.fogColor[0], map.fogColor[1], map.fogColor[2])
        setFogDensity(0.010f)
        setUnlit(0f)
        setFlash(0f)
        setSpec(specFloor)
        setAlpha(1f)

        // 1. Sky canopy above map
        setUseTex(0f)
        setUnlit(1f)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, eyeX, 34f, eyeZ)
        Matrix.scaleM(modelMatrix, 0, 140f, 0.4f, 140f)
        GLES20.glUniform3f(uColorTint, map.skyTopColor[0], map.skyTopColor[1], map.skyTopColor[2])
        drawMesh(unitCube, vpMatrix)
        setUnlit(0f)

        // 2. Ground floor
        Matrix.setIdentityM(modelMatrix, 0)
        bindTexture(map.floorTexture)
        setUseTex(1f)
        GLES20.glUniform3f(uColorTint, 1f, 1f, 1f)
        drawMesh(floorMesh, vpMatrix)

        // 3. Batched Map Geometry
        for ((texType, mesh) in batchedMapMeshes) {
            Matrix.setIdentityM(modelMatrix, 0)
            bindTexture(texType)
            setUseTex(1f)
            setSpec(
                if (texType == TextureType.CONTAINER_BLUE || texType == TextureType.CONTAINER_ORANGE || texType == TextureType.NEON_CONCRETE) specMetal else specFloor
            )
            GLES20.glUniform3f(uColorTint, 1f, 1f, 1f)
            drawMesh(mesh, vpMatrix)
        }

        val fwdX = sin(gameWorld.playerYawRad)
        val fwdZ = cos(gameWorld.playerYawRad)
        val isTurbo = quality == GraphicsQuality.TURBO_120

        // 3b. Dynamic Environmental Map Props (Platforms, Gates, Vent Fans, Beacons)
        renderAnimatedMapProps(map.animatedProps, eyeX, eyeZ, fwdX, fwdZ, specMetal, isTurbo)

        // 4. Pickups + soft ground shadow (Frustum + Fog Distance Culled)
        val maxPropDistSq = 95f * 95f
        val maxShadowDistSq = 40f * 40f
        setUseTex(0f)
        setSpec(specMetal)
        for (p in gameWorld.pickups) {
            if (!p.active) continue
            val dx = p.x - eyeX
            val dz = p.z - eyeZ
            val distSq = dx * dx + dz * dz
            if (distSq > maxPropDistSq || (dx * fwdX + dz * fwdZ < -1.5f && distSq > 5f)) continue

            if (!isTurbo && distSq < maxShadowDistSq) {
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, p.x, 0.014f, p.z)
                Matrix.scaleM(modelMatrix, 0, 0.65f, 1f, 0.65f)
                GLES20.glUniform3f(uColorTint, 0.12f, 0.13f, 0.16f)
                drawMesh(shadowDisc, vpMatrix)
            }

            val bobY = 0.55f + sin(animTime * 3.2f + p.x) * 0.14f
            if (p.isArmor) {
                drawPrimitive(unitSphere, p.x, bobY, p.z, 0.56f, 0.56f, 0.56f, animTime * 75f, 0.12f, 0.72f, 0.98f)
            } else {
                drawPrimitive(unitCylinder, p.x, bobY, p.z, 0.52f, 0.44f, 0.52f, animTime * 75f, 0.15f, 0.85f, 0.42f)
            }
        }

        // 4b. Domination Capture Zones (A, B, C beacons)
        if (gameWorld.captureZones.isNotEmpty()) {
            setUnlit(1f)
            for (zone in gameWorld.captureZones) {
                val zr = when (zone.ownerTeam) {
                    1 -> 0.12f; -1 -> 0.96f; else -> 0.96f
                }
                val zg = when (zone.ownerTeam) {
                    1 -> 0.78f; -1 -> 0.22f; else -> 0.76f
                }
                val zb = when (zone.ownerTeam) {
                    1 -> 1.0f; -1 -> 0.26f; else -> 0.22f
                }
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, zone.x, 0.025f, zone.z)
                Matrix.scaleM(modelMatrix, 0, 7.6f, 1f, 7.6f)
                GLES20.glUniform3f(uColorTint, zr * 0.45f, zg * 0.45f, zb * 0.45f)
                drawMesh(shadowDisc, vpMatrix)

                drawPrimitive(unitCylinder, zone.x, 3.2f, zone.z, 0.26f, 6.4f, 0.26f, animTime * 45f, zr, zg, zb)
            }
            setUnlit(0f)
        }

        // 4c. Anime Power Orbs on Map (Frustum Culled)
        setUnlit(1f)
        for (orb in gameWorld.powerOrbs) {
            if (!orb.active) continue
            val dx = orb.x - eyeX
            val dz = orb.z - eyeZ
            val distSq = dx * dx + dz * dz
            if (distSq > maxPropDistSq || (dx * fwdX + dz * fwdZ < -2.0f && distSq > 7f)) continue

            val p = orb.power
            val bobY = 1.05f + sin(animTime * 3.6f + orb.x) * 0.18f

            // Ground glow disc
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, orb.x, 0.022f, orb.z)
            Matrix.scaleM(modelMatrix, 0, 1.35f, 1f, 1.35f)
            GLES20.glUniform3f(uColorTint, p.colorR * 0.65f, p.colorG * 0.65f, p.colorB * 0.65f)
            drawMesh(shadowDisc, vpMatrix)

            // Vertical beacon shaft so players can spot powers across large maps
            drawPrimitive(unitCylinder, orb.x, 2.4f, orb.z, 0.14f, 4.8f, 0.14f, 0f, p.colorR * 0.72f, p.colorG * 0.72f, p.colorB * 0.72f)

            // Spinning glowing core sphere
            drawPrimitive(unitSphere, orb.x, bobY, orb.z, 0.56f, 0.56f, 0.56f, animTime * 140f, p.colorR, p.colorG, p.colorB)

            // Orbiting tilted energy ring (skip extra ring far away on TURBO_120)
            if (!isTurbo || distSq < 24f * 24f) {
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, orb.x, bobY, orb.z)
                Matrix.rotateM(modelMatrix, 0, animTime * 150f, 0f, 1f, 0f)
                Matrix.rotateM(modelMatrix, 0, 32f, 1f, 0f, 0f)
                Matrix.scaleM(modelMatrix, 0, 0.92f, 0.07f, 0.92f)
                GLES20.glUniform3f(uColorTint, 1f, 1f, 1f)
                drawMesh(unitCylinder, vpMatrix)
            }
        }
        setUnlit(0f)

        // 5. Bots & Remote Synced Players (Frustum Culled + Quality-Scaled Distance LOD)
        val activeMode = gameWorld.gameMode
        val isFfa = !activeMode.isTeamBased
        val lodDistSq = when (quality) {
            GraphicsQuality.TURBO_120 -> 16f * 16f
            GraphicsQuality.BAJA -> 22f * 22f
            GraphicsQuality.MEDIA -> 30f * 30f
            GraphicsQuality.ALTA -> 40f * 40f
            GraphicsQuality.HD_4K -> 56f * 56f
        }
        setSpec(if (quality.enableSpecular) 0.28f else 0.0f)
        for (bot in gameWorld.bots) {
            if (!bot.isAlive) continue
            val dx = bot.x - eyeX
            val dz = bot.z - eyeZ
            val distSq = dx * dx + dz * dz
            val forwardDot = dx * fwdX + dz * fwdZ
            if (forwardDot < -1.8f && distSq > 6f) continue
            if (distSq < maxShadowDistSq) {
                drawBotShadows(bot, enableDirectionalCast = quality.enableShadows)
            }
            drawBotCharacter(bot, isFfa, simplifiedLod = distSq > lodDistSq, compactMode = isTurbo)
        }

        // 6. Detailed M67 Fragmentation Grenades, Ejected Brass Shell Casings, Sparks & Explosions
        for (g in gameWorld.grenades) {
            drawDetailedGrenade(g, specMetal)
        }
        if (gameWorld.shellCasings.isNotEmpty()) {
            setUseTex(0f)
            setUnlit(0f)
            setSpec(0.85f)
            for (c in gameWorld.shellCasings) {
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, c.x, c.y, c.z)
                Matrix.rotateM(modelMatrix, 0, c.rotY, 0f, 1f, 0f)
                Matrix.rotateM(modelMatrix, 0, c.rotX, 1f, 0f, 0f)
                Matrix.scaleM(modelMatrix, 0, 0.018f, 0.046f, 0.018f)
                GLES20.glUniform3f(uColorTint, 0.94f, 0.76f, 0.28f)
                drawMesh(unitCylinder, vpMatrix)
            }
        }
        setUnlit(1f)
        setUseTex(0f)
        for (sp in gameWorld.sparks) {
            val s = 0.09f * (sp.life / sp.maxLife)
            drawPrimitive(unitSphere, sp.x, sp.y, sp.z, s, s, s, 0f, sp.r, sp.g, sp.b)
        }
        for (ex in gameWorld.explosions) {
            val t = 1f - (ex.life / ex.maxLife)
            val s = 0.9f + t * ex.maxScale
            drawPrimitive(unitSphere, ex.x, ex.y, ex.z, s, s, s, t * 180f, ex.r, ex.g * (1f - t * 0.35f), ex.b)
        }

        // 7. Bullet Tracers & Anime Energy Beams
        for (tr in gameWorld.tracers) {
            drawTracerBeam(tr)
        }
        for (beam in gameWorld.energyBeams) {
            drawEnergyBeam(beam)
        }

        // 7b. Battle Royale Shrinking Storm Barrier
        if (activeMode.isBattleRoyale && gameWorld.stormRadius > 1f) {
            GLES20.glEnable(GLES20.GL_BLEND)
            GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
            GLES20.glDepthMask(false)
            GLES20.glDisable(GLES20.GL_CULL_FACE)
            setUseTex(0f)
            setUnlit(1f)
            GLES20.glUniform1f(uAlpha, 0.32f)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, gameWorld.stormCenterX, 0f, gameWorld.stormCenterZ)
            Matrix.scaleM(modelMatrix, 0, gameWorld.stormRadius, 24f, gameWorld.stormRadius)
            val pulse = 0.75f + sin(animTime * 4f) * 0.2f
            GLES20.glUniform3f(uColorTint, 0.56f * pulse, 0.22f, 1.0f)
            drawMesh(stormWallMesh, vpMatrix)
            GLES20.glUniform1f(uAlpha, 1f)
            GLES20.glDepthMask(true)
            GLES20.glEnable(GLES20.GL_CULL_FACE)
            GLES20.glDisable(GLES20.GL_BLEND)
        }
        setUnlit(0f)

        // 8. Detailed First-Person Weapon Viewmodel + Inspection
        if (gameWorld.playerAlive && !(gameWorld.adsBlend > 0.65f && gameWorld.currentWeapon.hasScopeOverlay)) {
            renderViewmodel(aspect, specMetal)
        }
    }

    private fun drawBotShadows(bot: BotAgent, enableDirectionalCast: Boolean) {
        setUseTex(0f)
        setFlash(0f)
        // Soft ground contact shadow directly under character
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, bot.x, bot.y + 0.012f, bot.z)
        Matrix.scaleM(modelMatrix, 0, 0.78f, 1f, 0.78f)
        GLES20.glUniform3f(uColorTint, 0.12f, 0.13f, 0.16f)
        drawMesh(shadowDisc, vpMatrix)

        // Elongated sun-directional ground cast shadow
        if (enableDirectionalCast) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, bot.x - 0.36f, bot.y + 0.008f, bot.z - 0.28f)
            Matrix.rotateM(modelMatrix, 0, 52f, 0f, 1f, 0f)
            Matrix.scaleM(modelMatrix, 0, 0.56f, 1f, 1.48f)
            GLES20.glUniform3f(uColorTint, 0.16f, 0.17f, 0.20f)
            drawMesh(shadowDisc, vpMatrix)
        }
    }

    private fun renderAnimatedMapProps(
        props: List<AnimatedMapProp>,
        eyeX: Float, eyeZ: Float,
        fwdX: Float, fwdZ: Float,
        specMetal: Float,
        isTurbo: Boolean
    ) {
        if (props.isEmpty()) return
        for (prop in props) {
            val px = prop.currentX(animTime)
            val py = prop.currentY(animTime)
            val pz = prop.currentZ(animTime)
            val dx = px - eyeX
            val dz = pz - eyeZ
            val distSq = dx * dx + dz * dz
            if (dx * fwdX + dz * fwdZ < -4f && distSq > 16f) continue

            when (prop.type) {
                MapPropType.MOVING_PLATFORM -> {
                    bindTexture(TextureType.TECH_WALL)
                    setUseTex(1f)
                    setSpec(specMetal)
                    drawPrimitive(unitCube, px, py, pz, prop.sizeX, prop.sizeY, prop.sizeZ, 0f, 0.28f, 0.31f, 0.36f)
                    if (!isTurbo) {
                        setUseTex(0f)
                        setUnlit(1f)
                        drawPrimitive(unitCube, px, py + prop.sizeY * 0.38f, pz, prop.sizeX + 0.06f, 0.08f, prop.sizeZ + 0.06f, 0f, prop.r, prop.g, prop.b)
                        setUnlit(0f)
                    }
                }
                MapPropType.SLIDING_GATE -> {
                    bindTexture(TextureType.HAZARD_BARRIER)
                    setUseTex(1f)
                    setSpec(specMetal)
                    drawPrimitive(unitCube, px, py, pz, prop.sizeX, prop.sizeY, prop.sizeZ, 0f, 0.88f, 0.88f, 0.90f)
                    if (!isTurbo) {
                        setUseTex(0f)
                        setUnlit(1f)
                        drawPrimitive(unitCube, px, py + prop.sizeY * 0.44f, pz, prop.sizeX * 0.92f, 0.09f, prop.sizeZ + 0.05f, 0f, prop.r, prop.g, prop.b)
                        setUnlit(0f)
                    }
                }
                MapPropType.VENT_FAN -> {
                    setUseTex(0f)
                    setSpec(specMetal)
                    val spin = (animTime * prop.speed * 72f) % 360f
                    val alongXWall = prop.sizeX < prop.sizeZ
                    val fanDiam = if (alongXWall) prop.sizeZ else prop.sizeX
                    val bladeThickness = 0.08f
                    // Hub + outer ring
                    drawPrimitive(unitCylinder, px, py, pz, 0.34f, 0.26f, 0.34f, spin, 0.22f, 0.24f, 0.28f)
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, px, py, pz)
                    if (alongXWall) Matrix.rotateM(modelMatrix, 0, 90f, 0f, 1f, 0f)
                    Matrix.rotateM(modelMatrix, 0, spin, 0f, 0f, 1f)
                    Matrix.scaleM(modelMatrix, 0, fanDiam * 0.86f, bladeThickness * 2.2f, 0.07f)
                    GLES20.glUniform3f(uColorTint, prop.r, prop.g, prop.b)
                    drawMesh(unitCube, vpMatrix)

                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, px, py, pz)
                    if (alongXWall) Matrix.rotateM(modelMatrix, 0, 90f, 0f, 1f, 0f)
                    Matrix.rotateM(modelMatrix, 0, spin + 90f, 0f, 0f, 1f)
                    Matrix.scaleM(modelMatrix, 0, fanDiam * 0.86f, bladeThickness * 2.2f, 0.07f)
                    GLES20.glUniform3f(uColorTint, prop.r * 0.9f, prop.g * 0.9f, prop.b * 0.9f)
                    drawMesh(unitCube, vpMatrix)
                }
                MapPropType.BEACON_LIGHT -> {
                    setUseTex(0f)
                    setUnlit(1f)
                    val pulse = 0.45f + 0.55f * ((sin(animTime * prop.speed + prop.phaseOffset) + 1f) * 0.5f)
                    drawPrimitive(unitSphere, px, py, pz, prop.sizeX, prop.sizeY, prop.sizeZ, 0f, prop.r * pulse, prop.g * pulse, prop.b * pulse)
                    setUnlit(0f)
                }
            }
        }
    }

    private fun drawBotCharacter(bot: BotAgent, isFfa: Boolean, simplifiedLod: Boolean, compactMode: Boolean) {
        val c = bot.character
        val yawDeg = Math.toDegrees(bot.yawRad.toDouble()).toFloat()
        val flash = (bot.hitFlashTimer / 0.14f).coerceIn(0f, 1f)
        setFlash(flash)

        val isEnemyTeam = isFfa || !bot.isAlly
        val isVictoryPose = gameWorld.matchEnded && gameWorld.matchVictory && bot.isAlly
        val moveRatio = (bot.moveSpeed / 4.2f).coerceIn(0f, 1.25f)
        val idleBreathY = if (isVictoryPose) {
            abs(sin(animTime * 6.2f + bot.x)) * 0.075f
        } else {
            sin(animTime * 2.5f + bot.x * 0.7f) * 0.016f
        }
        val torsoLeanDeg = if (isVictoryPose) -4f else (bot.moveSpeed * 2.4f).coerceIn(0f, 10.5f)
        val fireRecoilPitch = if (bot.muzzleFlashTimer > 0f) -(bot.muzzleFlashTimer / 0.06f).coerceIn(0f, 1f) * 14f else 0f
        val legSwingDeg = if (isVictoryPose) 0f else sin(bot.walkPhase) * (10f + 20f * moveRatio)
        val strideZ = if (isVictoryPose) 0f else sin(bot.walkPhase) * (0.04f + 0.12f * moveRatio)
        val armSwingDeg = sin(bot.walkPhase) * (8f + 10f * moveRatio)
        val secondarySway = sin(animTime * (4.2f + moveRatio * 2.4f) + bot.walkPhase)
        val runTrailLag = moveRatio * 14f

        // Team indicator ground ring around shadow
        setUseTex(0f)
        setUnlit(1f)
        val ringR = if (isEnemyTeam) 0.98f else 0.12f
        val ringG = if (isEnemyTeam) 0.18f else 0.76f
        val ringB = if (isEnemyTeam) 0.18f else 1.0f
        drawBotMesh(bot, shadowDisc, 0f, 0.018f, 0f, 0.88f, 1f, 0.88f, yawDeg, ringR, ringG, ringB)
        setUnlit(0f)

        val legR = c.outfitColor[0] * 0.72f
        val legG = c.outfitColor[1] * 0.72f
        val legB = c.outfitColor[2] * 0.72f

        if (simplifiedLod) {
            // Fast Distance LOD Rig (~6 draw calls total, minimum texture swaps)
            bindTexture(TextureType.CHAR_TACTICAL_SUIT)
            setUseTex(1f)
            drawBotMesh(bot, taperCylinder, -0.14f, 0.36f, strideZ * 0.6f, 0.18f, 0.68f, 0.18f, yawDeg, legR, legG, legB, rotX = legSwingDeg)
            drawBotMesh(bot, taperCylinder, 0.14f, 0.36f, -strideZ * 0.6f, 0.18f, 0.68f, 0.18f, yawDeg, legR, legG, legB, rotX = -legSwingDeg)
            drawBotMesh(bot, unitCylinder, 0f, 1.05f + idleBreathY, 0f, 0.48f, 0.62f, 0.30f, yawDeg, c.outfitColor[0], c.outfitColor[1], c.outfitColor[2], rotX = torsoLeanDeg)
            drawBotMesh(bot, unitCylinder, 0.16f, 1.14f + idleBreathY, 0.44f, 0.07f, 0.60f, 0.08f, yawDeg, 0.18f, 0.19f, 0.22f, rotX = 90f + fireRecoilPitch)
            setUseTex(0f)
            drawBotMesh(bot, unitSphere, 0f, 1.56f + idleBreathY, 0.03f, 0.31f, 0.34f, 0.30f, yawDeg, c.skinColor[0], c.skinColor[1], c.skinColor[2])
            drawBotMesh(bot, unitSphere, 0f, 1.72f + idleBreathY, 0.03f, 0.34f, 0.22f, 0.34f, yawDeg, c.hairOrHatColor[0], c.hairOrHatColor[1], c.hairOrHatColor[2])
            setFlash(0f)
            return
        }

        // Articulated Legs, Torso, Shoulders & Arms grouped under CHAR_TACTICAL_SUIT to minimize GL texture swaps
        val leanZShift = moveRatio * 0.055f
        bindTexture(TextureType.CHAR_TACTICAL_SUIT)
        setUseTex(1f)
        if (compactMode) {
            drawBotMesh(bot, taperCylinder, -0.14f, 0.37f, strideZ * 0.5f, 0.18f, 0.70f, 0.18f, yawDeg, legR, legG, legB, rotX = legSwingDeg)
            drawBotMesh(bot, taperCylinder, 0.14f, 0.37f, -strideZ * 0.5f, 0.18f, 0.70f, 0.18f, yawDeg, legR, legG, legB, rotX = -legSwingDeg)
            drawBotMesh(bot, unitCylinder, 0f, 1.02f + idleBreathY, 0f, 0.48f, 0.64f, 0.30f, yawDeg, c.outfitColor[0], c.outfitColor[1], c.outfitColor[2], rotX = torsoLeanDeg)
        } else {
            drawBotMesh(bot, taperCylinder, -0.14f, 0.52f, strideZ * 0.4f, 0.18f, 0.36f, 0.18f, yawDeg, legR, legG, legB, rotX = legSwingDeg)
            drawBotMesh(bot, unitSphere, -0.14f, 0.35f, strideZ * 0.8f, 0.15f, 0.14f, 0.16f, yawDeg, c.accentColor[0] * 0.5f, c.accentColor[1] * 0.5f, c.accentColor[2] * 0.5f)
            drawBotMesh(bot, taperCylinder, -0.14f, 0.19f, strideZ * 0.9f, 0.15f, 0.34f, 0.15f, yawDeg, legR * 0.85f, legG * 0.85f, legB * 0.85f, rotX = -legSwingDeg * 0.4f)
            drawBotMesh(bot, taperCylinder, 0.14f, 0.52f, -strideZ * 0.4f, 0.18f, 0.36f, 0.18f, yawDeg, legR, legG, legB, rotX = -legSwingDeg)
            drawBotMesh(bot, unitSphere, 0.14f, 0.35f, -strideZ * 0.8f, 0.15f, 0.14f, 0.16f, yawDeg, c.accentColor[0] * 0.5f, c.accentColor[1] * 0.5f, c.accentColor[2] * 0.5f)
            drawBotMesh(bot, taperCylinder, 0.14f, 0.19f, -strideZ * 0.9f, 0.15f, 0.34f, 0.15f, yawDeg, legR * 0.85f, legG * 0.85f, legB * 0.85f, rotX = legSwingDeg * 0.4f)

            drawBotMesh(bot, unitCylinder, 0f, 0.72f + idleBreathY * 0.4f, 0f, 0.44f, 0.16f, 0.28f, yawDeg, c.outfitColor[0] * 0.82f, c.outfitColor[1] * 0.82f, c.outfitColor[2] * 0.82f, rotX = torsoLeanDeg * 0.5f)
            drawBotMesh(bot, unitCylinder, 0f, 1.06f + idleBreathY, 0.02f * moveRatio, 0.48f, 0.56f, 0.30f, yawDeg, c.outfitColor[0], c.outfitColor[1], c.outfitColor[2], rotX = torsoLeanDeg)
            drawBotMesh(bot, unitSphere, 0f, 1.16f + idleBreathY, 0.04f * moveRatio + 0.02f, 0.50f, 0.36f, 0.33f, yawDeg, c.outfitColor[0], c.outfitColor[1], c.outfitColor[2], rotX = torsoLeanDeg)
            drawBotMesh(bot, unitSphere, -0.28f, 1.28f + idleBreathY, leanZShift, 0.17f, 0.17f, 0.17f, yawDeg, c.outfitColor[0], c.outfitColor[1], c.outfitColor[2])
            drawBotMesh(bot, unitSphere, 0.28f, 1.28f + idleBreathY, leanZShift, 0.17f, 0.17f, 0.17f, yawDeg, c.outfitColor[0], c.outfitColor[1], c.outfitColor[2])
        }

        if (isVictoryPose) {
            val cheerWave = sin(animTime * 8.5f) * 10f
            drawBotMesh(bot, taperCylinder, -0.29f, 1.12f + idleBreathY, 0.04f, 0.13f, 0.36f, 0.13f, yawDeg, c.outfitColor[0], c.outfitColor[1], c.outfitColor[2], rotX = 16f, rotZ = -18f)
            drawBotMesh(bot, taperCylinder, 0.30f, 1.48f + idleBreathY, 0.06f, 0.13f, 0.38f, 0.13f, yawDeg, c.outfitColor[0], c.outfitColor[1], c.outfitColor[2], rotX = -155f + cheerWave, rotZ = 22f)
        } else {
            drawBotMesh(bot, taperCylinder, -0.29f, 1.12f + idleBreathY, 0.10f + leanZShift, 0.13f, 0.36f, 0.13f, yawDeg, c.outfitColor[0], c.outfitColor[1], c.outfitColor[2], rotX = 48f + armSwingDeg * 0.3f + fireRecoilPitch * 0.4f, rotZ = -14f)
            drawBotMesh(bot, taperCylinder, 0.29f, 1.12f + idleBreathY, 0.14f + leanZShift, 0.13f, 0.36f, 0.13f, yawDeg, c.outfitColor[0], c.outfitColor[1], c.outfitColor[2], rotX = 56f - armSwingDeg * 0.3f + fireRecoilPitch * 0.4f, rotZ = 14f)
        }

        if (!compactMode) {
            bindTexture(TextureType.CHAR_ARMOR_PLATE)
            drawBotMesh(bot, unitSphere, -0.14f, 0.07f, strideZ + 0.05f, 0.15f, 0.11f, 0.24f, yawDeg, 0.14f, 0.15f, 0.17f)
            drawBotMesh(bot, unitSphere, 0.14f, 0.07f, -strideZ + 0.05f, 0.15f, 0.11f, 0.24f, yawDeg, 0.14f, 0.15f, 0.17f)
            drawBotMesh(bot, unitCylinder, 0f, 0.76f + idleBreathY * 0.5f, 0f, 0.46f, 0.06f, 0.30f, yawDeg, 0.18f, 0.18f, 0.20f)
            drawBotMesh(bot, unitCylinder, 0f, 1.08f + idleBreathY, 0.02f * moveRatio, 0.51f, 0.14f, 0.32f, yawDeg, c.accentColor[0], c.accentColor[1], c.accentColor[2], rotZ = 14f, rotX = torsoLeanDeg)
        }

        // Detailed 3rd-person Rifle on Bot (with fire recoil kick)
        if (!isVictoryPose) {
            bindTexture(TextureType.WEAPON_GUNMETAL)
            drawBotMesh(bot, unitCylinder, 0.16f, 1.13f + idleBreathY, 0.38f + leanZShift, 0.07f, 0.42f, 0.08f, yawDeg, 0.22f, 0.24f, 0.28f, rotX = 90f + fireRecoilPitch)
            drawBotMesh(bot, unitCylinder, 0.16f, 1.15f + idleBreathY, 0.70f + leanZShift, 0.032f, 0.34f, 0.032f, yawDeg, 0.14f, 0.15f, 0.18f, rotX = 90f + fireRecoilPitch)
            if (!compactMode) {
                drawBotMesh(bot, unitCylinder, 0.16f, 1.03f + idleBreathY, 0.44f + leanZShift, 0.045f, 0.14f, 0.06f, yawDeg, 0.18f, 0.19f, 0.22f, rotX = -16f + fireRecoilPitch)
                drawBotMesh(bot, unitCylinder, 0.16f, 1.19f + idleBreathY, 0.36f + leanZShift, 0.042f, 0.15f, 0.042f, yawDeg, 0.14f, 0.15f, 0.18f, rotX = 90f + fireRecoilPitch)
            }
        }

        // Head & Signature Headgear + Secondary Hair/Cape/Ribbon Physics (Untextured)
        setUseTex(0f)
        val hy = idleBreathY
        val hz = leanZShift
        if (!compactMode) {
            drawBotMesh(bot, unitCylinder, 0f, 1.38f + hy, hz, 0.14f, 0.14f, 0.14f, yawDeg, c.skinColor[0] * 0.92f, c.skinColor[1] * 0.92f, c.skinColor[2] * 0.92f)
        }
        drawBotMesh(bot, unitSphere, 0f, 1.56f + hy, hz, 0.31f, 0.34f, 0.30f, yawDeg, c.skinColor[0], c.skinColor[1], c.skinColor[2])

        if (!compactMode &&
            c.headgear != HeadgearStyle.BLINDFOLD_WHITE_HAIR &&
            c.headgear != HeadgearStyle.VISOR_SPORT &&
            c.headgear != HeadgearStyle.HELMET_SPECOPS &&
            c.headgear != HeadgearStyle.CYBER_HOOD
        ) {
            drawBotMesh(bot, unitSphere, -0.055f, 1.58f + hy, 0.135f + hz, 0.036f, 0.028f, 0.02f, yawDeg, 0.08f, 0.08f, 0.10f)
            drawBotMesh(bot, unitSphere, 0.055f, 1.58f + hy, 0.135f + hz, 0.036f, 0.028f, 0.02f, yawDeg, 0.08f, 0.08f, 0.10f)
        }

        when (c.headgear) {
            HeadgearStyle.BERET -> {
                drawBotMesh(bot, unitCylinder, 0f, 1.67f + hy, hz, 0.31f, 0.07f, 0.31f, yawDeg, 0.12f, 0.12f, 0.14f)
                drawBotMesh(bot, unitSphere, 0.05f, 1.74f + hy, -0.01f + hz, 0.38f, 0.14f, 0.36f, yawDeg, c.hairOrHatColor[0], c.hairOrHatColor[1], c.hairOrHatColor[2], rotZ = -16f)
                drawBotMesh(bot, unitSphere, -0.04f, 1.71f + hy, 0.14f + hz, 0.05f, 0.05f, 0.02f, yawDeg, c.accentColor[0], c.accentColor[1], c.accentColor[2])
            }
            HeadgearStyle.MUSTACHE_CAP -> {
                drawBotMesh(bot, unitSphere, 0f, 1.69f + hy, -0.01f + hz, 0.32f, 0.18f, 0.32f, yawDeg, c.hairOrHatColor[0], c.hairOrHatColor[1], c.hairOrHatColor[2])
                drawBotMesh(bot, unitCylinder, 0f, 1.66f + hy, 0.13f + hz, 0.24f, 0.03f, 0.18f, yawDeg, c.hairOrHatColor[0] * 0.85f, c.hairOrHatColor[1] * 0.85f, c.hairOrHatColor[2] * 0.85f, rotX = 10f)
                drawBotMesh(bot, unitCylinder, 0f, 1.49f + hy, 0.145f + hz, 0.05f, 0.19f, 0.05f, yawDeg, 0.09f, 0.09f, 0.11f, rotZ = 90f)
            }
            HeadgearStyle.BICORNE -> {
                drawBotMesh(bot, unitSphere, 0f, 1.76f + hy, hz, 0.58f, 0.22f, 0.24f, yawDeg, c.hairOrHatColor[0], c.hairOrHatColor[1], c.hairOrHatColor[2])
                drawBotMesh(bot, unitSphere, 0f, 1.79f + hy, 0.11f + hz, 0.10f, 0.10f, 0.04f, yawDeg, c.accentColor[0], c.accentColor[1], c.accentColor[2])
                drawBotMesh(bot, unitSphere, -0.29f, 1.36f + hy, hz, 0.18f, 0.09f, 0.18f, yawDeg, c.accentColor[0], c.accentColor[1], c.accentColor[2])
                drawBotMesh(bot, unitSphere, 0.29f, 1.36f + hy, hz, 0.18f, 0.09f, 0.18f, yawDeg, c.accentColor[0], c.accentColor[1], c.accentColor[2])
                if (!compactMode) {
                    // Flowing cape/coat tail behind waist
                    drawBotMesh(bot, unitCube, 0f, 0.72f + hy * 0.5f, -0.19f, 0.36f, 0.44f, 0.05f, yawDeg, c.outfitColor[0], c.outfitColor[1], c.outfitColor[2], rotX = 14f + runTrailLag + secondarySway * 5f)
                }
            }
            HeadgearStyle.VISOR_SPORT -> {
                drawBotMesh(bot, unitSphere, 0f, 1.65f + hy, -0.02f + hz, 0.32f, 0.22f, 0.32f, yawDeg, c.hairOrHatColor[0], c.hairOrHatColor[1], c.hairOrHatColor[2])
                drawBotMesh(bot, coneCylinder, 0f, 1.62f + hy, -0.18f + hz, 0.12f, 0.26f, 0.12f, yawDeg, c.hairOrHatColor[0], c.hairOrHatColor[1], c.hairOrHatColor[2], rotX = -125f - secondarySway * 8f - runTrailLag)
                setUnlit(1f)
                drawBotMesh(bot, unitCylinder, 0f, 1.59f + hy, 0.06f + hz, 0.32f, 0.075f, 0.24f, yawDeg, c.visorColor[0], c.visorColor[1], c.visorColor[2])
                setUnlit(0f)
            }
            HeadgearStyle.BLINDFOLD_WHITE_HAIR -> {
                drawBotMesh(bot, unitCylinder, 0f, 1.43f + hy, hz, 0.28f, 0.12f, 0.28f, yawDeg, c.outfitColor[0], c.outfitColor[1], c.outfitColor[2])
                drawBotMesh(bot, unitCylinder, 0f, 1.59f + hy, 0.02f + hz, 0.33f, 0.10f, 0.30f, yawDeg, 0.05f, 0.06f, 0.09f)
                drawBotMesh(bot, unitSphere, 0f, 1.71f + hy, -0.01f + hz, 0.33f, 0.16f, 0.33f, yawDeg, c.hairOrHatColor[0], c.hairOrHatColor[1], c.hairOrHatColor[2])
                drawBotMesh(bot, coneCylinder, 0f, 1.86f + hy, 0.02f + hz, 0.14f, 0.22f, 0.14f, yawDeg, c.hairOrHatColor[0], c.hairOrHatColor[1], c.hairOrHatColor[2], rotX = 12f - secondarySway * 5f - runTrailLag * 0.5f)
                drawBotMesh(bot, coneCylinder, -0.12f, 1.83f + hy, -0.02f + hz, 0.13f, 0.21f, 0.13f, yawDeg, c.hairOrHatColor[0], c.hairOrHatColor[1], c.hairOrHatColor[2], rotZ = 28f + secondarySway * 4f)
                drawBotMesh(bot, coneCylinder, 0.12f, 1.83f + hy, -0.02f + hz, 0.13f, 0.21f, 0.13f, yawDeg, c.hairOrHatColor[0], c.hairOrHatColor[1], c.hairOrHatColor[2], rotZ = -28f - secondarySway * 4f)
            }
            HeadgearStyle.SPIKY_MARKINGS -> {
                drawBotMesh(bot, unitSphere, 0f, 1.69f + hy, -0.02f + hz, 0.32f, 0.18f, 0.32f, yawDeg, c.hairOrHatColor[0], c.hairOrHatColor[1], c.hairOrHatColor[2])
                drawBotMesh(bot, coneCylinder, -0.11f, 1.79f + hy, -0.05f + hz, 0.13f, 0.20f, 0.13f, yawDeg, c.hairOrHatColor[0], c.hairOrHatColor[1], c.hairOrHatColor[2], rotZ = 24f, rotX = -20f - secondarySway * 4f)
                drawBotMesh(bot, coneCylinder, 0.11f, 1.79f + hy, -0.05f + hz, 0.13f, 0.20f, 0.13f, yawDeg, c.hairOrHatColor[0], c.hairOrHatColor[1], c.hairOrHatColor[2], rotZ = -24f, rotX = -20f - secondarySway * 4f)
                drawBotMesh(bot, coneCylinder, 0f, 1.83f + hy, -0.07f + hz, 0.14f, 0.22f, 0.14f, yawDeg, c.hairOrHatColor[0], c.hairOrHatColor[1], c.hairOrHatColor[2], rotX = -25f)
            }
            HeadgearStyle.HORSE_EARS_CAP, HeadgearStyle.HORSE_EARS_RIBBON -> {
                val earBob = secondarySway * 6f
                drawBotMesh(bot, unitSphere, 0f, 1.66f + hy, -0.02f + hz, 0.33f, 0.22f, 0.34f, yawDeg, c.hairOrHatColor[0], c.hairOrHatColor[1], c.hairOrHatColor[2])
                drawBotMesh(bot, coneCylinder, -0.10f, 1.86f + hy, 0.02f + hz, 0.08f, 0.24f, 0.08f, yawDeg, c.hairOrHatColor[0], c.hairOrHatColor[1], c.hairOrHatColor[2], rotZ = 16f + earBob, rotX = -runTrailLag * 0.4f)
                drawBotMesh(bot, coneCylinder, 0.10f, 1.86f + hy, 0.02f + hz, 0.08f, 0.24f, 0.08f, yawDeg, c.hairOrHatColor[0], c.hairOrHatColor[1], c.hairOrHatColor[2], rotZ = -16f - earBob, rotX = -runTrailLag * 0.4f)
                drawBotMesh(bot, unitSphere, 0.12f, 1.81f + hy, 0.06f + hz, 0.08f, 0.07f, 0.06f, yawDeg, c.accentColor[0], c.accentColor[1], c.accentColor[2])
                drawBotMesh(bot, coneCylinder, 0f, 1.54f + hy, -0.18f + hz, 0.14f, 0.34f, 0.14f, yawDeg, c.hairOrHatColor[0], c.hairOrHatColor[1], c.hairOrHatColor[2], rotX = -148f + secondarySway * 9f - runTrailLag, rotZ = secondarySway * 8f)
                if (!compactMode) {
                    // Flowing horse tail attached to lower back
                    drawBotMesh(bot, coneCylinder, 0f, 0.72f + hy * 0.4f, -0.22f, 0.15f, 0.42f, 0.15f, yawDeg, c.hairOrHatColor[0], c.hairOrHatColor[1], c.hairOrHatColor[2], rotX = -132f + runTrailLag, rotZ = secondarySway * 12f)
                }
            }
            HeadgearStyle.SPIKY_HAIR_GI, HeadgearStyle.SPIKY_SAIYAN_ARMOR -> {
                drawBotMesh(bot, unitSphere, 0f, 1.69f + hy, -0.02f + hz, 0.32f, 0.18f, 0.32f, yawDeg, c.hairOrHatColor[0], c.hairOrHatColor[1], c.hairOrHatColor[2])
                drawBotMesh(bot, coneCylinder, 0f, 1.90f + hy, -0.02f + hz, 0.15f, 0.28f, 0.15f, yawDeg, c.hairOrHatColor[0], c.hairOrHatColor[1], c.hairOrHatColor[2], rotX = -runTrailLag * 0.4f)
                drawBotMesh(bot, coneCylinder, -0.13f, 1.86f + hy, -0.03f + hz, 0.14f, 0.25f, 0.14f, yawDeg, c.hairOrHatColor[0], c.hairOrHatColor[1], c.hairOrHatColor[2], rotZ = 34f + secondarySway * 4f)
                drawBotMesh(bot, coneCylinder, 0.13f, 1.86f + hy, -0.03f + hz, 0.14f, 0.25f, 0.14f, yawDeg, c.hairOrHatColor[0], c.hairOrHatColor[1], c.hairOrHatColor[2], rotZ = -34f - secondarySway * 4f)
                if (c.headgear == HeadgearStyle.SPIKY_SAIYAN_ARMOR) {
                    drawBotMesh(bot, unitSphere, -0.34f, 1.33f + hy, hz, 0.22f, 0.12f, 0.30f, yawDeg, 0.96f, 0.96f, 0.98f, rotZ = 14f)
                    drawBotMesh(bot, unitSphere, 0.34f, 1.33f + hy, hz, 0.22f, 0.12f, 0.30f, yawDeg, 0.96f, 0.96f, 0.98f, rotZ = -14f)
                } else if (!compactMode) {
                    // Flowing martial arts gi sash
                    drawBotMesh(bot, unitCube, 0.10f, 0.66f + hy * 0.3f, -0.16f, 0.08f, 0.28f, 0.04f, yawDeg, c.accentColor[0], c.accentColor[1], c.accentColor[2], rotX = 18f + runTrailLag, rotZ = secondarySway * 10f)
                }
            }
            HeadgearStyle.HELMET_SPECOPS -> {
                drawBotMesh(bot, unitSphere, 0f, 1.67f + hy, -0.01f + hz, 0.35f, 0.24f, 0.36f, yawDeg, c.hairOrHatColor[0], c.hairOrHatColor[1], c.hairOrHatColor[2])
                drawBotMesh(bot, unitCylinder, 0f, 1.76f + hy, 0.14f + hz, 0.08f, 0.06f, 0.06f, yawDeg, 0.18f, 0.20f, 0.24f)
                setUnlit(1f)
                drawBotMesh(bot, unitCylinder, 0f, 1.59f + hy, 0.06f + hz, 0.32f, 0.09f, 0.24f, yawDeg, c.visorColor[0], c.visorColor[1], c.visorColor[2])
                setUnlit(0f)
            }
            HeadgearStyle.NINJA_HEADBAND -> {
                drawBotMesh(bot, coneCylinder, -0.12f, 1.83f + hy, hz, 0.14f, 0.22f, 0.14f, yawDeg, c.hairOrHatColor[0], c.hairOrHatColor[1], c.hairOrHatColor[2], rotZ = 28f)
                drawBotMesh(bot, coneCylinder, 0f, 1.86f + hy, hz, 0.15f, 0.24f, 0.15f, yawDeg, c.hairOrHatColor[0], c.hairOrHatColor[1], c.hairOrHatColor[2])
                drawBotMesh(bot, coneCylinder, 0.12f, 1.83f + hy, hz, 0.14f, 0.22f, 0.14f, yawDeg, c.hairOrHatColor[0], c.hairOrHatColor[1], c.hairOrHatColor[2], rotZ = -28f)
                drawBotMesh(bot, unitCylinder, 0f, 1.67f + hy, 0.02f + hz, 0.33f, 0.08f, 0.31f, yawDeg, 0.12f, 0.14f, 0.18f)
                drawBotMesh(bot, unitCube, 0f, 1.67f + hy, 0.155f + hz, 0.14f, 0.06f, 0.03f, yawDeg, 0.78f, 0.82f, 0.88f)
                if (!compactMode) {
                    // Flowing twin ninja headband ribbons behind neck!
                    drawBotMesh(bot, unitCube, -0.06f, 1.54f + hy, -0.22f + hz, 0.05f, 0.26f, 0.02f, yawDeg, 0.12f, 0.14f, 0.18f, rotX = -46f - runTrailLag, rotZ = 14f + secondarySway * 9f)
                    drawBotMesh(bot, unitCube, 0.06f, 1.52f + hy, -0.22f + hz, 0.05f, 0.26f, 0.02f, yawDeg, 0.12f, 0.14f, 0.18f, rotX = -52f - runTrailLag, rotZ = -14f + secondarySway * 9f)
                }
            }
            HeadgearStyle.STRAW_HAT -> {
                drawBotMesh(bot, unitCylinder, 0f, 1.69f + hy, hz, 0.54f, 0.045f, 0.54f, yawDeg, c.hairOrHatColor[0], c.hairOrHatColor[1], c.hairOrHatColor[2])
                drawBotMesh(bot, unitSphere, 0f, 1.75f + hy, hz, 0.32f, 0.18f, 0.32f, yawDeg, c.hairOrHatColor[0], c.hairOrHatColor[1], c.hairOrHatColor[2])
                drawBotMesh(bot, unitCylinder, 0f, 1.72f + hy, hz, 0.33f, 0.055f, 0.33f, yawDeg, 0.86f, 0.14f, 0.16f)
                if (!compactMode) {
                    // Flowing waist sash ribbon
                    drawBotMesh(bot, unitCube, -0.10f, 0.65f + hy * 0.3f, -0.17f, 0.09f, 0.32f, 0.04f, yawDeg, c.accentColor[0], c.accentColor[1], c.accentColor[2], rotX = 18f + runTrailLag, rotZ = secondarySway * 11f)
                }
            }
            HeadgearStyle.SOCCER_JERSEY -> {
                drawBotMesh(bot, unitSphere, 0f, 1.68f + hy, -0.01f + hz, 0.32f, 0.18f, 0.32f, yawDeg, c.hairOrHatColor[0], c.hairOrHatColor[1], c.hairOrHatColor[2])
                drawBotMesh(bot, unitSphere, -0.10f, 1.15f + hy, 0.14f + hz, 0.07f, 0.07f, 0.04f, yawDeg, c.accentColor[0], c.accentColor[1], c.accentColor[2])
            }
            HeadgearStyle.CYBER_HOOD -> {
                drawBotMesh(bot, unitSphere, 0f, 1.67f + hy, -0.02f + hz, 0.37f, 0.27f, 0.38f, yawDeg, c.hairOrHatColor[0], c.hairOrHatColor[1], c.hairOrHatColor[2])
                setUnlit(1f)
                drawBotMesh(bot, unitCylinder, 0f, 1.59f + hy, 0.06f + hz, 0.32f, 0.085f, 0.24f, yawDeg, c.visorColor[0], c.visorColor[1], c.visorColor[2])
                setUnlit(0f)
            }
        }

        if (bot.muzzleFlashTimer > 0f && !isVictoryPose) {
            setUnlit(1f)
            drawBotMesh(bot, unitSphere, 0.16f, 1.15f + hy, 0.92f + hz, 0.18f, 0.18f, 0.24f, yawDeg, 1.0f, 0.84f, 0.28f)
            setUnlit(0f)
        }

        setFlash(0f)
    }

    private fun drawBotMesh(
        bot: BotAgent,
        mesh: MeshData,
        lx: Float, ly: Float, lz: Float,
        sx: Float, sy: Float, sz: Float,
        yawDeg: Float,
        r: Float, g: Float, b: Float,
        rotX: Float = 0f,
        rotY: Float = 0f,
        rotZ: Float = 0f
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, bot.x, bot.y, bot.z)
        Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
        Matrix.translateM(modelMatrix, 0, lx, ly, lz)
        if (rotY != 0f) Matrix.rotateM(modelMatrix, 0, rotY, 0f, 1f, 0f)
        if (rotZ != 0f) Matrix.rotateM(modelMatrix, 0, rotZ, 0f, 0f, 1f)
        if (rotX != 0f) Matrix.rotateM(modelMatrix, 0, rotX, 1f, 0f, 0f)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        GLES20.glUniform3f(uColorTint, r, g, b)
        drawMesh(mesh, vpMatrix)
    }

    private fun drawDetailedGrenade(g: GrenadeEntity, specMetal: Float) {
        val spinY = (animTime * 310f + g.x * 45f) % 360f
        val spinX = (animTime * 195f + g.z * 35f) % 360f

        fun drawPart(
            mesh: MeshData,
            lx: Float, ly: Float, lz: Float,
            sx: Float, sy: Float, sz: Float,
            r: Float, gr: Float, b: Float,
            rotZ: Float = 0f, rotX: Float = 0f
        ) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, g.x, g.y, g.z)
            Matrix.rotateM(modelMatrix, 0, spinY, 0f, 1f, 0f)
            Matrix.rotateM(modelMatrix, 0, spinX, 1f, 0f, 0f)
            Matrix.translateM(modelMatrix, 0, lx, ly, lz)
            if (rotZ != 0f) Matrix.rotateM(modelMatrix, 0, rotZ, 0f, 0f, 1f)
            if (rotX != 0f) Matrix.rotateM(modelMatrix, 0, rotX, 1f, 0f, 0f)
            Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
            GLES20.glUniform3f(uColorTint, r, gr, b)
            drawMesh(mesh, vpMatrix)
        }

        // Textured olive-drab fragmentation pineapple shell + steel band
        GLES20.glUniform1f(uUseTexture, 1f)
        GLES20.glUniform1f(uSpecularStrength, (specMetal + 0.22f).coerceAtLeast(0.45f))
        bindTexture(TextureType.WEAPON_GUNMETAL)
        drawPart(fragGrenadeMesh, 0f, 0f, 0f, 0.25f, 0.31f, 0.25f, 0.28f, 0.40f, 0.22f)
        // Tactical red frag stripe band + bottom plug
        drawPart(unitCylinder, 0f, 0.03f, 0f, 0.26f, 0.032f, 0.26f, 0.78f, 0.24f, 0.16f)
        drawPart(unitCylinder, 0f, -0.145f, 0f, 0.09f, 0.024f, 0.09f, 0.24f, 0.26f, 0.30f)

        // Brass/steel fuse neck + head block
        GLES20.glUniform1f(uSpecularStrength, 0.85f)
        drawPart(unitCylinder, 0f, 0.165f, 0f, 0.085f, 0.06f, 0.085f, 0.78f, 0.64f, 0.28f)
        drawPart(unitCube, 0.015f, 0.205f, 0f, 0.11f, 0.048f, 0.068f, 0.72f, 0.62f, 0.32f)

        // Angled stamped steel safety spoon lever curved down along right side
        drawPart(unitCube, 0.095f, 0.12f, 0f, 0.022f, 0.21f, 0.048f, 0.34f, 0.38f, 0.42f, rotZ = -20f)
        drawPart(unitCube, 0.132f, -0.02f, 0f, 0.018f, 0.11f, 0.044f, 0.30f, 0.34f, 0.38f, rotZ = 8f)

        // Pull-ring safety pin
        drawPart(torusRingMesh, -0.075f, 0.195f, 0f, 0.095f, 0.095f, 0.095f, 0.88f, 0.90f, 0.94f, rotX = 82f)

        // Blinking red armed strobe indicator atop the fuse head
        val blinkSpeed = if (g.fuseTimer < 0.9f) 28f else 12f
        val blinkOn = sin(animTime * blinkSpeed) > -0.15f
        GLES20.glUniform1f(uUseTexture, 0f)
        GLES20.glUniform1f(uUnlit, 1f)
        drawPart(
            unitSphere, 0f, 0.238f, 0f, 0.042f, 0.042f, 0.042f,
            if (blinkOn) 1.0f else 0.35f,
            if (blinkOn) 0.16f else 0.05f,
            if (blinkOn) 0.12f else 0.04f
        )
        GLES20.glUniform1f(uUnlit, 0f)
    }

    private fun drawPrimitive(
        mesh: MeshData,
        x: Float, y: Float, z: Float,
        sx: Float, sy: Float, sz: Float,
        rotYDeg: Float,
        r: Float, g: Float, b: Float
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        if (rotYDeg != 0f) Matrix.rotateM(modelMatrix, 0, rotYDeg, 0f, 1f, 0f)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        GLES20.glUniform3f(uColorTint, r, g, b)
        drawMesh(mesh, vpMatrix)
    }

    private fun drawTracerBeam(tr: BulletTracer) {
        val dx = tr.endX - tr.startX
        val dy = tr.endY - tr.startY
        val dz = tr.endZ - tr.startZ
        val dist = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(0.05f)
        val cx = (tr.startX + tr.endX) * 0.5f
        val cy = (tr.startY + tr.endY) * 0.5f
        val cz = (tr.startZ + tr.endZ) * 0.5f

        val yawDeg = Math.toDegrees(atan2(dx, dz).toDouble()).toFloat()
        val horiz = sqrt(dx * dx + dz * dz)
        val pitchDeg = -Math.toDegrees(atan2(dy, horiz).toDouble()).toFloat()

        val thickness = if (tr.customColor != null) 0.044f else 0.028f
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, cx, cy, cz)
        Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
        Matrix.rotateM(modelMatrix, 0, pitchDeg, 1f, 0f, 0f)
        Matrix.scaleM(modelMatrix, 0, thickness, thickness, dist)

        val cc = tr.customColor
        if (cc != null) GLES20.glUniform3f(uColorTint, cc[0], cc[1], cc[2])
        else if (tr.isPlayer) GLES20.glUniform3f(uColorTint, 1.0f, 0.85f, 0.30f)
        else if (tr.isAlly) GLES20.glUniform3f(uColorTint, 0.30f, 0.82f, 1.0f)
        else GLES20.glUniform3f(uColorTint, 1.0f, 0.32f, 0.22f)
        drawMesh(unitCube, vpMatrix)
    }

    private fun drawEnergyBeam(beam: EnergyBeamEffect) {
        val dx = beam.endX - beam.startX
        val dy = beam.endY - beam.startY
        val dz = beam.endZ - beam.startZ
        val dist = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(0.2f)
        val cx = (beam.startX + beam.endX) * 0.5f
        val cy = (beam.startY + beam.endY) * 0.5f
        val cz = (beam.startZ + beam.endZ) * 0.5f

        val yawDeg = Math.toDegrees(atan2(dx, dz).toDouble()).toFloat()
        val horiz = sqrt(dx * dx + dz * dz)
        val pitchDeg = -Math.toDegrees(atan2(dy, horiz).toDouble()).toFloat()
        val lifeScale = (beam.life / beam.maxLife).coerceIn(0.2f, 1f)
        val r = beam.radius * lifeScale

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, cx, cy, cz)
        Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
        Matrix.rotateM(modelMatrix, 0, pitchDeg + 90f, 1f, 0f, 0f)
        Matrix.scaleM(modelMatrix, 0, r * 2f, dist, r * 2f)
        GLES20.glUniform3f(uColorTint, beam.r, beam.g, beam.b)
        drawMesh(unitCylinder, vpMatrix)

        // Inner bright white core
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, cx, cy, cz)
        Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
        Matrix.rotateM(modelMatrix, 0, pitchDeg + 90f, 1f, 0f, 0f)
        Matrix.scaleM(modelMatrix, 0, r, dist, r)
        GLES20.glUniform3f(uColorTint, 1f, 1f, 1f)
        drawMesh(unitCylinder, vpMatrix)
    }

    private fun renderViewmodel(aspect: Float, specMetal: Float) {
        GLES20.glClear(GLES20.GL_DEPTH_BUFFER_BIT)
        Matrix.perspectiveM(viewmodelProjMatrix, 0, 56f, aspect, 0.03f, 10f)

        val w = gameWorld.currentWeapon
        val bobX = sin(gameWorld.walkBobPhase) * 0.011f * gameWorld.walkSpeedFactor * (1f - gameWorld.adsBlend * 0.7f)
        val bobY = abs(cos(gameWorld.walkBobPhase)) * 0.013f * gameWorld.walkSpeedFactor * (1f - gameWorld.adsBlend * 0.7f)
        val idleBreathY = sin(animTime * 2.1f) * 0.0032f * (1f - gameWorld.adsBlend * 0.75f)
        val kickZ = gameWorld.recoilKickBack * 0.065f
        val kickRot = gameWorld.recoilKickPitch * 2.5f

        // Smooth equip/deploy draw blend
        val equipProg = if (gameWorld.equipAnimTimer > 0f) {
            (1f - gameWorld.equipAnimTimer / gameWorld.equipAnimDuration).coerceIn(0f, 1f)
        } else 1f
        val equipRise = sin(equipProg * (PI.toFloat() * 0.5f))
        val equipDropY = (1f - equipRise) * -0.22f
        val equipPitch = (1f - equipRise) * 26f

        // Reload phase progression for articulated magazine drop + end-of-reload slide rack
        val reloadProg = if (gameWorld.isReloading && w.reloadTimeMs > 0) {
            (gameWorld.reloadElapsed / w.reloadTimeMs.toFloat()).coerceIn(0f, 1f)
        } else 0f
        val reloadTilt = if (gameWorld.isReloading) sin(reloadProg * PI.toFloat()) * 24f else 0f
        val reloadDip = if (gameWorld.isReloading) -sin(reloadProg * PI.toFloat()) * 0.11f else 0f
        val magDropY = when {
            !gameWorld.isReloading -> 0f
            reloadProg < 0.28f -> -(reloadProg / 0.28f) * 0.16f
            reloadProg < 0.64f -> -0.16f
            reloadProg < 0.84f -> -0.16f * (1f - (reloadProg - 0.64f) / 0.20f)
            else -> 0f
        }
        val magDropZ = when {
            !gameWorld.isReloading -> 0f
            reloadProg < 0.64f -> sin((reloadProg / 0.64f) * PI.toFloat()) * 0.03f
            else -> 0f
        }
        val reloadRack = if (gameWorld.isReloading && reloadProg > 0.85f) {
            sin(((reloadProg - 0.85f) / 0.15f) * PI.toFloat()) * 0.055f
        } else 0f

        // Per-shot slide blowback + bolt-action cycling (AWP/Barrett/SPAS-12) + trigger pull
        val slideBlowback = ((gameWorld.slideKickTimer / 0.11f).coerceIn(0f, 1f)) * 0.048f + reloadRack
        val boltDur = if (w.id == WeaponId.SPAS12) 0.42f else gameWorld.boltActionDuration
        val boltProg = if (gameWorld.boltActionTimer > 0f && boltDur > 0f) {
            (1f - gameWorld.boltActionTimer / boltDur).coerceIn(0f, 1f)
        } else 0f
        val boltLiftDeg = when {
            boltProg <= 0f -> 0f
            boltProg < 0.20f -> (boltProg / 0.20f) * 38f
            boltProg < 0.72f -> 38f
            else -> 38f * (1f - (boltProg - 0.72f) / 0.28f)
        }
        val boltPullZ = when {
            boltProg <= 0.18f -> 0f
            boltProg < 0.46f -> ((boltProg - 0.18f) / 0.28f) * 0.072f
            boltProg < 0.72f -> 0.072f * (1f - (boltProg - 0.46f) / 0.26f)
            else -> 0f
        }
        val triggerPullDeg = if (gameWorld.fireCooldown > 0f) 24f else 0f

        val skinObj = gameWorld.weaponSkin
        val inspectRaw = if (gameWorld.inspectTimer > 0f) {
            (1f - gameWorld.inspectTimer / gameWorld.inspectDuration).coerceIn(0f, 1f)
        } else 0f
        // Multi-stage showcase inspection: lift -> left side tilt -> twist barrel -> right flip -> ready
        val inspectBlend = if (inspectRaw > 0f) sin(inspectRaw * PI.toFloat()).coerceIn(0f, 1f) else 0f
        val inspectYaw = when {
            inspectRaw <= 0f -> 0f
            inspectRaw < 0.38f -> -(inspectRaw / 0.38f) * 52f
            inspectRaw < 0.70f -> -52f + ((inspectRaw - 0.38f) / 0.32f) * 108f
            else -> 56f * (1f - ((inspectRaw - 0.70f) / 0.30f))
        }
        val inspectRoll = when {
            inspectRaw <= 0f -> 0f
            inspectRaw < 0.35f -> (inspectRaw / 0.35f) * 28f
            inspectRaw < 0.72f -> 28f - ((inspectRaw - 0.35f) / 0.37f) * 62f
            else -> -34f * (1f - ((inspectRaw - 0.72f) / 0.28f))
        }
        val inspectPitch = sin(inspectRaw * 2f * PI.toFloat()) * 16f + inspectBlend * 10f

        val baseX = 0.23f * (1f - gameWorld.adsBlend * 0.92f) * (1f - inspectBlend * 0.85f) + bobX
        val baseY = -0.21f + gameWorld.adsBlend * 0.06f + inspectBlend * 0.065f - bobY + idleBreathY + reloadDip + equipDropY
        val baseZ = -0.46f + kickZ + gameWorld.adsBlend * 0.055f + inspectBlend * 0.095f

        setUseTex(1f)
        setFogDensity(0f)
        setSpec((specMetal + skinObj.specBoost).coerceAtLeast(0.32f))
        GLES20.glUniform3f(uCameraPos, 0f, 0f, 0f)
        GLES20.glUniform3f(uLightDir, 0.310f, 0.816f, 0.488f)

        val bc = if (w.isEvoLimited || skinObj == WeaponSkin.ORIGINAL) w.bodyColor else skinObj.bodyColor
        val ac = if (w.isEvoLimited || skinObj == WeaponSkin.ORIGINAL) w.accentColor else skinObj.accentColor
        val sleeve = gameWorld.playerCharacter.outfitColor
        val skin = gameWorld.playerCharacter.skinColor

        val skinTex: TextureType? = when {
            w.id == WeaponId.EVO_MAMBO -> TextureType.SKIN_EVO_MAMBO
            w.isEvoLimited -> TextureType.SKIN_EVO_GOLD
            skinObj == WeaponSkin.ASIIMOV -> TextureType.SKIN_ASIIMOV
            skinObj == WeaponSkin.DRAGON_LORE -> TextureType.SKIN_DRAGON_LORE
            skinObj == WeaponSkin.HYPER_BEAST -> TextureType.SKIN_HYPER_BEAST
            skinObj == WeaponSkin.PRINTSTREAM -> TextureType.SKIN_PRINTSTREAM
            skinObj == WeaponSkin.TRICOLOR_VNZL -> TextureType.SKIN_TRICOLOR
            else -> null
        }

        val receiverTex = skinTex ?: TextureType.WEAPON_GUNMETAL
        val furnitureTex = skinTex ?: if (w.id == WeaponId.AK47) TextureType.WEAPON_WOOD_GRIP else TextureType.WEAPON_POLYMER
        val skinTintR = if (skinTex != null) 1.0f else bc[0]
        val skinTintG = if (skinTex != null) 1.0f else bc[1]
        val skinTintB = if (skinTex != null) 1.0f else bc[2]
        val accTintR = if (skinTex != null) 0.94f else ac[0]
        val accTintG = if (skinTex != null) 0.94f else ac[1]
        val accTintB = if (skinTex != null) 0.94f else ac[2]

        fun drawVmMesh(
            mesh: MeshData,
            ox: Float, oy: Float, oz: Float,
            sx: Float, sy: Float, sz: Float,
            r: Float, g: Float, b: Float,
            rotX: Float = 0f, rotY: Float = 0f, rotZ: Float = 0f
        ) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, baseX, baseY, baseZ)
            Matrix.rotateM(modelMatrix, 0, inspectYaw, 0f, 1f, 0f)
            Matrix.rotateM(modelMatrix, 0, inspectPitch + kickRot - equipPitch, 1f, 0f, 0f)
            Matrix.rotateM(modelMatrix, 0, inspectRoll + reloadTilt, 0f, 0f, 1f)
            Matrix.translateM(modelMatrix, 0, ox, oy, oz)
            if (rotY != 0f) Matrix.rotateM(modelMatrix, 0, rotY, 0f, 1f, 0f)
            if (rotZ != 0f) Matrix.rotateM(modelMatrix, 0, rotZ, 0f, 0f, 1f)
            if (rotX != 0f) Matrix.rotateM(modelMatrix, 0, rotX, 1f, 0f, 0f)
            Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
            GLES20.glUniform3f(uColorTint, r, g, b)
            drawMesh(mesh, viewmodelProjMatrix)
        }

        if (w.slot == WeaponSlot.MELEE) {
            // True First-Person Knife Stance with distinct Idle, Deploy, Inspect, and Slash Trail
            val slashProg = if (gameWorld.meleeSlashTimer > 0f) {
                (1f - gameWorld.meleeSlashTimer / gameWorld.meleeSlashDuration).coerceIn(0f, 1f)
            } else 0f
            val slashWhip = if (slashProg > 0f) sin(slashProg * PI.toFloat()).coerceIn(0f, 1f) else 0f
            val slashSweepYaw = -slashWhip * 78f
            val slashDropPitch = -slashWhip * 38f
            val slashTwistRoll = slashWhip * 36f
            val idleDriftY = sin(animTime * 2.4f) * 0.005f
            val idleWristRoll = cos(animTime * 1.9f) * 3.5f

            val karambitDeploySpin = if (w.id == WeaponId.KARAMBIT && equipProg < 1f) (1f - equipRise) * 360f else 0f
            val karambitInspectSpin = if (w.id == WeaponId.KARAMBIT && inspectRaw > 0f) inspectRaw * 720f else 0f
            val karambitSpin = karambitDeploySpin + karambitInspectSpin

            val knifeRootX = baseX - 0.048f - slashWhip * 0.16f
            val knifeRootY = baseY + 0.048f + idleDriftY - slashWhip * 0.045f
            val knifeRootZ = baseZ + 0.085f - slashWhip * 0.10f
            val knifeYaw = 58f + inspectYaw + slashSweepYaw
            val knifePitch = 14f + inspectPitch + slashDropPitch - equipPitch * 0.6f
            val knifeRoll = 26f + idleWristRoll + inspectRoll + slashTwistRoll + karambitSpin

            fun drawKnifePart(
                mesh: MeshData,
                lx: Float, ly: Float, lz: Float,
                sx: Float, sy: Float, sz: Float,
                r: Float, g: Float, b: Float,
                rotX: Float = 0f, rotY: Float = 0f, rotZ: Float = 0f
            ) {
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, knifeRootX, knifeRootY, knifeRootZ)
                Matrix.rotateM(modelMatrix, 0, knifeYaw, 0f, 1f, 0f)
                Matrix.rotateM(modelMatrix, 0, knifeRoll, 0f, 0f, 1f)
                Matrix.rotateM(modelMatrix, 0, knifePitch, 1f, 0f, 0f)
                Matrix.translateM(modelMatrix, 0, lx, ly, lz)
                if (rotY != 0f) Matrix.rotateM(modelMatrix, 0, rotY, 0f, 1f, 0f)
                if (rotZ != 0f) Matrix.rotateM(modelMatrix, 0, rotZ, 0f, 0f, 1f)
                if (rotX != 0f) Matrix.rotateM(modelMatrix, 0, rotX, 1f, 0f, 0f)
                Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
                GLES20.glUniform3f(uColorTint, r, g, b)
                drawMesh(mesh, viewmodelProjMatrix)
            }

            // Forearm & gloved fist wrapped snugly around knife handle (+Z side of bolster)
            bindTexture(TextureType.CHAR_TACTICAL_SUIT)
            drawKnifePart(taperCylinder, 0.0f, -0.015f, 0.21f, 0.056f, 0.17f, 0.056f, sleeve[0], sleeve[1], sleeve[2], rotX = 88f)
            bindTexture(TextureType.WEAPON_POLYMER)
            drawKnifePart(unitSphere, 0.0f, -0.005f, 0.095f, 0.054f, 0.054f, 0.072f, skin[0] * 0.45f, skin[1] * 0.45f, skin[2] * 0.45f)

            val bladeTex = skinTex ?: TextureType.WEAPON_GUNMETAL
            val br = if (skinTex != null) 1.0f else bc[0]
            val bg = if (skinTex != null) 1.0f else bc[1]
            val bb = if (skinTex != null) 1.0f else bc[2]

            when (w.id) {
                WeaponId.KARAMBIT -> {
                    setSpec(0.34f)
                    bindTexture(TextureType.WEAPON_POLYMER)
                    drawKnifePart(taperCylinder, 0f, 0f, 0.075f, 0.032f, 0.14f, 0.038f, ac[0], ac[1], ac[2], rotX = 90f)
                    setSpec(0.86f)
                    bindTexture(bladeTex)
                    drawKnifePart(torusRingMesh, 0f, 0f, 0.165f, 0.068f, 0.048f, 0.068f, br, bg, bb, rotZ = 90f)
                    drawKnifePart(clawBladeMesh, 0f, 0.004f, -0.01f, 0.016f, 0.058f, 0.22f, br, bg, bb)
                    drawKnifePart(unitSphere, 0f, 0.002f, -0.006f, 0.016f, 0.016f, 0.018f, 0.85f, 0.86f, 0.90f)
                }
                WeaponId.BUTTERFLY, WeaponId.EVO_SCYTHE_UMBRA -> {
                    val deployOpen = if (equipProg < 1f) (1f - equipRise) * 68f else 0f
                    val inspectFan = if (inspectRaw > 0f) abs(sin(inspectRaw * PI.toFloat() * 3f)) * 58f else 0f
                    val fan = deployOpen + inspectFan
                    val isEvo = w.isEvoLimited
                    setSpec(0.48f)
                    bindTexture(TextureType.WEAPON_POLYMER)
                    drawKnifePart(unitCube, -0.014f, 0.010f, 0.075f, 0.012f, 0.022f, 0.16f, ac[0], ac[1], ac[2], rotY = -fan)
                    drawKnifePart(unitCube, 0.014f, -0.010f, 0.075f, 0.012f, 0.022f, 0.16f, ac[0] * 0.85f, ac[1] * 0.85f, ac[2] * 0.85f, rotY = fan)
                    drawKnifePart(unitCylinder, 0f, -0.010f, 0.155f, 0.012f, 0.026f, 0.012f, 0.84f, 0.74f, 0.28f, rotZ = 90f)
                    setSpec(0.92f)
                    bindTexture(bladeTex)
                    drawKnifePart(knifeBladeMesh, 0f, 0.004f, -0.01f, 0.015f, 0.054f, if (isEvo) 0.29f else 0.255f, br, bg, bb)
                    w.evoGlowColor?.let { glow ->
                        val pulse = 0.8f + 0.2f * sin(animTime * 6f)
                        setUseTex(0f)
                        setUnlit(1f)
                        drawKnifePart(unitSphere, 0f, 0.008f, -0.025f, 0.020f, 0.020f, 0.020f, glow[0] * pulse, glow[1] * pulse, glow[2] * pulse, rotY = animTime * 190f)
                        drawKnifePart(torusRingMesh, 0f, 0.008f, -0.025f, 0.042f, 0.042f, 0.042f, glow[0], glow[1], glow[2], rotZ = animTime * 150f, rotX = 65f)
                        setUnlit(0f)
                    }
                }
                WeaponId.HUNTSMAN -> {
                    setSpec(0.36f)
                    bindTexture(TextureType.WEAPON_POLYMER)
                    drawKnifePart(taperCylinder, 0f, 0f, 0.078f, 0.036f, 0.16f, 0.042f, ac[0], ac[1], ac[2], rotX = 90f)
                    setSpec(0.84f)
                    bindTexture(TextureType.WEAPON_GUNMETAL)
                    drawKnifePart(unitCube, 0f, 0f, 0f, 0.022f, 0.074f, 0.022f, 0.24f, 0.26f, 0.30f)
                    setSpec(0.92f)
                    bindTexture(bladeTex)
                    drawKnifePart(knifeBladeMesh, 0f, 0.004f, -0.012f, 0.018f, 0.068f, 0.265f, br, bg, bb)
                    for (tooth in 0..4) {
                        drawKnifePart(unitCube, 0f, 0.038f, -0.045f - tooth * 0.028f, 0.011f, 0.012f, 0.013f, br * 0.85f, bg * 0.85f, bb * 0.85f)
                    }
                }
                WeaponId.KATANA -> {
                    setSpec(0.36f)
                    bindTexture(TextureType.WEAPON_POLYMER)
                    drawKnifePart(unitCylinder, 0f, 0f, 0.10f, 0.028f, 0.21f, 0.036f, ac[0], ac[1], ac[2], rotX = 90f)
                    setSpec(0.88f)
                    bindTexture(TextureType.WEAPON_GUNMETAL)
                    drawKnifePart(unitCylinder, 0f, 0f, 0.205f, 0.034f, 0.022f, 0.040f, 0.88f, 0.74f, 0.26f, rotX = 90f)
                    drawKnifePart(unitCylinder, 0f, 0f, -0.004f, 0.082f, 0.012f, 0.082f, 0.90f, 0.76f, 0.28f, rotX = 90f)
                    drawKnifePart(unitCube, 0f, 0f, -0.020f, 0.018f, 0.036f, 0.024f, 0.92f, 0.78f, 0.28f)
                    setSpec(0.96f)
                    bindTexture(bladeTex)
                    drawKnifePart(katanaBladeMesh, 0f, 0.002f, -0.028f, 0.013f, 0.046f, 0.44f, br, bg, bb)
                }
                else -> {
                    setSpec(0.34f)
                    bindTexture(TextureType.WEAPON_POLYMER)
                    drawKnifePart(taperCylinder, 0f, 0f, 0.075f, 0.034f, 0.155f, 0.038f, ac[0], ac[1], ac[2], rotX = 90f)
                    for (rib in 0..3) {
                        drawKnifePart(unitCylinder, 0f, 0f, 0.025f + rib * 0.030f, 0.038f, 0.010f, 0.042f, 0.16f, 0.18f, 0.22f, rotX = 90f)
                    }
                    setSpec(0.86f)
                    bindTexture(TextureType.WEAPON_GUNMETAL)
                    drawKnifePart(unitCylinder, 0f, 0f, 0.155f, 0.042f, 0.022f, 0.042f, 0.24f, 0.26f, 0.30f, rotX = 90f)
                    drawKnifePart(unitCube, 0f, 0f, 0f, 0.020f, 0.074f, 0.020f, 0.24f, 0.26f, 0.30f)
                    drawKnifePart(torusRingMesh, 0f, 0.034f, -0.004f, 0.028f, 0.018f, 0.028f, 0.26f, 0.28f, 0.32f)
                    setSpec(0.94f)
                    bindTexture(bladeTex)
                    drawKnifePart(knifeBladeMesh, 0f, 0.004f, -0.010f, 0.016f, 0.058f, 0.265f, br, bg, bb)
                    drawKnifePart(unitCube, 0f, 0.008f, -0.10f, 0.018f, 0.010f, 0.14f, br * 0.65f, bg * 0.65f, bb * 0.65f)
                    for (tooth in 0..4) {
                        drawKnifePart(unitCube, 0f, 0.032f, -0.042f - tooth * 0.026f, 0.010f, 0.011f, 0.012f, br * 0.82f, bg * 0.82f, bb * 0.82f)
                    }
                }
            }

            // 3D Curved Slash Trail on melee attack
            if (slashWhip > 0.08f) {
                val tc = w.evoGlowColor ?: DEFAULT_SLASH_COLOR
                GLES20.glEnable(GLES20.GL_BLEND)
                GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
                GLES20.glDepthMask(false)
                GLES20.glDisable(GLES20.GL_CULL_FACE)
                setUseTex(0f)
                setUnlit(1f)
                setAlpha((slashWhip * 0.62f).coerceIn(0f, 0.65f))
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, -0.02f + (0.5f - slashProg) * 0.18f, -0.02f, -0.34f)
                Matrix.rotateM(modelMatrix, 0, -24f + slashProg * 36f, 0f, 0f, 1f)
                Matrix.rotateM(modelMatrix, 0, 72f, 0f, 1f, 0f)
                Matrix.scaleM(modelMatrix, 0, 0.012f, 0.09f, 0.34f + slashWhip * 0.12f)
                GLES20.glUniform3f(uColorTint, tc[0], tc[1], tc[2])
                drawMesh(clawBladeMesh, viewmodelProjMatrix)
                setAlpha(1f)
                GLES20.glDepthMask(true)
                GLES20.glEnable(GLES20.GL_CULL_FACE)
                GLES20.glDisable(GLES20.GL_BLEND)
                setUnlit(0f)
            }
            return
        }

        // First-person Gun Forearm Sleeve + Gloved Trigger Hand
        bindTexture(TextureType.CHAR_TACTICAL_SUIT)
        drawVmMesh(taperCylinder, 0.015f, -0.095f, 0.11f, 0.055f, 0.16f, 0.055f, sleeve[0], sleeve[1], sleeve[2], rotX = 65f)
        bindTexture(TextureType.WEAPON_POLYMER)
        drawVmMesh(unitSphere, 0.005f, -0.05f, 0.055f, 0.052f, 0.048f, 0.056f, skin[0] * 0.48f, skin[1] * 0.48f, skin[2] * 0.48f)

        val len = when (w.id) {
            WeaponId.AWP, WeaponId.BARRETT50 -> 0.56f
            WeaponId.M249 -> 0.50f
            WeaponId.AK47, WeaponId.M4A1, WeaponId.SCAR_L, WeaponId.FAMAS,
            WeaponId.EVO_MAMBO, WeaponId.EVO_DRACO_FLAME -> 0.43f
            WeaponId.SPAS12 -> 0.44f
            WeaponId.MP5, WeaponId.P90, WeaponId.EVO_VOID_PULSE -> 0.34f
            else -> 0.21f
        }

        if (w.slot == WeaponSlot.PRIMARY) {
            // 1. Main Receiver + Animated Charging Handle / Bolt Carrier
            bindTexture(receiverTex)
            drawVmMesh(unitCube, 0f, -0.008f, 0.01f, 0.056f, 0.062f, len * 0.62f, skinTintR, skinTintG, skinTintB)
            drawVmMesh(unitCylinder, 0f, 0.022f, 0.0f, 0.058f, len * 0.64f, 0.054f, skinTintR, skinTintG, skinTintB, rotX = 90f)
            drawVmMesh(unitCube, 0f, 0.048f, -0.02f, 0.026f, 0.012f, len * 0.58f, accTintR, accTintG, accTintB)
            bindTexture(TextureType.WEAPON_GUNMETAL)
            // Animated Bolt / Charging Handle (cycles with recoil, reload rack, or bolt action lift+pull)
            drawVmMesh(
                unitCylinder,
                0.036f, 0.024f, -0.02f + slideBlowback + boltPullZ,
                0.014f, 0.042f, 0.014f,
                0.78f, 0.80f, 0.85f,
                rotZ = 90f + boltLiftDeg
            )
            drawVmMesh(unitCylinder, 0f, 0.022f, -len * 0.68f, 0.024f, len * 0.56f, 0.024f, 0.24f, 0.26f, 0.30f, rotX = 90f)
            drawVmMesh(taperCylinder, 0f, 0.022f, -len * 0.96f, 0.036f, 0.065f, 0.036f, if (skinTex != null) 0.28f else ac[0], if (skinTex != null) 0.30f else ac[1], if (skinTex != null) 0.34f else ac[2], rotX = 90f)

            // 2. Stock + Pistol Grip + Animated Trigger + Handguard
            bindTexture(furnitureTex)
            drawVmMesh(taperCylinder, 0f, -0.012f, len * 0.46f, 0.050f, len * 0.42f, 0.088f, accTintR, accTintG, accTintB, rotX = 92f)
            drawVmMesh(unitCylinder, 0f, 0.006f, -len * 0.34f, 0.064f, len * 0.44f, 0.068f, skinTintR, skinTintG, skinTintB, rotX = 90f)
            bindTexture(TextureType.WEAPON_POLYMER)
            drawVmMesh(taperCylinder, 0f, -0.062f, 0.075f, 0.036f, 0.11f, 0.046f, 0.20f, 0.21f, 0.24f, rotX = -22f)
            drawVmMesh(unitCube, 0f, -0.044f, 0.028f, 0.016f, 0.028f, 0.046f, 0.20f, 0.22f, 0.26f)
            // Articulated Trigger Squeeze
            drawVmMesh(unitCube, 0f, -0.040f, 0.030f, 0.007f, 0.018f, 0.009f, 0.72f, 0.74f, 0.78f, rotX = -18f + triggerPullDeg)

            // Support gloved hand gripping handguard / foregrip
            drawVmMesh(unitSphere, -0.032f, -0.035f, -len * 0.32f + boltPullZ * 0.65f, 0.056f, 0.048f, 0.062f, skin[0] * 0.48f, skin[1] * 0.48f, skin[2] * 0.48f)

            // 4. Weapon-Specific Magazine (drops & reinserts on reload!) & Pump Action
            when (w.id) {
                WeaponId.M249 -> {
                    drawVmMesh(unitCube, 0f, -0.088f + magDropY, -0.03f + magDropZ, 0.105f, 0.105f, 0.125f, 0.18f, 0.26f, 0.16f)
                    drawVmMesh(unitCylinder, 0.045f, -0.048f + magDropY * 0.5f, -0.03f, 0.032f, 0.09f, 0.032f, 0.78f, 0.64f, 0.22f, rotX = 90f)
                    drawVmMesh(unitCylinder, -0.028f, -0.022f, -len * 0.55f, 0.014f, 0.14f, 0.014f, 0.15f, 0.16f, 0.18f, rotX = 90f)
                    drawVmMesh(unitCylinder, 0.028f, -0.022f, -len * 0.55f, 0.014f, 0.14f, 0.014f, 0.15f, 0.16f, 0.18f, rotX = 90f)
                }
                WeaponId.P90 -> {
                    drawVmMesh(unitCylinder, 0f, 0.058f - magDropY * 0.65f, -0.05f + magDropZ, 0.048f, 0.24f, 0.032f, 0.32f, 0.36f, 0.42f, rotX = 90f)
                }
                WeaponId.SPAS12 -> {
                    drawVmMesh(unitCylinder, 0f, -0.008f, -len * 0.60f, 0.024f, len * 0.48f, 0.024f, 0.22f, 0.23f, 0.26f, rotX = 90f)
                    // Sliding SPAS-12 Pump Forend
                    drawVmMesh(unitCylinder, 0f, -0.014f, -len * 0.38f + boltPullZ, 0.058f, 0.16f, 0.058f, 0.12f, 0.12f, 0.14f, rotX = 90f)
                }
                WeaponId.AK47 -> {
                    drawVmMesh(unitCylinder, 0f, 0.044f, -len * 0.38f, 0.022f, 0.16f, 0.022f, 0.24f, 0.26f, 0.30f, rotX = 90f)
                    drawVmMesh(unitCube, 0f, -0.072f + magDropY, -0.03f + magDropZ, 0.036f, 0.085f, 0.058f, 0.58f, 0.32f, 0.14f, rotX = -10f)
                    drawVmMesh(unitCube, 0f, -0.142f + magDropY, -0.055f + magDropZ, 0.034f, 0.085f, 0.055f, 0.54f, 0.29f, 0.12f, rotX = -26f)
                }
                else -> {
                    drawVmMesh(taperCylinder, 0f, -0.052f, -len * 0.36f, 0.030f, 0.075f, 0.030f, 0.12f, 0.13f, 0.15f, rotX = 8f)
                    drawVmMesh(unitCube, 0f, -0.095f + magDropY, -0.02f + magDropZ, 0.038f, 0.14f, 0.062f, 0.15f, 0.16f, 0.18f, rotX = -7f)
                }
            }

            // 5. Optics / Scopes with Reflective Glowing Lens
            bindTexture(TextureType.WEAPON_GUNMETAL)
            if (w.id == WeaponId.AWP || w.id == WeaponId.BARRETT50) {
                drawVmMesh(unitCylinder, 0f, 0.062f, 0.04f, 0.042f, 0.022f, 0.042f, 0.22f, 0.24f, 0.28f, rotX = 90f)
                drawVmMesh(unitCylinder, 0f, 0.062f, -0.08f, 0.042f, 0.022f, 0.042f, 0.22f, 0.24f, 0.28f, rotX = 90f)
                drawVmMesh(unitCylinder, 0f, 0.086f, -0.03f, 0.036f, 0.24f, 0.036f, 0.16f, 0.18f, 0.22f, rotX = 90f)
                drawVmMesh(taperCylinder, 0f, 0.086f, -0.16f, 0.052f, 0.065f, 0.052f, 0.18f, 0.19f, 0.22f, rotX = -90f)
                setUseTex(0f)
                setUnlit(1f)
                drawVmMesh(shadowDisc, 0f, 0.086f, 0.092f, 0.028f, 1f, 0.028f, 0.05f, 0.85f, 1.0f, rotX = 90f)
                setUnlit(0f)
            } else if (w.id == WeaponId.M4A1 || w.id == WeaponId.MP5 || w.id == WeaponId.SCAR_L || w.id == WeaponId.FAMAS) {
                drawVmMesh(unitCube, -0.020f, 0.070f, 0.0f, 0.008f, 0.038f, 0.072f, 0.20f, 0.22f, 0.26f)
                drawVmMesh(unitCube, 0.020f, 0.070f, 0.0f, 0.008f, 0.038f, 0.072f, 0.20f, 0.22f, 0.26f)
                drawVmMesh(unitCube, 0f, 0.090f, 0.0f, 0.048f, 0.008f, 0.072f, 0.20f, 0.22f, 0.26f)
                setUseTex(0f)
                setUnlit(1f)
                drawVmMesh(unitSphere, 0f, 0.072f, 0.0f, 0.008f, 0.008f, 0.008f, 0.0f, 0.95f, 1.0f)
                setUnlit(0f)
            } else {
                drawVmMesh(unitCylinder, 0f, 0.048f, -len * 0.72f, 0.012f, 0.032f, 0.012f, 0.22f, 0.24f, 0.28f)
            }
        } else {
            // Sculpted Pistols / Revolver with Articulated Blowback Slide + Magazine + Trigger
            bindTexture(TextureType.WEAPON_POLYMER)
            drawVmMesh(taperCylinder, 0f, -0.062f, 0.058f, 0.042f, 0.12f, 0.056f, 0.18f, 0.19f, 0.22f, rotX = 16f)
            // Detaching pistol magazine from bottom grip on reload
            if (w.id != WeaponId.PYTHON) {
                drawVmMesh(unitCube, 0f, -0.078f + magDropY * 0.85f, 0.062f + magDropZ, 0.026f, 0.085f, 0.036f, 0.24f, 0.26f, 0.30f, rotX = 16f)
            }
            drawVmMesh(unitCube, 0f, -0.030f, 0.005f, 0.014f, 0.024f, 0.042f, 0.20f, 0.21f, 0.24f)
            // Trigger pull
            drawVmMesh(unitCube, 0f, -0.028f, 0.006f, 0.006f, 0.016f, 0.008f, 0.75f, 0.78f, 0.82f, rotX = -16f + triggerPullDeg)
            bindTexture(furnitureTex)
            drawVmMesh(unitCube, 0f, 0.002f, -0.01f, 0.044f, 0.036f, 0.21f, accTintR, accTintG, accTintB)
            // Blowback Pistol Upper Slide
            bindTexture(receiverTex)
            drawVmMesh(unitCylinder, 0f, 0.026f, -0.015f + slideBlowback, 0.046f, 0.22f, 0.042f, skinTintR, skinTintG, skinTintB, rotX = 90f)
            bindTexture(TextureType.WEAPON_GUNMETAL)
            drawVmMesh(unitCylinder, 0f, 0.024f, -0.135f, 0.022f, 0.05f, 0.022f, 0.28f, 0.30f, 0.34f, rotX = 90f)

            setUseTex(0f)
            setUnlit(1f)
            drawVmMesh(unitSphere, 0f, 0.048f, -0.115f + slideBlowback, 0.007f, 0.007f, 0.007f, 0.15f, 0.98f, 0.45f)
            setUnlit(0f)

            if (w.id == WeaponId.USPS) {
                bindTexture(TextureType.WEAPON_GUNMETAL)
                setUseTex(1f)
                drawVmMesh(unitCylinder, 0f, 0.024f, -0.22f, 0.036f, 0.16f, 0.036f, 0.14f, 0.15f, 0.18f, rotX = 90f)
            } else if (w.id == WeaponId.PYTHON) {
                bindTexture(TextureType.WEAPON_GUNMETAL)
                setUseTex(1f)
                drawVmMesh(unitCylinder, 0f, 0.016f, -0.02f, 0.068f, 0.088f, 0.068f, 0.72f, 0.76f, 0.82f, rotX = 90f)
            } else if (w.id == WeaponId.TEC9) {
                bindTexture(TextureType.WEAPON_GUNMETAL)
                setUseTex(1f)
                drawVmMesh(unitCube, 0f, -0.065f + magDropY, -0.065f + magDropZ, 0.028f, 0.14f, 0.042f, 0.16f, 0.18f, 0.22f, rotX = 8f)
            } else if (w.id == WeaponId.CZ75) {
                bindTexture(TextureType.WEAPON_POLYMER)
                setUseTex(1f)
                drawVmMesh(unitCube, 0f, -0.055f + magDropY, -0.085f + magDropZ, 0.026f, 0.095f, 0.036f, ac[0], ac[1], ac[2], rotX = -10f)
            }
        }

        // 6. Clean Evo Holographic Energy Rails + Side/Under-Clear Floating Core (unobstructed ADS!)
        w.evoGlowColor?.let { glow ->
            val inspectBoost = 1f + inspectBlend * 0.35f + (1f - equipRise) * 0.25f
            val adsClear = (1f - gameWorld.adsBlend * 0.88f).coerceIn(0.10f, 1f)
            val pulse = (0.78f + 0.22f * sin(animTime * 6.5f)) * inspectBoost
            val bobOrb = sin(animTime * 4.2f) * 0.006f
            setUseTex(0f)
            setUnlit(1f)
            if (w.slot == WeaponSlot.PRIMARY) {
                drawVmMesh(unitCube, -0.031f, 0.018f, -0.04f, 0.006f, 0.010f, len * 0.48f, glow[0] * pulse, glow[1] * pulse, glow[2] * pulse)
                drawVmMesh(unitCube, 0.031f, 0.018f, -0.04f, 0.006f, 0.010f, len * 0.48f, glow[0] * pulse, glow[1] * pulse, glow[2] * pulse)
                val coreScale = 0.018f * adsClear * inspectBoost
                drawVmMesh(unitSphere, -0.038f, 0.046f + bobOrb, -0.04f, coreScale, coreScale, coreScale, glow[0], glow[1], glow[2], rotY = animTime * 210f)
                drawVmMesh(unitCylinder, -0.038f, 0.046f + bobOrb, -0.04f, coreScale * 1.7f, 0.005f, coreScale * 1.7f, 1.0f, 0.86f, 0.26f, rotZ = animTime * 160f)
            } else if (w.slot == WeaponSlot.SECONDARY) {
                drawVmMesh(unitCube, -0.024f, 0.028f, -0.015f + slideBlowback, 0.005f, 0.008f, 0.16f, glow[0] * pulse, glow[1] * pulse, glow[2] * pulse)
                drawVmMesh(unitCube, 0.024f, 0.028f, -0.015f + slideBlowback, 0.005f, 0.008f, 0.16f, glow[0] * pulse, glow[1] * pulse, glow[2] * pulse)
                val pistolCore = 0.014f * adsClear * inspectBoost
                drawVmMesh(unitSphere, -0.030f, 0.042f + bobOrb, -0.02f, pistolCore, pistolCore, pistolCore, glow[0], glow[1], glow[2])
            }
            setUnlit(0f)
        }

        if (gameWorld.muzzleFlashTimer > 0f && w.slot != WeaponSlot.MELEE) {
            setUseTex(0f)
            setUnlit(1f)
            val fz = if (w.slot == WeaponSlot.PRIMARY) -len * 1.02f else -0.24f
            val fg = w.evoGlowColor
            drawVmMesh(
                unitSphere, 0f, 0.022f, fz, 0.14f, 0.14f, 0.22f,
                fg?.get(0) ?: 1.0f,
                fg?.get(1) ?: 0.86f,
                fg?.get(2) ?: 0.30f,
                rotY = animTime * 900f
            )
            setUnlit(0f)
        }
    }

    private fun bindTexture(type: TextureType) {
        if (boundTextureType == type) return
        val texId = textures[type] ?: return
        boundTextureType = type
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
        GLES20.glUniform1i(uTexture, 0)
    }

    private fun drawMesh(mesh: MeshData, viewProj: FloatArray) {
        if (program == 0 || mesh.vboId == 0 || aPosition < 0 || aNormal < 0 || aTexCoord < 0) return
        Matrix.multiplyMM(mvpMatrix, 0, viewProj, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(uMVPMatrix, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(uModelMatrix, 1, false, modelMatrix, 0)

        if (boundVboId != mesh.vboId) {
            boundVboId = mesh.vboId
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, mesh.vboId)
            GLES20.glVertexAttribPointer(aPosition, 3, GLES20.GL_FLOAT, false, MeshData.STRIDE_BYTES, 0)
            GLES20.glVertexAttribPointer(aNormal, 3, GLES20.GL_FLOAT, false, MeshData.STRIDE_BYTES, 3 * 4)
            GLES20.glVertexAttribPointer(aTexCoord, 2, GLES20.GL_FLOAT, false, MeshData.STRIDE_BYTES, 6 * 4)
        }

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, mesh.vertexCount)
    }

    companion object {
        private val DEFAULT_SLASH_COLOR = floatArrayOf(0.88f, 0.94f, 1.0f)
    }
}
