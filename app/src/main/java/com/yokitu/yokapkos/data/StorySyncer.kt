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

/** 从 GitHub 仓库目录拉取剧情 JSON（手动同步）。 */
class StorySyncer {

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    suspend fun sync(
        owner: String,
        repo: String,
        path: String,
        branch: String = "main",
    ): List<Pair<String, String>> = withContext(Dispatchers.IO) {
        val o = owner.trim()
        val r = repo.trim()
        if (o.isEmpty() || r.isEmpty()) error("请先填写仓库 owner / repo")

        val cleanPath = path.trim().trim('/')
        val url = if (cleanPath.isEmpty()) {
            "https://api.github.com/repos/$o/$r/contents?ref=$branch"
        } else {
            "https://api.github.com/repos/$o/$r/contents/" + cleanPath.replace(" ", "%20") + "?ref=$branch"
        }

        val body = get(url)
        val element = runCatching { Json.parseToJsonElement(body) }.getOrNull()
            ?: error("GitHub 返回的内容无法解析")

        val items: List<JsonObject> = when (element) {
            is JsonArray -> element.mapNotNull { runCatching { it.jsonObject }.getOrNull() }
            is JsonObject -> listOf(element)
            else -> emptyList()
        }

        val picked = items.filter { item ->
            val type = item["type"]?.jsonPrimitive?.contentOrNull
            val name = item["name"]?.jsonPrimitive?.contentOrNull.orEmpty()
            type == "file" && name.endsWith(".json", ignoreCase = true)
        }

        if (picked.isEmpty()) error("这个目录里没有 .json 剧情文件")

        picked.map { item ->
            val name = item["name"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val download = item["download_url"]?.jsonPrimitive?.contentOrNull
            val content = if (!download.isNullOrBlank()) {
                get(download)
            } else {
                error("无法获取 " + name + " 的下载地址")
            }
            name to content
        }
    }

    private fun get(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "YokApkOs-Android")
            .build()

        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            when {
                response.code == 404 -> error("仓库或路径不存在（404）")
                response.code == 403 -> error("GitHub 拒绝访问（403），可能请求太频繁")
                !response.isSuccessful -> error("HTTP " + response.code)
                else -> return body
            }
        }
    }
}
