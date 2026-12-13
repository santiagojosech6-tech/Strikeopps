package com.example.game.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.example.R
import com.example.game.model.WeaponId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

class SoundEngine(context: Context) {
    private val appContext = context.applicationContext
    private val soundPool: SoundPool
    @Volatile
    private var loaded = false
    @Volatile
    private var released = false
    @Volatile
    var volume: Float = 0.85f

    private var rifleId = 0
    private var smgId = 0
    private var sniperId = 0
    private var shotgunId = 0
    private var pistolId = 0
    private var suppressedId = 0
    private var knifeId = 0
    private var reloadId = 0
    private var hitmarkerId = 0
    private var headshotId = 0
    private var explosionId = 0
    private var uavId = 0
    private var powerPickupId = 0
    private var powerCastId = 0
    private var introStingId = 0
    private var mamboId = 0
    private var armorBreakId = 0
    private var slideId = 0

    init {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        soundPool = SoundPool.Builder()
            .setMaxStreams(12)
            .setAudioAttributes(attrs)
            .build()

        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                if (released) return@launch
                mamboId = soundPool.load(appContext, R.raw.sfx_mambo, 1)
                rifleId = loadGeneratedWav("sfx_rifle.wav", generateShot(0.16f, 135f, 0.9f, 22f))
                smgId = loadGeneratedWav("sfx_smg.wav", generateShot(0.10f, 210f, 0.7f, 32f))
                sniperId = loadGeneratedWav("sfx_sniper.wav", generateShot(0.34f, 82f, 1.0f, 11f))
                shotgunId = loadGeneratedWav("sfx_shotgun.wav", generateShot(0.24f, 95f, 1.0f, 15f))
                pistolId = loadGeneratedWav("sfx_pistol.wav", generateShot(0.13f, 185f, 0.8f, 26f))
                suppressedId = loadGeneratedWav("sfx_suppressed.wav", generateShot(0.08f, 310f, 0.35f, 44f))
                knifeId = loadGeneratedWav("sfx_knife.wav", generateSlash())
                reloadId = loadGeneratedWav("sfx_reload.wav", generateReloadClick())
                hitmarkerId = loadGeneratedWav("sfx_hit.wav", generateHitTick())
                headshotId = loadGeneratedWav("sfx_headshot.wav", generateHeadshotDink())
                explosionId = loadGeneratedWav("sfx_explosion.wav", generateExplosion())
                uavId = loadGeneratedWav("sfx_uav.wav", generateUavBeep())
                powerPickupId = loadGeneratedWav("sfx_power_pickup.wav", generatePowerPickup())
                powerCastId = loadGeneratedWav("sfx_power_cast.wav", generatePowerCast())
                introStingId = loadGeneratedWav("sfx_intro_sting.wav", generateIntroSting())
                armorBreakId = loadGeneratedWav("sfx_armor_break.wav", generateArmorBreak())
                slideId = loadGeneratedWav("sfx_slide.wav", generateSlideWhoosh())
                loaded = true
            }
        }
    }

    fun playWeaponFire(weaponId: WeaponId) {
        if (!loaded || released || volume <= 0.01f) return
        if (weaponId == WeaponId.EVO_MAMBO) {
            if (mamboId != 0) {
                val mamboPitch = 0.96f + Random.nextFloat() * 0.08f
                soundPool.play(mamboId, volume, volume, 2, 0, mamboPitch)
            }
            if (smgId != 0) {
                soundPool.play(smgId, volume * 0.16f, volume * 0.16f, 1, 0, 1.24f)
            }
            return
        }
        val id = when (weaponId) {
            WeaponId.AK47, WeaponId.M4A1, WeaponId.FAMAS, WeaponId.SCAR_L, WeaponId.M249, WeaponId.EVO_DRACO_FLAME -> rifleId
            WeaponId.MP5, WeaponId.P90, WeaponId.CZ75, WeaponId.EVO_VOID_PULSE -> smgId
            WeaponId.AWP, WeaponId.BARRETT50 -> sniperId
            WeaponId.SPAS12 -> shotgunId
            WeaponId.USPS -> suppressedId
            WeaponId.DEAGLE, WeaponId.GLOCK, WeaponId.PYTHON,
            WeaponId.M9_BERETTA, WeaponId.FIVE_SEVEN, WeaponId.P250, WeaponId.TEC9, WeaponId.EVO_DEAGLE_OMEGA -> pistolId
            WeaponId.KNIFE, WeaponId.KARAMBIT, WeaponId.BUTTERFLY, WeaponId.HUNTSMAN, WeaponId.KATANA, WeaponId.EVO_SCYTHE_UMBRA -> knifeId
            WeaponId.EVO_MAMBO -> mamboId
        }
        val pitch = when (weaponId) {
            WeaponId.AK47, WeaponId.M249 -> 0.92f
            WeaponId.M4A1, WeaponId.FAMAS -> 1.08f
            WeaponId.SCAR_L -> 0.97f
            WeaponId.P90, WeaponId.CZ75 -> 1.15f
            WeaponId.BARRETT50 -> 0.78f
            WeaponId.DEAGLE, WeaponId.PYTHON -> 0.85f
            WeaponId.GLOCK, WeaponId.TEC9 -> 1.12f
            WeaponId.M9_BERETTA, WeaponId.FIVE_SEVEN -> 1.04f
            WeaponId.P250 -> 0.95f
            WeaponId.KARAMBIT, WeaponId.BUTTERFLY -> 1.18f
            WeaponId.KATANA -> 0.88f
            WeaponId.EVO_DRACO_FLAME -> 0.86f
            WeaponId.EVO_VOID_PULSE -> 1.22f
            WeaponId.EVO_DEAGLE_OMEGA -> 0.79f
            WeaponId.EVO_SCYTHE_UMBRA -> 1.24f
            else -> 1.0f
        }
        if (id != 0) soundPool.play(id, volume, volume, 1, 0, pitch)
    }

    fun playWeaponPreview(weaponId: WeaponId) {
        if (released || volume <= 0.01f) return
        if (weaponId == WeaponId.EVO_MAMBO && mamboId != 0) {
            soundPool.play(mamboId, volume, volume, 2, 0, 1.0f)
        } else {
            playWeaponFire(weaponId)
        }
    }

    fun playReload() {
        if (loaded && !released && volume > 0.01f && reloadId != 0) {
            soundPool.play(reloadId, volume * 0.7f, volume * 0.7f, 1, 0, 1.0f)
        }
    }

    fun playHitmarker(isHeadshot: Boolean) {
        if (!loaded || released || volume <= 0.01f) return
        val id = if (isHeadshot) headshotId else hitmarkerId
        if (id != 0) soundPool.play(id, volume * 0.95f, volume * 0.95f, 2, 0, 1.0f)
    }

    fun playExplosion() {
        if (loaded && !released && volume > 0.01f && explosionId != 0) {
            soundPool.play(explosionId, volume, volume, 2, 0, 1.0f)
        }
    }

    fun playUav() {
        if (loaded && !released && volume > 0.01f && uavId != 0) {
            soundPool.play(uavId, volume * 0.8f, volume * 0.8f, 1, 0, 1.0f)
        }
    }

    fun playPowerPickup() {
        if (loaded && !released && volume > 0.01f && powerPickupId != 0) {
            soundPool.play(powerPickupId, volume * 0.9f, volume * 0.9f, 2, 0, 1.0f)
        }
    }

    fun playPowerCast() {
        if (loaded && !released && volume > 0.01f && powerCastId != 0) {
            soundPool.play(powerCastId, volume, volume, 2, 0, 1.0f)
        }
    }

    fun playIntroSting() {
        if (loaded && !released && volume > 0.01f && introStingId != 0) {
            soundPool.play(introStingId, volume * 0.85f, volume * 0.85f, 2, 0, 1.0f)
        }
    }

    fun playArmorBreak() {
        if (loaded && !released && volume > 0.01f && armorBreakId != 0) {
            soundPool.play(armorBreakId, volume, volume, 2, 0, 1.0f)
        }
    }

    fun playSlide() {
        if (loaded && !released && volume > 0.01f && slideId != 0) {
            soundPool.play(slideId, volume * 0.78f, volume * 0.78f, 1, 0, 1.0f)
        }
    }

    fun release() {
        released = true
        soundPool.release()
    }

    private fun loadGeneratedWav(fileName: String, samples: ShortArray): Int {
        val file = File(appContext.cacheDir, fileName)
        FileOutputStream(file).use { out ->
            out.write(encodeWav(samples, SAMPLE_RATE))
        }
        return soundPool.load(file.absolutePath, 1)
    }

    private fun generateShot(durationSec: Float, baseFreq: Float, punch: Float, decay: Float): ShortArray {
        val count = (SAMPLE_RATE * durationSec).toInt()
        val out = ShortArray(count)
        val rng = Random(baseFreq.toInt())
        for (i in 0 until count) {
            val t = i.toFloat() / SAMPLE_RATE
            val env = exp(-t * decay)
            val noise = (rng.nextFloat() * 2f - 1f) * env
            val thump = sin(2.0 * PI * baseFreq * exp(-t * 14f) * t).toFloat() * exp(-t * decay * 0.85f)
            val sample = ((noise * 0.72f + thump * punch * 0.65f) * 0.85f).coerceIn(-1f, 1f)
            out[i] = (sample * 32767f).toInt().toShort()
        }
        return out
    }

    private fun generateSlash(): ShortArray {
        val count = (SAMPLE_RATE * 0.12f).toInt()
        val out = ShortArray(count)
        val rng = Random(42)
        for (i in 0 until count) {
            val t = i.toFloat() / SAMPLE_RATE
            val env = sin(PI * (t / 0.12f)).toFloat()
            val hiss = (rng.nextFloat() * 2f - 1f) * 0.5f * env
            val blade = sin(2.0 * PI * (900f + t * 2600f) * t).toFloat() * 0.2f * env
            out[i] = ((hiss + blade).coerceIn(-1f, 1f) * 32767f).toInt().toShort()
        }
        return out
    }

    private fun generateReloadClick(): ShortArray {
        val count = (SAMPLE_RATE * 0.14f).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toFloat() / SAMPLE_RATE
            val click1 = exp(-t * 95f) * sin(2.0 * PI * 1400f * t).toFloat()
            val click2 = if (t > 0.06f) exp(-(t - 0.06f) * 85f) * sin(2.0 * PI * 2100f * t).toFloat() else 0f
            out[i] = (((click1 + click2) * 0.5f).coerceIn(-1f, 1f) * 32767f).toInt().toShort()
        }
        return out
    }

    private fun generateHitTick(): ShortArray {
        val count = (SAMPLE_RATE * 0.055f).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toFloat() / SAMPLE_RATE
            val env = exp(-t * 85f)
            val tone = sin(2.0 * PI * 1650f * t).toFloat() * env
            out[i] = ((tone * 0.65f).coerceIn(-1f, 1f) * 32767f).toInt().toShort()
        }
        return out
    }

    private fun generateHeadshotDink(): ShortArray {
        val count = (SAMPLE_RATE * 0.15f).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toFloat() / SAMPLE_RATE
            val env = exp(-t * 28f)
            val s1 = sin(2.0 * PI * 2450f * t).toFloat()
            val s2 = sin(2.0 * PI * 3680f * t).toFloat() * 0.6f
            out[i] = (((s1 + s2) * 0.45f * env).coerceIn(-1f, 1f) * 32767f).toInt().toShort()
        }
        return out
    }

    private fun generateExplosion(): ShortArray {
        val count = (SAMPLE_RATE * 0.55f).toInt()
        val out = ShortArray(count)
        val rng = Random(99)
        for (i in 0 until count) {
            val t = i.toFloat() / SAMPLE_RATE
            val env = exp(-t * 5.8f)
            val noise = (rng.nextFloat() * 2f - 1f) * env
            val sub = sin(2.0 * PI * (55f * exp(-t * 3f)) * t).toFloat() * exp(-t * 4.5f)
            out[i] = (((noise * 0.65f + sub * 0.65f) * 0.9f).coerceIn(-1f, 1f) * 32767f).toInt().toShort()
        }
        return out
    }

    private fun generateUavBeep(): ShortArray {
        val count = (SAMPLE_RATE * 0.22f).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toFloat() / SAMPLE_RATE
            val env = exp(-t * 12f)
            val tone = sin(2.0 * PI * 1240f * t).toFloat() * env
            out[i] = ((tone * 0.5f).coerceIn(-1f, 1f) * 32767f).toInt().toShort()
        }
        return out
    }

    private fun generatePowerPickup(): ShortArray {
        val count = (SAMPLE_RATE * 0.28f).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toFloat() / SAMPLE_RATE
            val env = exp(-t * 8f)
            val freq = 580f + t * 1850f
            val tone = sin(2.0 * PI * freq * t).toFloat() * 0.55f + sin(2.0 * PI * freq * 1.5f * t).toFloat() * 0.3f
            out[i] = ((tone * env).coerceIn(-1f, 1f) * 32767f).toInt().toShort()
        }
        return out
    }

    private fun generatePowerCast(): ShortArray {
        val count = (SAMPLE_RATE * 0.45f).toInt()
        val out = ShortArray(count)
        val rng = Random(777)
        for (i in 0 until count) {
            val t = i.toFloat() / SAMPLE_RATE
            val env = exp(-t * 5.2f)
            val sweep = sin(2.0 * PI * (240f + 920f * exp(-t * 4f)) * t).toFloat()
            val aura = (rng.nextFloat() * 2f - 1f) * 0.38f
            out[i] = (((sweep * 0.62f + aura) * env).coerceIn(-1f, 1f) * 32767f).toInt().toShort()
        }
        return out
    }

    private fun generateIntroSting(): ShortArray {
        val count = (SAMPLE_RATE * 0.72f).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toFloat() / SAMPLE_RATE
            val env = exp(-t * 3.1f) * (t * 8f).coerceAtMost(1f)
            val bass = sin(2.0 * PI * 98f * t).toFloat() * 0.45f
            val fifth = sin(2.0 * PI * 147f * t).toFloat() * 0.30f
            val shimmer = sin(2.0 * PI * (440f + t * 220f) * t).toFloat() * 0.25f * exp(-t * 4f)
            out[i] = (((bass + fifth + shimmer) * env).coerceIn(-1f, 1f) * 32767f).toInt().toShort()
        }
        return out
    }

    private fun generateArmorBreak(): ShortArray {
        val count = (SAMPLE_RATE * 0.22f).toInt()
        val out = ShortArray(count)
        val rng = Random(314)
        for (i in 0 until count) {
            val t = i.toFloat() / SAMPLE_RATE
            val env = exp(-t * 14f)
            val shatter = (rng.nextFloat() * 2f - 1f) * 0.45f * env
            val crack = sin(2.0 * PI * (1850f - t * 3200f) * t).toFloat() * 0.50f * env
            out[i] = ((shatter + crack).coerceIn(-1f, 1f) * 32767f).toInt().toShort()
        }
        return out
    }

    private fun generateSlideWhoosh(): ShortArray {
        val count = (SAMPLE_RATE * 0.28f).toInt()
        val out = ShortArray(count)
        val rng = Random(515)
        for (i in 0 until count) {
            val t = i.toFloat() / SAMPLE_RATE
            val env = sin(PI * (t / 0.28f)).toFloat()
            val wind = (rng.nextFloat() * 2f - 1f) * 0.42f * env
            val swoop = sin(2.0 * PI * (380f - t * 700f) * t).toFloat() * 0.28f * env
            out[i] = ((wind + swoop).coerceIn(-1f, 1f) * 32767f).toInt().toShort()
        }
        return out
    }

    private fun encodeWav(samples: ShortArray, sampleRate: Int): ByteArray {
        val byteDataLen = samples.size * 2
        val totalDataLen = byteDataLen + 36
        val bos = ByteArrayOutputStream(44 + byteDataLen)
        fun writeString(s: String) = bos.write(s.toByteArray(Charsets.US_ASCII))
        fun writeInt(v: Int) {
            bos.write(v and 0xFF)
            bos.write((v shr 8) and 0xFF)
            bos.write((v shr 16) and 0xFF)
            bos.write((v shr 24) and 0xFF)
        }
        fun writeShort(v: Int) {
            bos.write(v and 0xFF)
            bos.write((v shr 8) and 0xFF)
        }

        writeString("RIFF")
        writeInt(totalDataLen)
        writeString("WAVE")
        writeString("fmt ")
        writeInt(16)
        writeShort(1)
        writeShort(1)
        writeInt(sampleRate)
        writeInt(sampleRate * 2)
        writeShort(2)
        writeShort(16)
        writeString("data")
        writeInt(byteDataLen)
        for (s in samples) writeShort(s.toInt())
        return bos.toByteArray()
    }

    companion object {
        private const val SAMPLE_RATE = 22050
    }
}
