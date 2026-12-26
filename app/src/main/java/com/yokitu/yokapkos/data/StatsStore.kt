package com.yokitu.yokapkos.data

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

/** 一次好感/心情变化快照，任务管理器的统计图吃这个 */
@Serializable
data class StatPoint(
    val t: Long,
    val a: Int,
    val m: Int,
    val c: Int,
    val f: Int,
)

object StatsStore {

    private const val FILE = "stats.jsonl"
    private const val KEEP_DAYS = 8L
    private const val MAX_BYTES = 512L * 1024L

    private val json = Json { ignoreUnknownKeys = true }

    private fun file(context: Context) = File(context.filesDir, FILE)

    fun append(context: Context, point: StatPoint) {
        runCatching {
            val f = file(context)
            f.appendText(json.encodeToString(StatPoint.serializer(), point) + "\n")
            if (f.length() > MAX_BYTES) trim(context)
        }
    }

    fun load(context: Context): List<StatPoint> = runCatching {
        val f = file(context)
        if (!f.exists()) {
            emptyList()
        } else {
            f.readLines().asSequence()
                .filter { it.isNotBlank() }
                .mapNotNull { line ->
                    runCatching { json.decodeFromString(StatPoint.serializer(), line) }.getOrNull()
                }
                .toList()
        }
    }.getOrDefault(emptyList())

    private fun trim(context: Context) {
        runCatching {
            val cutoff = System.currentTimeMillis() - KEEP_DAYS * 24 * 3600_000L
            val kept = load(context).filter { it.t >= cutoff }
            val body = kept.joinToString("\n") { json.encodeToString(StatPoint.serializer(), it) }
            file(context).writeText(if (kept.isEmpty()) "" else body + "\n")
        }
    }

    fun since(points: List<StatPoint>, from: Long): List<StatPoint> = points.filter { it.t >= from }

    /** 窗口太大时按等间隔抽点，避免画几万个点卡住 */
    fun bucket(points: List<StatPoint>, maxPoints: Int = 180): List<StatPoint> {
        if (points.size <= maxPoints) return points
        val step = points.size / maxPoints + 1
        return points.filterIndexed { i, _ -> i % step == 0 || i == points.lastIndex }
    }
}
