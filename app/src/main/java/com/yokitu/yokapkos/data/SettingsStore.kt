package com.yokitu.yokapkos.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

private val Context.yokDataStore by preferencesDataStore(name = "yok_settings")

class SettingsStore(private val context: Context) {

    private val key = stringPreferencesKey("app_settings")
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    val flow: Flow<AppSettings> = context.yokDataStore.data.map { prefs ->
        val raw = prefs[key]
        if (raw == null) {
            AppSettings()
        } else {
            runCatching { json.decodeFromString(AppSettings.serializer(), raw) }
                .getOrDefault(AppSettings())
        }
    }

    suspend fun load(): AppSettings = flow.first()

    suspend fun save(settings: AppSettings) {
        context.yokDataStore.edit { prefs ->
            prefs[key] = json.encodeToString(AppSettings.serializer(), settings)
        }
    }

    suspend fun clear() {
        context.yokDataStore.edit { it.remove(key) }
    }
}
