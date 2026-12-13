package com.example.game.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.os.Bundle
import android.speech.tts.TextToSpeech
import com.example.R
import com.example.game.model.AnimePower
import com.example.game.model.CharacterId
import com.example.game.model.CharacterSpec
import com.example.game.model.CharacterVoiceHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.TimeUnit

class VoiceLineManager(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val voiceCacheDir = File(appContext.cacheDir, "voices").apply { mkdirs() }

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .build()

    @Volatile
    private var tts: TextToSpeech? = null
    @Volatile
    private var ttsReady = false
    @Volatile
    private var mediaPlayer: MediaPlayer? = null
    @Volatile
    private var pendingTtsSpeak: Pair<CharacterSpec, Pair<String, Float>>? = null

    init {
        runCatching {
            tts = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    runCatching {
                        val engine = tts ?: return@runCatching
                        val veLocale = Locale.Builder().setLanguage("es").setRegion("VE").build()
                        val esLocale = Locale.Builder().setLanguage("es").setRegion("ES").build()
                        when {
                            engine.isLanguageAvailable(veLocale) >= TextToSpeech.LANG_AVAILABLE -> engine.language = veLocale
                            engine.isLanguageAvailable(esLocale) >= TextToSpeech.LANG_AVAILABLE -> engine.language = esLocale
                            else -> engine.language = Locale.getDefault()
                        }
                        ttsReady = true
                        pendingTtsSpeak?.let { (spec, phraseVol) ->
                            pendingTtsSpeak = null
                            speakViaLocalTts(spec, phraseVol.first, phraseVol.second)
                        }
                    }
                }
            }
        }
    }

    fun speakCharacterLine(character: CharacterSpec, volume: Float) {
        if (volume <= 0.01f) return
        val rawId = rawVoiceForCharacter(character.id)
        val googleLang = CharacterVoiceHelper.googleTtsLang(character)
        val googleText = CharacterVoiceHelper.googleIntroPhrase(character)
        playRealVoiceOrFallback(
            rawResId = rawId,
            character = character,
            googleLang = googleLang,
            googleText = googleText,
            fallbackText = character.voiceLine,
            volume = volume
        )
    }

    fun speakPowerCall(character: CharacterSpec, power: AnimePower, volume: Float) {
        if (volume <= 0.01f) return
        val rawId = rawVoiceForPower(character.id, power)
        val (lang, googleText) = CharacterVoiceHelper.powerCalloutGoogleAudioText(character, power)
        val fallbackSpanish = CharacterVoiceHelper.powerCalloutText(character, power)
        playRealVoiceOrFallback(
            rawResId = rawId,
            character = character,
            googleLang = lang,
            googleText = googleText,
            fallbackText = fallbackSpanish,
            volume = volume
        )
    }

    private fun rawVoiceForCharacter(id: CharacterId): Int = when (id) {
        CharacterId.CHAVEZ -> R.raw.voice_chavez
        CharacterId.MADURO -> R.raw.voice_maduro
        CharacterId.BOLIVAR -> R.raw.voice_bolivar
        CharacterId.YULIMAR -> R.raw.voice_yulimar
        CharacterId.GOJO -> R.raw.voice_gojo
        CharacterId.SUKUNA -> R.raw.voice_sukuna
        CharacterId.GOLD_SHIP -> R.raw.voice_gold_ship
        CharacterId.TOKAI_TEIO -> R.raw.voice_tokai_teio
        CharacterId.MAMBO_UMA -> R.raw.voice_mambo_uma
        CharacterId.GOKU -> R.raw.voice_goku
        CharacterId.VEGETA -> R.raw.voice_vegeta
        CharacterId.NARUTO -> R.raw.voice_naruto
        CharacterId.LUFFY -> R.raw.voice_luffy
        CharacterId.RONALDO -> R.raw.voice_ronaldo
        CharacterId.MESSI -> R.raw.voice_messi
        CharacterId.GHOST_OPS -> R.raw.voice_ghost_ops
        CharacterId.VIPER_OPS -> R.raw.voice_viper_ops
        CharacterId.ETHAN_ZERO -> R.raw.voice_ethan_zero
    }

    private fun rawVoiceForPower(characterId: CharacterId, power: AnimePower): Int = when (power) {
        AnimePower.VACIO_PURPURA -> R.raw.voice_gojo_domain
        AnimePower.SANTUARIO_MALDITO -> if (characterId == CharacterId.SUKUNA) R.raw.voice_sukuna else R.raw.voice_sukuna_fuga
        AnimePower.KAMEHAMEHA -> if (characterId == CharacterId.NARUTO) R.raw.voice_rasengan else R.raw.voice_kamehameha
        AnimePower.SUPER_SAIYAJIN -> if (characterId == CharacterId.LUFFY) R.raw.voice_luffy else R.raw.voice_vegeta
        AnimePower.TURBO_UMAMUSUME -> when (characterId) {
            CharacterId.TOKAI_TEIO -> R.raw.voice_tokai_teio
            CharacterId.MAMBO_UMA -> R.raw.voice_mambo_uma
            else -> R.raw.voice_gold_ship
        }
    }

    private fun playRealVoiceOrFallback(
        rawResId: Int,
        character: CharacterSpec,
        googleLang: String,
        googleText: String,
        fallbackText: String,
        volume: Float
    ) {
        scope.launch {
            if (playRawResourceAudio(rawResId, volume)) {
                return@launch
            }
            val file = fetchOrLoadCachedGoogleVoice(googleLang, googleText)
            if (file != null && file.exists() && file.length() > 512L) {
                val played = playCachedAudioFile(file, character.voicePitch, character.voiceRate, volume)
                if (played) return@launch
            }
            speakViaLocalTts(character, fallbackText, volume)
        }
    }

    private fun playRawResourceAudio(rawResId: Int, volume: Float): Boolean = runCatching {
        stopCurrentMediaPlayer()
        val vol = volume.coerceIn(0.15f, 1.0f)
        val afd = appContext.resources.openRawResourceFd(rawResId) ?: return@runCatching false
        val mp = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .build()
            )
            setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            afd.close()
            prepare()
            setVolume(vol, vol)
            setOnCompletionListener { player ->
                runCatching { player.release() }
                if (mediaPlayer === player) mediaPlayer = null
            }
            start()
        }
        mediaPlayer = mp
        true
    }.getOrDefault(false)

    private fun fetchOrLoadCachedGoogleVoice(lang: String, text: String): File? = runCatching {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$lang|$text".toByteArray())
            .joinToString("") { "%02x".format(it) }
            .take(24)
        val outFile = File(voiceCacheDir, "gvoice_$digest.mp3")
        if (outFile.exists() && outFile.length() > 512L) {
            return@runCatching outFile
        }
        val encoded = URLEncoder.encode(text, "UTF-8")
        val url = "https://translate.googleapis.com/translate_tts?ie=UTF-8&client=tw-ob&tl=$lang&q=$encoded"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/126.0 Mobile Safari/537.36")
            .header("Referer", "https://translate.google.com/")
            .build()
        httpClient.newCall(req).execute().use { resp ->
            val bytes = resp.body?.bytes()
            if (resp.isSuccessful && bytes != null && bytes.size > 512) {
                outFile.writeBytes(bytes)
                return@runCatching outFile
            }
        }
        null
    }.getOrNull()

    private fun playCachedAudioFile(
        file: File,
        pitch: Float,
        rate: Float,
        volume: Float
    ): Boolean = runCatching {
        stopCurrentMediaPlayer()
        val vol = volume.coerceIn(0.15f, 1.0f)
        val mp = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .build()
            )
            setDataSource(file.absolutePath)
            prepare()
            setVolume(vol, vol)
            runCatching {
                playbackParams = PlaybackParams()
                    .setPitch(pitch.coerceIn(0.65f, 1.55f))
                    .setSpeed(rate.coerceIn(0.75f, 1.35f))
            }
            setOnCompletionListener { player ->
                runCatching { player.release() }
                if (mediaPlayer === player) mediaPlayer = null
            }
            start()
        }
        mediaPlayer = mp
        true
    }.getOrDefault(false)

    private fun speakViaLocalTts(character: CharacterSpec, text: String, volume: Float) {
        val engine = tts ?: return
        if (!ttsReady) {
            pendingTtsSpeak = character to (text to volume)
            return
        }
        runCatching {
            engine.setPitch(character.voicePitch)
            engine.setSpeechRate(character.voiceRate)
            val params = Bundle().apply {
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volume.coerceIn(0.15f, 1.0f))
            }
            engine.speak(text, TextToSpeech.QUEUE_FLUSH, params, "voice_${character.id.name}_${System.currentTimeMillis()}")
        }
    }

    private fun stopCurrentMediaPlayer() {
        runCatching {
            mediaPlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        }
        mediaPlayer = null
    }

    fun shutdown() {
        scope.cancel()
        stopCurrentMediaPlayer()
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        ttsReady = false
    }
}
