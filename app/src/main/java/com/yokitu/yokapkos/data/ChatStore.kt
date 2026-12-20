package com.yokitu.yokapkos.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File

class ChatStore(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private val file: File
        get() = File(context.filesDir, "chat_state.json")

    suspend fun load(): ChatSave = withContext(Dispatchers.IO) {
        runCatching {
            if (!file.exists()) return@runCatching ChatSave()
            json.decodeFromString(ChatSave.serializer(), file.readText())
        }.getOrDefault(ChatSave())
    }

    suspend fun save(state: ChatSave) = withContext(Dispatchers.IO) {
        runCatching {
            file.parentFile?.mkdirs()
            file.writeText(json.encodeToString(ChatSave.serializer(), state))
        }
        Unit
    }

    suspend fun clear() = withContext(Dispatchers.IO) {
        runCatching { file.delete() }
        Unit
    }
}
