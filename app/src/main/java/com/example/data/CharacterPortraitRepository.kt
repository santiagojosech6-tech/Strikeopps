package com.example.data

import android.content.Context
import coil.ImageLoader
import com.example.game.model.CharacterId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

object CharacterPortraitRepository {

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(4, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val req = chain.request().newBuilder()
                    .header("User-Agent", "StrikeOpsAndroid/1.0 (https://aistudio.google.com)")
                    .build()
                chain.proceed(req)
            }
            .build()
    }

    @Volatile
    private var sharedImageLoader: ImageLoader? = null

    fun imageLoader(context: Context): ImageLoader {
        return sharedImageLoader ?: synchronized(this) {
            sharedImageLoader ?: ImageLoader.Builder(context.applicationContext)
                .okHttpClient(client)
                .crossfade(true)
                .build()
                .also { sharedImageLoader = it }
        }
    }

    private val urlCache = ConcurrentHashMap<CharacterId, String>()
    private val fetchMutex = Mutex()

    suspend fun getPortraitUrl(id: CharacterId): String? {
        urlCache[id]?.let { return it }
        return withContext(Dispatchers.IO) {
            fetchMutex.withLock {
                urlCache[id]?.let { return@withContext it }
                val resolved = when (id) {
                    CharacterId.CHAVEZ -> fetchWikiThumbnail("es", "Hugo_Chávez")
                    CharacterId.MADURO -> fetchWikiThumbnail("es", "Nicolás_Maduro")
                    CharacterId.BOLIVAR -> fetchWikiThumbnail("es", "Simón_Bolívar")
                    CharacterId.YULIMAR -> fetchWikiThumbnail("es", "Yulimar_Rojas")
                    CharacterId.GOJO -> fetchJikanPortrait("Satoru Gojo") ?: fetchWikiThumbnail("en", "Satoru_Gojo")
                    CharacterId.SUKUNA -> fetchJikanPortrait("Ryomen Sukuna") ?: fetchWikiThumbnail("en", "Ryomen_Sukuna")
                    CharacterId.GOLD_SHIP -> fetchJikanPortrait("Gold Ship") ?: fetchWikiThumbnail("en", "Gold_Ship")
                    CharacterId.TOKAI_TEIO -> fetchJikanPortrait("Tokai Teio") ?: fetchWikiThumbnail("en", "Tokai_Teio")
                    CharacterId.MAMBO_UMA -> fetchJikanPortrait("Matikanetannhauser") ?: fetchWikiThumbnail("en", "Umamusume:_Pretty_Derby")
                    CharacterId.GOKU -> fetchJikanPortrait("Son Goku") ?: fetchWikiThumbnail("es", "Son_Gokū")
                    CharacterId.VEGETA -> fetchJikanPortrait("Vegeta") ?: fetchWikiThumbnail("es", "Vegeta")
                    CharacterId.NARUTO -> fetchJikanPortrait("Naruto Uzumaki") ?: fetchWikiThumbnail("es", "Naruto_Uzumaki")
                    CharacterId.LUFFY -> fetchJikanPortrait("Monkey D. Luffy") ?: fetchWikiThumbnail("es", "Monkey_D._Luffy")
                    CharacterId.RONALDO -> fetchWikiThumbnail("es", "Cristiano_Ronaldo")
                    CharacterId.MESSI -> fetchWikiThumbnail("es", "Lionel_Messi")
                    CharacterId.GHOST_OPS -> null
                    CharacterId.VIPER_OPS -> null
                    CharacterId.ETHAN_ZERO -> null
                }
                if (!resolved.isNullOrBlank()) {
                    urlCache[id] = resolved
                }
                resolved
            }
        }
    }

    private fun fetchWikiThumbnail(lang: String, pageTitle: String): String? {
        return runCatching {
            val encoded = URLEncoder.encode(pageTitle, "UTF-8").replace("+", "_")
            val url = "https://$lang.wikipedia.org/api/rest_v1/page/summary/$encoded"
            val req = Request.Builder().url(url).get().build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body?.string() ?: return null
                val json = JSONObject(body)
                json.optJSONObject("thumbnail")?.optString("source")?.takeIf { it.startsWith("http") }
            }
        }.getOrNull()
    }

    private fun fetchJikanPortrait(query: String): String? {
        return runCatching {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val url = "https://api.jikan.moe/v4/characters?q=$encoded&limit=1"
            val req = Request.Builder().url(url).get().build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body?.string() ?: return null
                val data = JSONObject(body).optJSONArray("data") ?: return null
                if (data.length() == 0) return null
                val images = data.getJSONObject(0).optJSONObject("images") ?: return null
                images.optJSONObject("jpg")?.optString("image_url")?.takeIf { it.startsWith("http") }
                    ?: images.optJSONObject("webp")?.optString("image_url")?.takeIf { it.startsWith("http") }
            }
        }.getOrNull()
    }
}
