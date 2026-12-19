package com.lizongying.mytv

import android.content.Context
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.net.HttpURLConnection
import java.net.URL

/**
 * Runtime source catalog. The compiled list remains the last-resort fallback so
 * a failed refresh never removes a playable route from the device.
 */
internal object SourceCatalog {
    const val CATALOG_URL = "https://raw.githubusercontent.com/ZhengYitong2333/GQTV/main/source-catalog.json"
    private const val CURRENT_CATALOG_VERSION = 3
    private const val PREFS = "gqtv_source_catalog"
    private const val JSON_KEY = "json"
    private const val UPDATED_KEY = "updated_at"
    private const val MAX_BYTES = 512 * 1024
    private val gson = Gson()

    @Volatile private var remote: Map<String, List<String>> = emptyMap()
    @Volatile internal var lastUpdatedAt: String? = null
        private set

    fun lookup(alias: String, fallback: List<String>?): List<String>? = remote[alias] ?: fallback

    fun load(context: Context) {
        val preferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val json = preferences.getString(JSON_KEY, null) ?: return
        val parsed = parse(json) ?: return
        if (parsed.version >= CURRENT_CATALOG_VERSION) {
            remote = parsed.channels
            lastUpdatedAt = preferences.getString(UPDATED_KEY, parsed.updatedAt)
        }
    }

    fun refresh(context: Context): RefreshResult {
        val connection = (URL(CATALOG_URL).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8_000
            readTimeout = 8_000
            requestMethod = "GET"
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Cache-Control", "no-cache")
        }
        return try {
            if (connection.responseCode !in 200..299) {
                RefreshResult.Failure("HTTP ${connection.responseCode}")
            } else {
                val text = connection.inputStream.bufferedReader().use { reader ->
                    val builder = StringBuilder()
                    val buffer = CharArray(4096)
                    var total = 0
                    while (true) {
                        val count = reader.read(buffer)
                        if (count < 0) break
                        total += count
                        if (total > MAX_BYTES) error("source catalog too large")
                        builder.append(buffer, 0, count)
                    }
                    builder.toString()
                }
                val parsed = parse(text) ?: return RefreshResult.Failure("invalid catalog")
                context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                    .putString(JSON_KEY, text)
                    .putString(UPDATED_KEY, parsed.updatedAt)
                    .apply()
                if (parsed.version < CURRENT_CATALOG_VERSION) {
                    return RefreshResult.Failure("catalog version ${parsed.version} is older than $CURRENT_CATALOG_VERSION")
                }
                remote = parsed.channels
                lastUpdatedAt = parsed.updatedAt
                RefreshResult.Success(parsed.channels.size, parsed.updatedAt)
            }
        } catch (e: Exception) {
            RefreshResult.Failure(e.message ?: e.javaClass.simpleName)
        } finally {
            connection.disconnect()
        }
    }

    /** Kept pure for unit tests and for validating a catalog before persisting it. */
    internal fun parse(json: String): ParsedCatalog? = runCatching {
        val root = JsonParser.parseString(json).asJsonObject
        val channelObject = root.getAsJsonObject("channels") ?: root
        val channels = channelObject.entrySet().associate { (alias, value) ->
            require(alias.isNotBlank())
            val urls = value.asJsonArray.map { it.asString }
                .filter { it.startsWith("http://") || it.startsWith("https://") }
                .distinct()
            require(urls.isNotEmpty())
            alias to urls
        }
        require(channels.isNotEmpty())
        ParsedCatalog(root.get("version")?.asInt ?: 1, channels, root.get("updated_at")?.asString)
    }.getOrNull()

    data class ParsedCatalog(val version: Int, val channels: Map<String, List<String>>, val updatedAt: String?)

    sealed interface RefreshResult {
        data class Success(val channels: Int, val updatedAt: String?) : RefreshResult
        data class Failure(val reason: String) : RefreshResult
    }
}
