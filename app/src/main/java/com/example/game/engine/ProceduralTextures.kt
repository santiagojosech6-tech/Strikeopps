package com.example.game.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.opengl.GLES20
import android.opengl.GLUtils
import com.example.game.model.GraphicsQuality
import kotlin.math.sin
import kotlin.random.Random

object ProceduralTextures {

    private const val GL_TEXTURE_MAX_ANISOTROPY_EXT = 0x84FE
    private const val GL_MAX_TEXTURE_MAX_ANISOTROPY_EXT = 0x84FF

    fun loadAllTextures(quality: GraphicsQuality = GraphicsQuality.ALTA): Map<TextureType, Int> {
        val baseTexSize = quality.textureSize
        val minFilter = if (quality.trilinearMipmaps) {
            GLES20.GL_LINEAR_MIPMAP_LINEAR
        } else {
            GLES20.GL_LINEAR_MIPMAP_NEAREST
        }
        val anisoLevel = resolveSupportedAnisotropy(quality.anisotropy)
        val result = mutableMapOf<TextureType, Int>()
        TextureType.entries.forEach { type ->
            val isHeroDetail = type.name.startsWith("SKIN_") ||
                type.name.startsWith("WEAPON_") ||
                type.name.startsWith("CHAR_")
            val sizeForType = when {
                quality == GraphicsQuality.HD_4K -> 512
                quality == GraphicsQuality.ALTA && isHeroDetail -> 512
                isHeroDetail -> baseTexSize.coerceAtLeast(256)
                else -> baseTexSize
            }
            val useArgb8888 = quality.useHighColorTextures && (quality == GraphicsQuality.HD_4K || isHeroDetail)
            val bmp = createTextureBitmap(type, sizeForType, useArgb8888)
            val texId = uploadBitmapTexture(bmp, minFilter, anisoLevel)
            bmp.recycle()
            result[type] = texId
        }
        return result
    }

    fun deleteTextures(textures: Map<TextureType, Int>) {
        if (textures.isEmpty()) return
        val ids = textures.values.filter { it != 0 }.toIntArray()
        if (ids.isNotEmpty()) {
            GLES20.glDeleteTextures(ids.size, ids, 0)
        }
    }

    private fun resolveSupportedAnisotropy(requested: Float): Float {
        if (requested <= 1.0f) return 1.0f
        val extensions = runCatching { GLES20.glGetString(GLES20.GL_EXTENSIONS) }.getOrNull().orEmpty()
        if (!extensions.contains("GL_EXT_texture_filter_anisotropic")) return 1.0f
        val maxBuf = FloatArray(1)
        GLES20.glGetFloatv(GL_MAX_TEXTURE_MAX_ANISOTROPY_EXT, maxBuf, 0)
        val maxSupported = maxBuf[0].coerceAtLeast(1.0f)
        return requested.coerceIn(1.0f, maxSupported)
    }

