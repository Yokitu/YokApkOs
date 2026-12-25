package com.yokitu.yokapkos.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * 剧情同步：只认 manifest 地址（强制）。
 *
 * manifest.json 支持两种写法：
 *   ["01_a.json", "02_b.json"]
 *   { "files": ["01_a.json"], "characters": [ { "id": "yocitu", "name": "Yocitu", ... } ] }
 *
 * 文件按 manifest 所在目录下载，拉不下来就换一行建镜像 / CDN 再试。
 */
class StorySyncer {

    data class Result(
        val files: List<Pair<String, String>>,
        val source: String,
        val characters: List<CharacterDef> = emptyList(),
    )

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .retryOnConnectionFailure(false)
        .build()

    suspend fun syncManifest(rawUrl: String): Result = withContext(Dispatchers.IO) {
        val manifestUrl = normalize(rawUrl)
        if (manifestUrl.isBlank()) error("先填 manifest 地址（例如 .../manifest.json）")

        val body = tryGet(manifestUrl)
            ?: error("拉不到 manifest：$manifestUrl，检查地址能不能在浏览器里打开")
        val root = runCatching { json.parseToJsonElement(body) }.getOrNull()
            ?: error("manifest 不是合法 JSON")

        val names = LinkedHashSet<String>()
        var chars: List<CharacterDef> = emptyList()

        when (root) {
            is JsonArray -> root.forEach { item ->
                val name = runCatching { item.jsonPrimitive.contentOrNull }.getOrNull().orEmpty().trim()
                if (isStoryName(name)) names.add(name)
            }

            is JsonObject -> {
                (root["files"] as? JsonArray)?.forEach { item ->
                    val name = runCatching { item.jsonPrimitive.contentOrNull }.getOrNull().orEmpty().trim()
                    if (isStoryName(name)) names.add(name)
                }
                (root["characters"] as? JsonArray)?.let { arr ->
                    chars = runCatching {
                        json.decodeFromJsonElement(ListSerializer(CharacterDef.serializer()), arr)
                    }.getOrDefault(emptyList())
                }
            }

            else -> error("manifest 内容看不懂，应该是数组或带 files 的对象")
        }

        if (names.isEmpty()) error("manifest 里没有剧情文件（要 .json，且不是 manifest.json 本身）")

        val base = manifestUrl.substringBeforeLast('/', "")
        val files = mutableListOf<Pair<String, String>>()
        val failed = mutableListOf<String>()

        for (name in names.sorted()) {
            var content: String? = null
            for (url in candidateUrls(base, name)) {
                val text = tryGet(url) ?: continue
                if (looksLikeStory(text)) {
                    content = text
                    break
                }
            }
            if (content != null) files.add(name to content) else failed.add(name)
        }

        if (files.isEmpty()) {
            error("剧情文件一个都没拉到（" + failed.joinToString("、") + "），检查 manifest 旁边的文件能不能直接打开")
        }

        val note = if (failed.isEmpty()) "manifest 直链" else "manifest 直链，跳过 ${failed.size} 个"
        Result(files = files, source = note, characters = chars)
    }

    // ---------- 内部 ----------

    private fun candidateUrls(base: String, name: String): List<String> {
        if (base.isBlank()) return emptyList()
        val escaped = escape(name)
        val direct = "$base/$escaped"
        val list = mutableListOf(direct, "$base/$name")
        // GitHub raw 拉不动时，同一份内容也在 jsDelivr 上
        val marker = "raw.githubusercontent.com/"
        if (base.contains(marker)) {
            val tail = base.substringAfter(marker)
            val parts = tail.split("/")
            if (parts.size >= 3) {
                val owner = parts[0]
                val repo = parts[1]
                val rest = parts.drop(3).joinToString("/")
                val dir = if (rest.isBlank()) "" else "$rest/"
                list.add("https://cdn.jsdelivr.net/gh/$owner/$repo@${parts[2]}/$dir$escaped")
            }
        }
        return list
    }

    private fun tryGet(url: String): String? {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "*/*")
            .header("User-Agent", "YokituOS-Android")
            .build()
        return try {
            client.newCall(request).execute().use { response ->
                if (response.code in 200..299) response.body?.string() else null
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun looksLikeStory(body: String): Boolean {
        val text = body.trimStart()
        if (!text.startsWith("{") && !text.startsWith("[")) return false
        val el = runCatching { json.parseToJsonElement(body) }.getOrNull() ?: return false
        return when (el) {
            is JsonObject -> el.containsKey("nodes") || el.containsKey("start")
            is JsonArray -> (el.firstOrNull() as? JsonObject)
                ?.let { it.containsKey("nodes") || it.containsKey("start") } == true
            else -> false
        }
    }

    private fun isStoryName(name: String): Boolean =
        name.isNotBlank() && name.endsWith(".json", ignoreCase = true) &&
            !name.equals("manifest.json", ignoreCase = true) && !name.contains("://")

    private fun escape(p: String): String = p.split('/').joinToString("/") { it.replace(" ", "%20") }

    private fun normalize(raw: String): String {
        var url = raw.trim()
        if (url.isEmpty()) return ""
        if (!url.startsWith("http://") && !url.startsWith("https://")) url = "https://" + url
        return url
    }
}
