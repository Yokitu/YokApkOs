package com.yokitu.yokapkos.data

import android.content.Context
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.File

class StoryRepository(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
    }

    fun syncedDir(): File {
        val dir = File(context.filesDir, "stories")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    /** 内置示例 + 本地已同步的剧情，同 id 时以同步的为准。 */
    fun loadAll(): List<Story> {
        val synced = LinkedHashMap<String, Story>()
        syncedDir().listFiles()
            ?.filter { it.isFile && it.name.endsWith(".json", ignoreCase = true) }
            ?.sortedBy { it.name }
            ?.forEach { file ->
                val text = runCatching { file.readText() }.getOrNull() ?: return@forEach
                parse(text).forEachIndexed { index, story ->
                    synced[story.id.ifBlank { file.nameWithoutExtension + "_" + index }] = story
                }
            }

        val merged = LinkedHashMap<String, Story>(synced)
        bundled().forEach { story ->
            val key = story.id.ifBlank { story.title }
            if (!merged.containsKey(key)) merged[key] = story
        }
        return merged.values.filter { it.nodes.isNotEmpty() }
    }

    private fun bundled(): List<Story> {
        val names = runCatching { context.assets.list("stories") }.getOrNull().orEmpty()
        val list = mutableListOf<Story>()
        names.sorted().forEach { name ->
            if (!name.endsWith(".json", ignoreCase = true)) return@forEach
            val text = runCatching {
                context.assets.open("stories/$name").bufferedReader().use { it.readText() }
            }.getOrNull() ?: return@forEach
            list.addAll(parse(text))
        }
        return list
    }

    fun parse(text: String): List<Story> {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return emptyList()
        if (trimmed.startsWith("[")) {
            return runCatching {
                json.decodeFromString(ListSerializer(Story.serializer()), trimmed)
            }.getOrDefault(emptyList())
        }
        val single = runCatching {
            json.decodeFromString(Story.serializer(), trimmed)
        }.getOrNull()
        return if (single == null) emptyList() else listOf(single)
    }

    /** 只有能解析成剧情的文件才会被存下来。 */
    fun saveSynced(fileName: String, content: String): Boolean {
        if (parse(content).isEmpty()) return false
        return runCatching {
            val safeName = fileName.substringAfterLast('/').ifBlank { "story_" + System.currentTimeMillis() + ".json" }
            File(syncedDir(), safeName).writeText(content)
            true
        }.getOrDefault(false)
    }

    fun clearSynced() {
        syncedDir().listFiles()?.forEach { runCatching { it.delete() } }
    }

    fun syncedCount(): Int = syncedDir().listFiles()?.count { it.name.endsWith(".json", true) } ?: 0
}
