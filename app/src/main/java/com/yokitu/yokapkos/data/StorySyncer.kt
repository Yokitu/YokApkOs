package com.yokitu.yokapkos.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
 * 剧情同步：把仓库目录下的剧情 JSON 拉到本地。
 *
 * 下载线路按国内网络的可用性排序，逐个尝试，谁先成功用谁：
 * 1. 自建网站（Pages + 自定义域名）直链 —— 最快、不限流
 * 2. GitHub API 给的 download_url
 * 3. jsDelivr CDN（cdn / gcore）
 * 4. raw.githubusercontent.com
 * 5. ghfast.top 反代
 *
 * 文件清单也有兜底：网站目录里的 manifest.json → GitHub API 目录接口 → jsDelivr 清单。
 */
class StorySyncer {

    data class Result(
        val files: List<Pair<String, String>>,
        val source: String,
    )

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .retryOnConnectionFailure(false)
        .build()

    suspend fun sync(
        owner: String,
        repo: String,
        path: String,
        site: String = "",
        branch: String = "main",
    ): Result = withContext(Dispatchers.IO) {
        val o = owner.trim()
        val r = repo.trim()
        if (o.isEmpty() || r.isEmpty()) error("请先填写仓库 owner / repo")

        val dirPath = escape(path.trim().trim('/'))
        val siteBase = siteBaseOf(site)

        val names = LinkedHashSet<String>()
        val downloads = HashMap<String, String>()
        val sources = mutableListOf<String>()

        // 线路 A：网站目录下的 manifest.json
        if (siteBase != null) {
            val url = if (dirPath.isEmpty()) "$siteBase/manifest.json" else "$siteBase/$dirPath/manifest.json"
            val listed = tryGet(url)?.let { parseManifest(it) }.orEmpty()
            if (listed.isNotEmpty()) {
                names.addAll(listed)
                sources.add("网站直链")
            }
        }

        // 线路 B：GitHub API 目录接口
        val apiUrl = if (dirPath.isEmpty()) {
            "https://api.github.com/repos/$o/$r/contents?ref=$branch"
        } else {
            "https://api.github.com/repos/$o/$r/contents/$dirPath?ref=$branch"
        }
        val apiBody = tryGet(apiUrl)
        if (apiBody != null) {
            var added = false
            try {
                val items = when (val el = json.parseToJsonElement(apiBody)) {
                    is JsonArray -> el
                    is JsonObject -> JsonArray(listOf(el))
                    else -> JsonArray(emptyList())
                }
                for (item in items) {
                    val obj = item.jsonObject
                    val name = obj["name"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    val type = obj["type"]?.jsonPrimitive?.contentOrNull
                    if (type == "file" && isStoryName(name)) {
                        names.add(name)
                        obj["download_url"]?.jsonPrimitive?.contentOrNull
                            ?.takeIf { it.isNotBlank() }
                            ?.let { downloads[name] = it }
                        added = true
                    }
                }
            } catch (e: Exception) {
                // 解析失败就当这条线拿不到，继续走下一个
            }
            if (added) sources.add("GitHub API")
        }

        // 线路 C：jsDelivr 的仓库文件清单
        val flatUrl = "https://data.jsdelivr.com/v1/packages/gh/$o/$r@$branch?structure=flat"
        val flatBody = tryGet(flatUrl)
        if (flatBody != null) {
            var added = false
            try {
                val array = json.parseToJsonElement(flatBody).jsonObject["files"] as? JsonArray
                    ?: JsonArray(emptyList())
                val prefix = if (dirPath.isEmpty()) "" else "$dirPath/"
                for (item in array) {
                    val full = item.jsonObject["name"]?.jsonPrimitive?.contentOrNull.orEmpty().trimStart('/')
                    if (full.startsWith(prefix)) {
                        val name = full.removePrefix(prefix)
                        if (!name.contains('/') && isStoryName(name)) {
                            names.add(name)
                            added = true
                        }
                    }
                }
            } catch (e: Exception) {
                // 同上，拿不到就算了
            }
            if (added) sources.add("jsDelivr")
        }

        if (names.isEmpty()) {
            val fallback = siteBase ?: "https://$o.github.io/$r"
            val where = if (dirPath.isEmpty()) fallback else "$fallback/$dirPath"
            error("拉不到剧情清单：网站直链、GitHub API、jsDelivr 都没成功。用手机浏览器打开 $where 看看能不能访问")
        }

        val files = mutableListOf<Pair<String, String>>()
        val failed = mutableListOf<String>()

        for (name in names.sorted()) {
            val tail = if (dirPath.isEmpty()) escape(name) else "$dirPath/" + escape(name)
            val urls = mutableListOf<String>()
            if (siteBase != null) urls.add("$siteBase/$tail")
            downloads[name]?.let { urls.add(it) }
            urls.add("https://cdn.jsdelivr.net/gh/$o/$r@$branch/$tail")
            urls.add("https://gcore.jsdelivr.net/gh/$o/$r@$branch/$tail")
            urls.add("https://raw.githubusercontent.com/$o/$r/$branch/$tail")
            urls.add("https://ghfast.top/https://raw.githubusercontent.com/$o/$r/$branch/$tail")

            var content: String? = null
            for (url in urls) {
                val body = tryGet(url) ?: continue
                if (looksLikeStory(body)) {
                    content = body
                    break
                }
            }
            if (content != null) files.add(name to content) else failed.add(name)
        }

        if (files.isEmpty()) {
            error("剧情文件一个都没拿到（" + failed.joinToString("、") + "），手机可能连不上这些线路")
        }

        val from = sources.joinToString(" + ").ifEmpty { "GitHub" }
        val note = if (failed.isEmpty()) "" else "，跳过 " + failed.size + " 个"
        Result(files = files, source = from + note)
    }

    // ---------- 内部 ----------

    private fun tryGet(url: String): String? {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "*/*")
            .header("User-Agent", "YokApkOs-Android")
            .build()
        return try {
            client.newCall(request).execute().use { response ->
                if (response.code in 200..299) response.body?.string() else null
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun parseManifest(body: String): List<String> {
        val out = mutableListOf<String>()
        val el = runCatching { json.parseToJsonElement(body) }.getOrNull() ?: return out
        val array = when (el) {
            is JsonArray -> el
            is JsonObject -> el["files"] as? JsonArray
            else -> null
        } ?: return out
        for (item in array) {
            val name = runCatching { item.jsonPrimitive.contentOrNull }.getOrNull().orEmpty().trim()
            if (isStoryName(name) && !name.contains('/')) out.add(name)
        }
        return out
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
        name.endsWith(".json", ignoreCase = true) && !name.equals("manifest.json", ignoreCase = true)

    private fun escape(p: String): String =
        p.split('/').joinToString("/") { it.replace(" ", "%20") }

    private fun siteBaseOf(raw: String): String? {
        var host = raw.trim()
        if (host.isEmpty()) return null
        host = host.removePrefix("https://").removePrefix("http://").trimEnd('/')
        if (host.isEmpty()) return null
        return "https://$host"
    }
}
