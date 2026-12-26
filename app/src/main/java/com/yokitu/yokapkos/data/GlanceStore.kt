package com.yokitu.yokapkos.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request

/** Tiyorium 的「一目了然」文案：六个时段，默认值在本地，也能从剧本源的 manifest 里拉 */
data class Glance(
    val morning: String,
    val noon: String,
    val afternoon: String,
    val evening: String,
    val midnight: String,
    val locked: String,
)

object GlanceStore {

    private const val PREFS = "yok_glance"

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun defaults() = Glance(
        morning = "早上好。有光透进来了，我在这儿。",
        noon = "中午了，先去吃饭，别边吃边跟我聊。",
        afternoon = "下午。容易犯困，我陪你撑着。",
        evening = "晚上了。今天要是累，就早点收工。",
        midnight = "半夜了，还不睡？",
        locked = "未开锁",
    )

    fun load(context: Context): Glance {
        val d = defaults()
        val p = prefs(context)
        fun read(key: String, fallback: String): String =
            p.getString(key, fallback).orEmpty().ifBlank { fallback }
        return Glance(
            morning = read("morning", d.morning),
            noon = read("noon", d.noon),
            afternoon = read("afternoon", d.afternoon),
            evening = read("evening", d.evening),
            midnight = read("midnight", d.midnight),
            locked = read("locked", d.locked),
        )
    }

    fun save(context: Context, glance: Glance) {
        prefs(context).edit()
            .putString("morning", glance.morning)
            .putString("noon", glance.noon)
            .putString("afternoon", glance.afternoon)
            .putString("evening", glance.evening)
            .putString("midnight", glance.midnight)
            .putString("locked", glance.locked)
            .apply()
    }

    fun forHour(glance: Glance, hour: Int): String = when (hour) {
        in 5..8 -> glance.morning
        in 9..12 -> glance.noon
        in 13..17 -> glance.afternoon
        in 18..22 -> glance.evening
        else -> glance.midnight
    }

    /** 从 manifest 的 ui.glance 拉文案；拿不到就保持本地默认 */
    suspend fun syncFrom(context: Context, manifestUrl: String): Boolean {
        return withContext(Dispatchers.IO) {
            runCatching {
                val request = Request.Builder().url(manifestUrl).build()
                val body = OkHttpClient().newCall(request).execute().use { response ->
                    if (!response.isSuccessful) "" else response.body?.string().orEmpty()
                }
                if (body.isBlank()) {
                    false
                } else {
                    val root = Json.parseToJsonElement(body).jsonObject
                    val glance = root["ui"]?.jsonObject?.get("glance")?.jsonObject
                    if (glance == null) {
                        false
                    } else {
                        val d = defaults()
                        fun pick(key: String, fallback: String): String =
                            runCatching { glance[key]?.jsonPrimitive?.content }.getOrNull()?.takeIf { it.isNotBlank() }
                                ?: fallback
                        save(
                            context,
                            Glance(
                                morning = pick("morning", d.morning),
                                noon = pick("noon", d.noon),
                                afternoon = pick("afternoon", d.afternoon),
                                evening = pick("evening", d.evening),
                                midnight = pick("midnight", d.midnight),
                                locked = pick("locked", d.locked),
                            ),
                        )
                        true
                    }
                }
            }.getOrDefault(false)
        }
    }
}
