package moe.rukamori.archivetune.watchdogs.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Resolves artist portrait URLs via Deezer's public API and caches responses in SharedPreferences.
 */
class ArtistImageRepository(
    context: Context,
    private val networkFetcher: (suspend (url: String) -> String?)? = null,
) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getCachedArtistImageUrl(artistName: String): String? {
        val key = artistName.trim().lowercase()
        if (key.isBlank()) return null
        val cached = prefs.getString(key, null)
        return if (cached == null || cached == CACHED_NONE) null else cached
    }

    suspend fun getArtistImageUrl(artistName: String): String? = withContext(Dispatchers.IO) {
        val key = artistName.trim().lowercase()
        if (key.isBlank()) return@withContext null

        if (prefs.contains(key)) {
            val cached = prefs.getString(key, null)
            return@withContext if (cached == null || cached == CACHED_NONE) null else cached
        }

        val queryUrl = "$DEEZER_SEARCH_URL${URLEncoder.encode(artistName.trim(), "UTF-8")}&limit=1"
        val responseBody = try {
            if (networkFetcher != null) {
                networkFetcher.invoke(queryUrl)
            } else {
                fetchHttp(queryUrl)
            }
        } catch (_: Exception) {
            return@withContext null
        }

        if (responseBody.isNullOrBlank()) {
            return@withContext null
        }

        val imageUrl = parseArtistImageUrl(responseBody)
        if (imageUrl != null) {
            prefs.edit().putString(key, imageUrl).apply()
        } else {
            prefs.edit().putString(key, CACHED_NONE).apply()
        }
        imageUrl
    }

    private fun parseArtistImageUrl(jsonString: String): String? =
        try {
            val root = JSONObject(jsonString)
            val data = root.optJSONArray("data") ?: return null
            if (data.length() == 0) return null
            val first = data.getJSONObject(0)
            first.optString("picture_big").takeIf { it.isNotBlank() }
                ?: first.optString("picture_medium").takeIf { it.isNotBlank() }
                ?: first.optString("picture").takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }

    private fun fetchHttp(urlString: String): String? {
        val url = URL(urlString)
        val conn = url.openConnection() as? HttpURLConnection ?: return null
        conn.connectTimeout = 3000
        conn.readTimeout = 3000
        conn.requestMethod = "GET"
        conn.setRequestProperty("User-Agent", "MusicOnDemand/1.0")

        return try {
            val code = conn.responseCode
            if (code in 200..299) {
                conn.inputStream.bufferedReader().use(BufferedReader::readText)
            } else {
                null
            }
        } finally {
            conn.disconnect()
        }
    }

    companion object {
        private const val PREFS_NAME = "artist_images_cache"
        private const val CACHED_NONE = "NONE"
        private const val DEEZER_SEARCH_URL = "https://api.deezer.com/search/artist?q="
    }
}