    private fun uploadBitmapTexture(bitmap: Bitmap, minFilter: Int, anisotropy: Float): Int {
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        val texId = ids[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, minFilter)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_REPEAT)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_REPEAT)
        if (anisotropy > 1.0f) {
            GLES20.glTexParameterf(GLES20.GL_TEXTURE_2D, GL_TEXTURE_MAX_ANISOTROPY_EXT, anisotropy)
        }
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bitmap, 0)
        GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
        return texId
    }

    private fun createTextureBitmap(type: TextureType, size: Int, highColor: Boolean): Bitmap {
        val config = if (highColor) Bitmap.Config.ARGB_8888 else Bitmap.Config.RGB_565
        val bmp = Bitmap.createBitmap(size, size, config)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG)
        val s = size / 256f
        val rng = Random(type.ordinal * 1337 + 7)

        when (type) {
            TextureType.SANDSTONE_BRICK -> {
                // CS:S de_dust2 authentic sandstone wall
                canvas.drawColor(Color.rgb(200, 170, 126))
                val rows = 8
                val cols = 4
                val rowH = size / rows
                val colW = size / cols
                for (r in 0 until rows) {
                    val offset = if (r % 2 == 0) 0 else colW / 2
                    for (c in -1..cols) {
                        val shade = rng.nextInt(-16, 16)
                        paint.color = Color.rgb(
                            (198 + shade).coerceIn(0, 255),
                            (168 + shade).coerceIn(0, 255),
                            (124 + shade).coerceIn(0, 255)
                        )
                        val x = c * colW + offset
                        val y = r * rowH
                        canvas.drawRect(x + 2f * s, y + 2f * s, x + colW - 2f * s, y + rowH - 2f * s, paint)
                    }
                }
                paint.color = Color.argb(75, 90, 70, 48)
                paint.strokeWidth = 3f * s
                for (r in 0..rows) {
                    canvas.drawLine(0f, r * rowH.toFloat(), size.toFloat(), r * rowH.toFloat(), paint)
                }
                applyFastPixelGrain(bmp, rng, 14)
            }

            TextureType.WOOD_CRATE -> {
                // Iconic Garry's Mod / HL2 models/props_junk/wood_crate001a
                canvas.drawColor(Color.rgb(154, 108, 60))
                paint.color = Color.rgb(112, 74, 38)
                val border = 26f * s
                canvas.drawRect(0f, 0f, size.toFloat(), border, paint)
                canvas.drawRect(0f, size - border, size.toFloat(), size.toFloat(), paint)
                canvas.drawRect(0f, 0f, border, size.toFloat(), paint)
                canvas.drawRect(size - border, 0f, size.toFloat(), size.toFloat(), paint)
                // Crossed X wooden slats
                paint.strokeWidth = 22f * s
                canvas.drawLine(border * 0.7f, border * 0.7f, size - border * 0.7f, size - border * 0.7f, paint)
                canvas.drawLine(size - border * 0.7f, border * 0.7f, border * 0.7f, size - border * 0.7f, paint)
                // Plank horizontal seams & dark nails
                paint.color = Color.argb(110, 52, 32, 16)
                paint.strokeWidth = 2.5f * s
                for (i in 1..5) {
                    val y = border + i * ((size - border * 2f) / 6f)
                    canvas.drawLine(border, y, size - border, y, paint)
                }
                paint.color = Color.rgb(38, 34, 32)
                for (nx in listOf(12f * s, size - 12f * s)) {
                    for (ny in listOf(12f * s, size * 0.5f, size - 12f * s)) {
                        canvas.drawCircle(nx, ny, 3.2f * s, paint)
                    }
                }
                applyFastPixelGrain(bmp, rng, 12)
            }

            TextureType.CONTAINER_BLUE -> drawSourceCorrugatedContainer(canvas, size, s, Color.rgb(36, 86, 138), Color.rgb(24, 60, 102))
            TextureType.CONTAINER_ORANGE -> drawSourceCorrugatedContainer(canvas, size, s, Color.rgb(192, 84, 36), Color.rgb(148, 58, 22))

            TextureType.SAND_GROUND -> {
                canvas.drawColor(Color.rgb(206, 180, 136))
                paint.color = Color.argb(32, 118, 92, 58)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 2f * s
                canvas.drawRect(1f, 1f, size - 1f, size - 1f, paint)
                applyFastPixelGrain(bmp, rng, 15)
            }

            TextureType.CONCRETE_FLOOR -> {
                // gm_construct concretefloor028a slabs with expansion joints & subtle highlight bevels
                canvas.drawColor(Color.rgb(110, 116, 125))
                paint.style = Paint.Style.STROKE
                paint.color = Color.argb(120, 36, 40, 48)
                paint.strokeWidth = 4f * s
                canvas.drawRect(2f * s, 2f * s, size - 2f * s, size - 2f * s, paint)
                canvas.drawLine(size / 2f, 0f, size / 2f, size.toFloat(), paint)
                canvas.drawLine(0f, size / 2f, size.toFloat(), size / 2f, paint)
                paint.color = Color.argb(65, 225, 232, 240)
                paint.strokeWidth = 2f * s
                canvas.drawLine(size / 2f + 4f * s, 0f, size / 2f + 4f * s, size.toFloat(), paint)
                canvas.drawLine(0f, size / 2f + 4f * s, size.toFloat(), size / 2f + 4f * s, paint)
                paint.style = Paint.Style.FILL
                applyFastPixelGrain(bmp, rng, 14)
            }

            TextureType.TECH_WALL -> {
                // Half-Life 2 / Combine metal wall panel with recessed rivets & hazard trim
                canvas.drawColor(Color.rgb(62, 72, 88))
                paint.color = Color.rgb(38, 44, 56)
                canvas.drawRect(0f, 0f, size.toFloat(), 28f * s, paint)
                canvas.drawRect(0f, size - 28f * s, size.toFloat(), size.toFloat(), paint)
                paint.color = Color.rgb(235, 142, 24)
                canvas.drawRect(0f, size - 42f * s, size.toFloat(), size - 32f * s, paint)
                paint.color = Color.rgb(86, 98, 116)
                canvas.drawRect(14f * s, 38f * s, size / 2f - 6f * s, size - 54f * s, paint)
                canvas.drawRect(size / 2f + 6f * s, 38f * s, size - 14f * s, size - 54f * s, paint)
                paint.color = Color.argb(120, 195, 210, 230)
                canvas.drawRect(14f * s, 38f * s, size / 2f - 6f * s, 42f * s, paint)
                canvas.drawRect(size / 2f + 6f * s, 38f * s, size - 14f * s, 42f * s, paint)
                paint.color = Color.rgb(34, 38, 46)
                for (rx in listOf(22f * s, size / 2f - 14f * s, size / 2f + 14f * s, size - 22f * s)) {
                    canvas.drawCircle(rx, 48f * s, 3.2f * s, paint)
                    canvas.drawCircle(rx, size - 64f * s, 3.2f * s, paint)
                }
                applyFastPixelGrain(bmp, rng, 10)
            }

            TextureType.HAZARD_BARRIER -> {
                canvas.drawColor(Color.rgb(64, 68, 76))
                paint.color = Color.rgb(235, 172, 22)
                paint.strokeWidth = 22f * s
                val step = (44f * s).toInt().coerceAtLeast(16)
                for (i in -size..size * 2 step step) {
                    canvas.drawLine(i.toFloat(), 0f, i - 72f * s, 72f * s, paint)
                }
                paint.color = Color.rgb(50, 54, 62)
                canvas.drawRect(0f, 66f * s, size.toFloat(), size.toFloat(), paint)
                applyFastPixelGrain(bmp, rng, 10)
            }

            TextureType.ASPHALT_ROAD -> {
                canvas.drawColor(Color.rgb(54, 58, 66))
                paint.color = Color.rgb(222, 182, 52)
                canvas.drawRect(size / 2f - 5f * s, 16f * s, size / 2f + 5f * s, 96f * s, paint)
                canvas.drawRect(size / 2f - 5f * s, 144f * s, size / 2f + 5f * s, 224f * s, paint)
                applyFastPixelGrain(bmp, rng, 16)
            }

            TextureType.RED_BRICK_URBAN -> {
                // gm_construct brickwall003a
                canvas.drawColor(Color.rgb(156, 72, 56))
                val rows = 8
                val cols = 4
                val rowH = size / rows
                val colW = size / cols
                for (r in 0 until rows) {
                    val offset = if (r % 2 == 0) 0 else colW / 2
                    for (c in -1..cols) {
                        val shade = rng.nextInt(-18, 18)
                        paint.color = Color.rgb(
                            (154 + shade).coerceIn(0, 255),
                            (70 + shade / 2).coerceIn(0, 255),
                            (54 + shade / 2).coerceIn(0, 255)
                        )
                        val x = c * colW + offset
                        val y = r * rowH
                        canvas.drawRect(x + 2f * s, y + 2f * s, x + colW - 2f * s, y + rowH - 2f * s, paint)
                    }
                }
                paint.color = Color.rgb(42, 54, 70)
                canvas.drawRect(22f * s, 40f * s, 108f * s, 112f * s, paint)
                canvas.drawRect(148f * s, 40f * s, 234f * s, 112f * s, paint)
                applyFastPixelGrain(bmp, rng, 11)
            }

            TextureType.NEON_CONCRETE -> {
                canvas.drawColor(Color.rgb(30, 34, 48))
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 4f * s
                paint.color = Color.rgb(0, 212, 244)
                canvas.drawRect(6f * s, 6f * s, size - 6f * s, size - 6f * s, paint)
                paint.color = Color.rgb(235, 50, 140)
                canvas.drawLine(0f, size / 2f, size.toFloat(), size / 2f, paint)
                applyFastPixelGrain(bmp, rng, 10)
            }

            TextureType.STONE_DOJO -> {
                canvas.drawColor(Color.rgb(198, 192, 178))
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 4f * s
                paint.color = Color.rgb(112, 106, 94)
                canvas.drawRect(4f * s, 4f * s, size - 4f * s, size - 4f * s, paint)
                canvas.drawRect(36f * s, 36f * s, size - 36f * s, size - 36f * s, paint)
                applyFastPixelGrain(bmp, rng, 12)
            }

            TextureType.SOURCE_DEV_GRID -> {
                // Iconic Garry's Mod / Source Engine dev_measurewall metric grid!
                canvas.drawColor(Color.rgb(118, 122, 128))
                val cell = size / 4f
                paint.color = Color.rgb(102, 106, 112)
                canvas.drawRect(0f, 0f, cell * 2f, cell * 2f, paint)
                canvas.drawRect(cell * 2f, cell * 2f, size.toFloat(), size.toFloat(), paint)
                // Bright orange Source dev accent band
                paint.color = Color.rgb(230, 126, 34)
                canvas.drawRect(0f, size - 24f * s, size.toFloat(), size.toFloat(), paint)
                // Metric white grid lines
                paint.style = Paint.Style.STROKE
                paint.color = Color.argb(185, 240, 244, 248)
                paint.strokeWidth = 2f * s
                for (i in 0..4) {
                    val p = i * cell
                    canvas.drawLine(p, 0f, p, size.toFloat(), paint)
                    canvas.drawLine(0f, p, size.toFloat(), p, paint)
                }
                // Center metric crosshair
                paint.strokeWidth = 3f * s
                val mid = size * 0.5f
                canvas.drawLine(mid - 20f * s, mid, mid + 20f * s, mid, paint)
                canvas.drawLine(mid, mid - 20f * s, mid, mid + 20f * s, paint)
            }

            TextureType.GRASS_FLATGRASS -> {
                // Classic Garry's Mod gm_flatgrass / gm_construct nature/grassfloor002a
                canvas.drawColor(Color.rgb(84, 146, 56))
                val pixels = IntArray(size * size)
                for (y in 0 until size) {
                    for (x in 0 until size) {
                        val blade = if ((x * 3 + y * 5) % 11 == 0) 14 else 0
                        val patch = ((sin(x * 0.14f) * sin(y * 0.14f)) * 12f).toInt() + rng.nextInt(-10, 11)
                        val r = (76 + patch + blade / 2).coerceIn(45, 130)
                        val g = (144 + patch + blade).coerceIn(105, 195)
                        val b = (48 + patch / 2).coerceIn(28, 95)
                        pixels[y * size + x] = Color.rgb(r, g, b)
                    }
                }
                bmp.setPixels(pixels, 0, size, 0, 0, size, size)
            }

            TextureType.DARKRP_PLASTER -> {
                // rp_downtown_v4c warm stucco wall + dark baseboard trim + window frames
                canvas.drawColor(Color.rgb(208, 194, 166))
                paint.color = Color.rgb(92, 82, 72)
                canvas.drawRect(0f, size - 40f * s, size.toFloat(), size.toFloat(), paint)
                paint.color = Color.rgb(162, 146, 120)
                canvas.drawRect(0f, size - 46f * s, size.toFloat(), size - 40f * s, paint)
                paint.color = Color.rgb(48, 60, 74)
                canvas.drawRect(24f * s, 36f * s, 108f * s, 128f * s, paint)
                canvas.drawRect(148f * s, 36f * s, 232f * s, 128f * s, paint)
                applyFastPixelGrain(bmp, rng, 11)
            }

            TextureType.CONSTRUCT_WATER -> {
                // Classic Source / gm_construct cyan water surface caustics
                val pixels = IntArray(size * size)
                for (y in 0 until size) {
                    for (x in 0 until size) {
                        val wave = sin(x * 0.18f + y * 0.12f) + sin(x * 0.11f - y * 0.21f)
                        val caustic = (wave * 24f).toInt()
                        val r = (24 + caustic / 2).coerceIn(8, 80)
                        val g = (148 + caustic).coerceIn(105, 225)
                        val b = (196 + caustic).coerceIn(150, 255)
                        pixels[y * size + x] = Color.rgb(r, g, b)
                    }
                }
                bmp.setPixels(pixels, 0, size, 0, 0, size, size)
            }

            TextureType.WEAPON_GUNMETAL -> {
                // CS:S / Garry's Mod brushed Parkerized gunmetal with rivets & serrations
                canvas.drawColor(Color.rgb(198, 204, 214))
                val pixels = IntArray(size * size)
                for (y in 0 until size) {
                    val streak = ((sin(y * 0.7f) * 10f) + rng.nextInt(-8, 9)).toInt()
                    val serration = if (y % 12 < 2) -22 else 0
                    for (x in 0 until size) {
                        val grain = rng.nextInt(-6, 7)
                        val v = (204 + streak + serration + grain).coerceIn(135, 250)
                        pixels[y * size + x] = Color.rgb(v, v, (v + 4).coerceAtMost(255))
                    }
                }
                bmp.setPixels(pixels, 0, size, 0, 0, size, size)
                paint.color = Color.rgb(110, 115, 124)
                for (rx in listOf(22f * s, size - 22f * s)) {
                    for (ry in listOf(28f * s, size - 28f * s)) {
                        canvas.drawCircle(rx, ry, 4.5f * s, paint)
                    }
                }
            }

            TextureType.WEAPON_WOOD_GRIP -> {
                // Classic AK-47 / HL2 laminated walnut wood grain
                val pixels = IntArray(size * size)
                for (y in 0 until size) {
                    for (x in 0 until size) {
                        val wave = sin((y * 0.22f) + sin(x * 0.08f) * 2.5f)
                        val shade = (wave * 22f).toInt() + rng.nextInt(-7, 8)
                        val r = (196 + shade).coerceIn(120, 245)
                        val g = (146 + (shade * 0.7f).toInt()).coerceIn(85, 210)
                        val b = (96 + (shade * 0.45f).toInt()).coerceIn(55, 165)
                        pixels[y * size + x] = Color.rgb(r, g, b)
                    }
                }
                bmp.setPixels(pixels, 0, size, 0, 0, size, size)
            }

            TextureType.WEAPON_POLYMER -> {
                // Tactical stippled polymer + grip ribs
                val pixels = IntArray(size * size)
                for (y in 0 until size) {
                    val rib = if (y % 10 < 3) -22 else 8
                    for (x in 0 until size) {
                        val stipple = if ((x + y) % 3 == 0) rng.nextInt(-18, 12) else rng.nextInt(-6, 6)
                        val v = (186 + rib + stipple).coerceIn(115, 240)
                        pixels[y * size + x] = Color.rgb(v, v, v)
                    }
                }
                bmp.setPixels(pixels, 0, size, 0, 0, size, size)
            }

            TextureType.WEAPON_CAMO -> {
                canvas.drawColor(Color.rgb(236, 240, 246))
                paint.isAntiAlias = true
                paint.style = Paint.Style.FILL
                val shapes = listOf(
                    floatArrayOf(0f, 0f, 112f, 52f, 42f, 128f),
                    floatArrayOf(110f, 12f, 244f, 0f, 202f, 108f),
                    floatArrayOf(34f, 128f, 176f, 104f, 126f, 224f),
                    floatArrayOf(178f, 116f, 256f, 152f, 212f, 256f)
                )
                shapes.forEachIndexed { idx, pts ->
                    paint.color = when (idx % 3) {
                        0 -> Color.rgb(92, 98, 112)
                        1 -> Color.rgb(156, 164, 178)
                        else -> Color.rgb(58, 64, 76)
                    }
                    val path = android.graphics.Path().apply {
                        moveTo(pts[0] * s, pts[1] * s)
                        lineTo(pts[2] * s, pts[3] * s)
                        lineTo(pts[4] * s, pts[5] * s)
                        close()
                    }
                    canvas.drawPath(path, paint)
                }
            }

            TextureType.SKIN_ASIIMOV -> {
                // Iconic CS2 Asiimov: crisp white panels + bright safety orange chevrons + charcoal tech blocks
                paint.isAntiAlias = true
                canvas.drawColor(Color.rgb(244, 246, 250))
                paint.style = Paint.Style.FILL
                // Charcoal angled plates
                paint.color = Color.rgb(26, 30, 38)
                canvas.drawPath(android.graphics.Path().apply {
                    moveTo(0f, 0f); lineTo(126f * s, 0f); lineTo(52f * s, 96f * s); lineTo(0f, 96f * s); close()
                }, paint)
                canvas.drawPath(android.graphics.Path().apply {
                    moveTo(156f * s, 256f * s); lineTo(256f * s, 148f * s); lineTo(256f * s, 256f * s); close()
                }, paint)
                // Vivid orange geometric bands
                paint.color = Color.rgb(255, 104, 12)
                canvas.drawPath(android.graphics.Path().apply {
                    moveTo(88f * s, 0f); lineTo(192f * s, 0f); lineTo(92f * s, 256f * s); lineTo(8f * s, 256f * s); close()
                }, paint)
                paint.color = Color.rgb(244, 246, 250)
                canvas.drawPath(android.graphics.Path().apply {
                    moveTo(132f * s, 0f); lineTo(164f * s, 0f); lineTo(62f * s, 256f * s); lineTo(34f * s, 256f * s); close()
                }, paint)
                // Clean technical pin-stripes
                paint.color = Color.rgb(255, 104, 12)
                paint.strokeWidth = 6f * s
                canvas.drawLine(0f, 186f * s, 256f * s, 86f * s, paint)
                paint.color = Color.rgb(26, 30, 38)
                paint.strokeWidth = 4f * s
                canvas.drawLine(0f, 198f * s, 256f * s, 98f * s, paint)
            }

            TextureType.SKIN_DRAGON_LORE -> {
                // Iconic burnished gold base + emerald forest accents + fiery crimson dragon flames
                paint.isAntiAlias = true
                canvas.drawColor(Color.rgb(232, 178, 36))
                paint.style = Paint.Style.FILL
                // Deep olive-emerald top & bottom trim
                paint.color = Color.rgb(34, 54, 34)
                canvas.drawRect(0f, 0f, size.toFloat(), 26f * s, paint)
                canvas.drawRect(0f, size - 26f * s, size.toFloat(), size.toFloat(), paint)
                // Serpentine emerald dragon body wave
                paint.color = Color.rgb(28, 118, 62)
                canvas.drawPath(android.graphics.Path().apply {
                    moveTo(0f, 155f * s)
                    lineTo(72f * s, 82f * s)
                    lineTo(148f * s, 126f * s)
                    lineTo(222f * s, 58f * s)
                    lineTo(256f * s, 92f * s)
                    lineTo(256f * s, 154f * s)
                    lineTo(156f * s, 188f * s)
                    lineTo(80f * s, 146f * s)
                    lineTo(0f, 210f * s)
                    close()
                }, paint)
                // Bright fiery crimson/orange flames
                paint.color = Color.rgb(228, 42, 24)
                canvas.drawPath(android.graphics.Path().apply {
                    moveTo(28f * s, 110f * s); lineTo(118f * s, 52f * s); lineTo(92f * s, 124f * s); close()
                }, paint)
                canvas.drawPath(android.graphics.Path().apply {
                    moveTo(142f * s, 134f * s); lineTo(246f * s, 148f * s); lineTo(192f * s, 212f * s); close()
                }, paint)
                // Crisp gold knotwork highlights
                paint.color = Color.rgb(255, 224, 92)
                paint.strokeWidth = 5f * s
                canvas.drawLine(0f, 34f * s, size.toFloat(), 34f * s, paint)
                canvas.drawLine(0f, size - 34f * s, size.toFloat(), size - 34f * s, paint)
            }

            TextureType.SKIN_HYPER_BEAST -> {
                // Vivid Hyper Beast neon splash: deep cosmic violet base + electric cyan, hot magenta & lime fangs
                paint.isAntiAlias = true
                canvas.drawColor(Color.rgb(24, 14, 52))
                paint.style = Paint.Style.FILL
                // Electric cyan claw sweep
                paint.color = Color.rgb(0, 228, 255)
                canvas.drawPath(android.graphics.Path().apply {
                    moveTo(0f, 34f * s); lineTo(154f * s, 12f * s); lineTo(232f * s, 94f * s); lineTo(76f * s, 128f * s); close()
                }, paint)
                // Hot magenta beast jaw & spikes
                paint.color = Color.rgb(255, 26, 138)
                canvas.drawPath(android.graphics.Path().apply {
                    moveTo(16f * s, 148f * s); lineTo(138f * s, 82f * s); lineTo(256f * s, 174f * s); lineTo(126f * s, 242f * s); close()
                }, paint)
                // Toxic lime fangs & slash marks
                paint.color = Color.rgb(172, 255, 24)
                canvas.drawPath(android.graphics.Path().apply {
                    moveTo(42f * s, 72f * s); lineTo(92f * s, 44f * s); lineTo(74f * s, 112f * s); close()
                }, paint)
                canvas.drawPath(android.graphics.Path().apply {
                    moveTo(168f * s, 152f * s); lineTo(238f * s, 108f * s); lineTo(212f * s, 198f * s); close()
                }, paint)
                // Bright yellow accent core
                paint.color = Color.rgb(255, 214, 10)
                canvas.drawCircle(128f * s, 128f * s, 26f * s, paint)
                paint.color = Color.rgb(255, 255, 255)
                paint.strokeWidth = 4f * s
                canvas.drawLine(0f, 210f * s, 256f * s, 32f * s, paint)
            }

            TextureType.SKIN_PRINTSTREAM -> {
                // Clean pearlescent white + rainbow iridescent glaze stripe + crisp black geometric XX stripes
                paint.isAntiAlias = true
                canvas.drawColor(Color.rgb(242, 245, 252))
                paint.style = Paint.Style.FILL
                // Subtle iridescent pearl-cyan & lilac diagonal bands
                paint.color = Color.argb(95, 138, 224, 255)
                canvas.drawPath(android.graphics.Path().apply {
                    moveTo(0f, 64f * s); lineTo(256f * s, 0f); lineTo(256f * s, 78f * s); lineTo(0f, 142f * s); close()
                }, paint)
                paint.color = Color.argb(85, 232, 164, 255)
                canvas.drawPath(android.graphics.Path().apply {
                    moveTo(0f, 150f * s); lineTo(256f * s, 90f * s); lineTo(256f * s, 168f * s); lineTo(0f, 226f * s); close()
                }, paint)
                // Matte jet-black tactical borders & diagonal stripes
                paint.color = Color.rgb(18, 20, 26)
                canvas.drawRect(0f, 0f, size.toFloat(), 28f * s, paint)
                canvas.drawRect(0f, size - 32f * s, size.toFloat(), size.toFloat(), paint)
                paint.strokeWidth = 9f * s
                // Iconic XX emblems
                val cx1 = 68f * s; val cy1 = 128f * s; val r = 24f * s
                canvas.drawLine(cx1 - r, cy1 - r, cx1 + r, cy1 + r, paint)
                canvas.drawLine(cx1 + r, cy1 - r, cx1 - r, cy1 + r, paint)
                val cx2 = 178f * s; val cy2 = 128f * s
                canvas.drawLine(cx2 - r, cy2 - r, cx2 + r, cy2 + r, paint)
                canvas.drawLine(cx2 + r, cy2 - r, cx2 - r, cy2 + r, paint)
            }

            TextureType.SKIN_TRICOLOR -> {
                // Iconic VNZL Tricolor: rich yellow-gold, royal blue, crimson red + gleaming white stars
                paint.isAntiAlias = true
                paint.style = Paint.Style.FILL
                val third = size / 3f
                paint.color = Color.rgb(250, 204, 21)
                canvas.drawRect(0f, 0f, size.toFloat(), third, paint)
                paint.color = Color.rgb(22, 74, 216)
                canvas.drawRect(0f, third, size.toFloat(), third * 2f, paint)
                paint.color = Color.rgb(220, 30, 38)
                canvas.drawRect(0f, third * 2f, size.toFloat(), size.toFloat(), paint)
                // Diagonal sheen stripes + crisp white arc of stars across the blue band
                paint.color = Color.rgb(255, 255, 255)
                for (i in 0 until 7) {
                    val sx = (36f + i * 30f) * s
                    val arc = kotlin.math.sin((i / 6.0) * kotlin.math.PI).toFloat() * 16f * s
                    canvas.drawCircle(sx, third * 1.62f - arc, 7f * s, paint)
                }
            }

            TextureType.SKIN_EVO_MAMBO -> {
                // Matikanetannhauser Mambo Limited Evo: cream white + royal purple racing stripes + gold stars/horseshoes
                paint.isAntiAlias = true
                canvas.drawColor(Color.rgb(252, 246, 236))
                paint.style = Paint.Style.FILL
                paint.color = Color.rgb(108, 44, 216)
                canvas.drawPath(android.graphics.Path().apply {
                    moveTo(0f, 0f); lineTo(120f * s, 0f); lineTo(40f * s, 256f * s); lineTo(0f, 256f * s); close()
                }, paint)
                paint.color = Color.rgb(236, 36, 98)
                canvas.drawPath(android.graphics.Path().apply {
                    moveTo(160f * s, 0f); lineTo(256f * s, 0f); lineTo(256f * s, 118f * s); lineTo(116f * s, 256f * s); close()
                }, paint)
                paint.color = Color.rgb(250, 204, 21)
                paint.strokeWidth = 9f * s
                canvas.drawLine(0f, 188f * s, 256f * s, 44f * s, paint)
                canvas.drawCircle(142f * s, 118f * s, 24f * s, paint)
                paint.color = Color.rgb(255, 255, 255)
                canvas.drawCircle(142f * s, 118f * s, 11f * s, paint)
            }

            TextureType.SKIN_EVO_GOLD -> {
                // Dark carbon obsidian + glowing gold & magma Evo energy circuits
                paint.isAntiAlias = true
                canvas.drawColor(Color.rgb(24, 28, 38))
                paint.style = Paint.Style.FILL
                paint.color = Color.rgb(48, 56, 74)
                canvas.drawPath(android.graphics.Path().apply {
                    moveTo(0f, 64f * s); lineTo(148f * s, 0f); lineTo(256f * s, 108f * s); lineTo(104f * s, 256f * s); close()
                }, paint)
                paint.color = Color.rgb(255, 196, 36)
                paint.strokeWidth = 8f * s
                canvas.drawLine(0f, 44f * s, 134f * s, 44f * s, paint)
                canvas.drawLine(134f * s, 44f * s, 188f * s, 148f * s, paint)
                canvas.drawLine(188f * s, 148f * s, 256f * s, 148f * s, paint)
                paint.color = Color.rgb(255, 92, 24)
                paint.strokeWidth = 5f * s
                canvas.drawLine(0f, 198f * s, 256f * s, 72f * s, paint)
                canvas.drawCircle(128f * s, 128f * s, 20f * s, paint)
            }

            TextureType.CHAR_TACTICAL_SUIT -> {
                // GMod / HL2 Rebel & Combine ripstop fabric + tactical seam stitching
                val pixels = IntArray(size * size)
                for (y in 0 until size) {
                    for (x in 0 until size) {
                        val grid = if (x % 8 == 0 || y % 8 == 0) -14 else 4
                        val noise = rng.nextInt(-7, 8)
                        val v = (212 + grid + noise).coerceIn(155, 250)
                        pixels[y * size + x] = Color.rgb(v, v, v)
                    }
                }
                bmp.setPixels(pixels, 0, size, 0, 0, size, size)
                paint.style = Paint.Style.STROKE
                paint.color = Color.argb(95, 50, 56, 64)
                paint.strokeWidth = 3f * s
                canvas.drawRect(8f * s, 8f * s, size - 8f * s, size - 8f * s, paint)
                canvas.drawLine(0f, size * 0.52f, size.toFloat(), size * 0.52f, paint)
            }

            TextureType.CHAR_ARMOR_PLATE -> {
                // Combine / Saiyan / Kevlar beveled armor plate texture
                canvas.drawColor(Color.rgb(218, 222, 228))
                paint.style = Paint.Style.STROKE
                paint.color = Color.rgb(130, 136, 146)
                paint.strokeWidth = 5f * s
                canvas.drawRect(6f * s, 6f * s, size - 6f * s, size - 6f * s, paint)
                paint.color = Color.rgb(245, 248, 252)
                paint.strokeWidth = 2f * s
                canvas.drawRect(12f * s, 12f * s, size - 12f * s, size - 12f * s, paint)
                applyFastPixelGrain(bmp, rng, 8)
            }
        }
        return bmp
    }

    private fun drawSourceCorrugatedContainer(
        canvas: Canvas,
        size: Int,
        s: Float,
        lightColor: Int,
        darkColor: Int
    ) {
        canvas.drawColor(lightColor)
        val paint = Paint()
        val ribs = 16
        val ribW = size.toFloat() / ribs
        for (i in 0 until ribs) {
            if (i % 2 == 0) {
                paint.color = darkColor
                canvas.drawRect(i * ribW, 0f, (i + 1) * ribW, size.toFloat(), paint)
            }
        }
        // Heavy steel top & bottom container rails + Source stencil stripe
        paint.color = Color.argb(120, 14, 18, 24)
        canvas.drawRect(0f, 0f, size.toFloat(), 16f * s, paint)
        canvas.drawRect(0f, size - 16f * s, size.toFloat(), size.toFloat(), paint)
        paint.color = Color.argb(135, 235, 238, 242)
        canvas.drawRect(18f * s, 26f * s, 72f * s, 36f * s, paint)
    }

    private fun applyFastPixelGrain(bmp: Bitmap, rng: Random, amplitude: Int) {
        val w = bmp.width
        val h = bmp.height
        val pixels = IntArray(w * h)
        bmp.getPixels(pixels, 0, w, 0, 0, w, h)
        for (i in pixels.indices) {
            val c = pixels[i]
            val delta = rng.nextInt(-amplitude, amplitude + 1)
            val r = (((c shr 16) and 0xFF) + delta).coerceIn(0, 255)
            val g = (((c shr 8) and 0xFF) + delta).coerceIn(0, 255)
            val b = ((c and 0xFF) + delta).coerceIn(0, 255)
            pixels[i] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }
        bmp.setPixels(pixels, 0, w, 0, 0, w, h)
    }
}
