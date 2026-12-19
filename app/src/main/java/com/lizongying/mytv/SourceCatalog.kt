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
    private val builtInFrameMs: Map<String, Long> = mapOf(
        "http://222.223.41.27:8888/hls/1/index.m3u8" to 3370L,
        "http://221.7.175.154:8445/tsfile/live/1000_1.m3u8?key=txiptv&playlive=1&authid=0" to 700L,
        "http://74.91.26.218:82/live/cctv1hd.m3u8" to 2170L,
        "http://38.75.136.137:98/gslb/dsdqpub/cctv1hd.m3u8?auth=testpub" to 8280L,
        "http://222.223.41.27:8888/hls/2/index.m3u8" to 1850L,
        "http://173.208.212.130:8181/1080p/cctv2.m3u8" to 1970L,
        "http://204.12.221.218:8181/3m1080p/cctv2.m3u8" to 1530L,
        "http://74.91.26.218:82/live/cctv3hd.m3u8" to 7040L,
        "http://38.75.136.137:98/gslb/dsdqpub/cctv3hd.m3u8?auth=testpub" to 1310L,
        "http://222.223.41.27:8888/hls/3/index.m3u8" to 640L,
        "http://38.75.136.137:98/gslb/dsdqpub/cctv4hd.m3u8?auth=testpub" to 1610L,
        "http://222.223.41.27:8888/hls/4/index.m3u8" to 670L,
        "http://222.223.41.27:8888/hls/5/index.m3u8" to 1600L,
        "http://38.75.136.137:98/gslb/dsdqpub/cctv5hd.m3u8?auth=testpub" to 1360L,
        "http://221.7.175.154:8445/tsfile/live/1018_1.m3u8?key=txiptv&playlive=1&authid=0" to 2280L,
        "http://38.75.136.137:98/gslb/dsdqpub/cctv5p.m3u8?auth=testpub" to 1120L,
        "http://183.129.255.66:8480/hls/6/index.m3u8" to 2370L,
        "http://74.91.26.218:82/live/cctv6hd.m3u8" to 1410L,
        "http://222.223.41.27:8888/hls/6/index.m3u8" to 1790L,
        "http://38.75.136.137:98/gslb/dsdqpub/cctv6hd.m3u8?auth=testpub" to 1330L,
        "http://74.91.26.218:82/live/cctv7hd.m3u8" to 1340L,
        "http://38.75.136.137:98/gslb/dsdqpub/cctv7hd.m3u8?auth=testpub" to 1310L,
        "http://222.223.41.27:8888/hls/7/index.m3u8" to 3720L,
        "http://173.208.234.146/live/cctv8.m3u8" to 1510L,
        "http://222.223.41.27:8888/hls/8/index.m3u8" to 640L,
        "http://221.7.175.154:8445/tsfile/live/1007_1.m3u8?key=txiptv&playlive=1&authid=0" to 730L,
        "http://222.223.41.27:8888/hls/9/index.m3u8" to 880L,
        "http://38.75.136.137:98/gslb/dsdqpub/cctv9hd.m3u8?auth=testpub" to 1140L,
        "http://38.75.136.137:98/gslb/dsdqpub/cctv10hd.m3u8?auth=testpub" to 4210L,
        "http://74.91.26.218:82/live/cctv10hd.m3u8" to 1370L,
        "http://222.223.41.27:8888/hls/10/index.m3u8" to 590L,
        "http://38.75.136.137:98/gslb/dsdqpub/cctv11hd.m3u8?auth=testpub" to 2240L,
        "http://74.91.26.218:82/live/cctv11hd.m3u8" to 1540L,
        "http://222.223.41.27:8888/hls/11/index.m3u8" to 590L,
        "http://221.7.175.154:8445/tsfile/live/1010_1.m3u8?key=txiptv&playlive=1&authid=0" to 920L,
        "http://38.75.136.137:98/gslb/dsdqpub/cctv12hd.m3u8?auth=testpub" to 2250L,
        "http://74.91.26.218:82/live/cctv12hd.m3u8" to 2010L,
        "http://222.223.41.27:8888/hls/12/index.m3u8" to 1090L,
        "http://38.75.136.137:98/gslb/dsdqpub/cctv13hd.m3u8?auth=testpub" to 1970L,
        "http://74.91.26.218:82/live/cctv13hd.m3u8" to 2080L,
        "http://222.223.41.27:8888/hls/13/index.m3u8" to 3640L,
        "http://74.91.26.218:82/live/cctv14hd.m3u8" to 2530L,
        "http://222.223.41.27:8888/hls/14/index.m3u8" to 4440L,
        "http://74.91.26.218:82/live/cctv15hd.m3u8" to 1530L,
        "http://222.223.41.27:8888/hls/15/index.m3u8" to 1470L,
        "http://112.27.5.218:9901/tsfile/live/faacts/1001_1.m3u8?key=txiptv&playlive=1&authid=0" to 2820L,
        "http://38.75.136.137:98/gslb/dsdqpub/cctv16hd.m3u8?auth=testpub" to 3350L,
        "http://183.129.255.66:8480/hls/17/index.m3u8" to 11760L,
        "http://221.7.175.154:8445/tsfile/live/1009_1.m3u8?key=txiptv&playlive=1&authid=0" to 1830L,
        "http://218.104.239.114:9901/tsfile/live/0019_2.m3u8?key=txiptv&playlive=1&authid=0" to 710L,
        "http://38.75.136.137:98/gslb/dsdqpub/cctv17hd.m3u8?auth=testpub" to 2790L,
        "http://183.129.255.66:8480/hls/18/index.m3u8" to 4710L,
        "http://38.75.136.137:98/gslb/dsdqpub/cctv4k.m3u8?auth=testpub" to 1610L,
        "http://38.75.136.137:98/gslb/dsdqpub/cctv8k.m3u8?auth=testpub" to 1480L,
        "http://38.75.136.137:98/gslb/dsdqpub/fyjc.m3u8?auth=testpub" to 8770L,
        "http://204.12.221.218:8181/3m1080p/dyjc.m3u8" to 2370L,
        "http://38.75.136.137:98/gslb/dsdqpub/dyjc.m3u8?auth=testpub" to 1840L,
        "http://38.75.136.137:98/gslb/dsdqpub/sjdl.m3u8?auth=testpub" to 3810L,
        "http://38.75.136.137:98/gslb/dsdqpub/gfjs.m3u8?auth=testpub" to 2910L,
        "http://38.75.136.137:98/gslb/dsdqpub/fyzq.m3u8?auth=testpub" to 3810L,
        "http://204.12.221.218:8181/3m1080p/gefwq.m3u8" to 2430L,
        "http://38.75.136.137:98/gslb/dsdqpub/gefwq.m3u8?auth=testpub" to 2960L,
        "http://38.75.136.137:98/gslb/dsdqpub/nxss.m3u8?auth=testpub" to 4110L,
        "http://38.75.136.137:98/gslb/dsdqpub/ysjp.m3u8?auth=testpub" to 2170L,
        "http://38.75.136.137:98/gslb/dsdqpub/dszn.m3u8?auth=testpub" to 5030L,
        "http://38.75.136.137:98/gslb/dsdqpub/wsjk.m3u8?auth=testpub" to 4520L,
    )

    fun measuredFrameMs(url: String): Long? = builtInFrameMs[url]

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
