package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONObject

private val Context.dataStore by preferencesDataStore(name = "tgb_prefs")

data class ShortcutBindings(
    val newTask: String = "n",
    val search: String = "/",
    val focusTimer: String = "f",
    val soundModal: String = "m",
    val toggleView: String = "v",
    val themeModal: String = "g",
    val pauseTimer: String = " "
) {
    fun toJson(): String = JSONObject().apply {
        put("newTask", newTask)
        put("search", search)
        put("focusTimer", focusTimer)
        put("soundModal", soundModal)
        put("toggleView", toggleView)
        put("themeModal", themeModal)
        put("pauseTimer", pauseTimer)
    }.toString()

    companion object {
        fun fromJson(raw: String?): ShortcutBindings {
            if (raw.isNullOrBlank()) return ShortcutBindings()
            return try {
                val obj = JSONObject(raw)
                ShortcutBindings(
                    newTask = obj.optString("newTask", "n"),
                    search = obj.optString("search", "/"),
                    focusTimer = obj.optString("focusTimer", "f"),
                    soundModal = obj.optString("soundModal", "m"),
                    toggleView = obj.optString("toggleView", "v"),
                    themeModal = obj.optString("themeModal", "g"),
                    pauseTimer = obj.optString("pauseTimer", " ")
                )
            } catch (_: Exception) {
                ShortcutBindings()
            }
        }
    }
}

class PreferencesManager(private val context: Context) {
    private val activeEmailKey = stringPreferencesKey("active_profile_email")
    private val layoutModeKey = stringPreferencesKey("tgb_view_mode_v1")
    private val shortcutsEnabledKey = booleanPreferencesKey("shortcuts_enabled")
    private val shortcutsMapKey = stringPreferencesKey("shortcuts_map_json")

    val activeProfileEmail: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[activeEmailKey] ?: ""
    }

    val layoutMode: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[layoutModeKey]
    }

    val shortcutsEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[shortcutsEnabledKey] ?: true
    }

    val shortcutBindings: Flow<ShortcutBindings> = context.dataStore.data.map { prefs ->
        ShortcutBindings.fromJson(prefs[shortcutsMapKey])
    }

    suspend fun setActiveProfileEmail(email: String) {
        context.dataStore.edit { prefs ->
            prefs[activeEmailKey] = email.trim().lowercase()
        }
    }

    suspend fun setLayoutMode(mode: String) {
        context.dataStore.edit { prefs ->
            prefs[layoutModeKey] = mode
        }
    }

    suspend fun setShortcutsEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[shortcutsEnabledKey] = enabled
        }
    }

    suspend fun setShortcutBindings(bindings: ShortcutBindings) {
        context.dataStore.edit { prefs ->
            prefs[shortcutsMapKey] = bindings.toJson()
        }
    }
}
