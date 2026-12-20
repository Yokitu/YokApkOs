package com.yokitu.yokapkos.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

/**
 * 任意 OpenAI 兼容接口（/chat/completions）。
 * 不绑定具体厂商，填 Base URL + Key + 模型名即可。
 */
class AiClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .build()

    suspend fun chat(
        baseUrl: String,
        apiKey: String,
        model: String,
        systemPrompt: String,
        history: List<Pair<String, String>>,
    ): String = withContext(Dispatchers.IO) {
        if (baseUrl.isBlank()) error("Base URL 为空，请先在设置里填写")
        val endpoint = baseUrl.trim().trimEnd('/') + "/chat/completions"

        val messages = buildJsonArray {
            add(buildJsonObject {
                put("role", "system")
                put("content", systemPrompt)
            })
            history.forEach { (role, content) ->
                add(buildJsonObject {
                    put("role", role)
                    put("content", content)
                })
            }
        }

        val payload = buildJsonObject {
            put("model", model.ifBlank { "gpt-4o-mini" })
            put("messages", messages)
            put("temperature", 0.8)
            put("stream", false)
        }

        val request = Request.Builder()
            .url(endpoint)
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .apply {
                if (apiKey.isNotBlank()) header("Authorization", "Bearer " + apiKey.trim())
            }
            .build()

        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val detail = body.trim().take(200)
                error("HTTP " + response.code + if (detail.isEmpty()) "" else "：$detail")
            }
            val root = runCatching { Json.parseToJsonElement(body).jsonObject }.getOrNull()
                ?: error("接口返回的不是 JSON")
            val text = root["choices"]?.jsonArray?.firstOrNull()
                ?.jsonObject?.get("message")
                ?.jsonObject?.get("content")
                ?.jsonPrimitive?.contentOrNull
            text?.trim()?.takeIf { it.isNotEmpty() } ?: error("接口没有返回内容")
        }
    }
}
