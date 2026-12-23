package com.handoff.app.core.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.IOException

private val Context.handoffDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "handoff_preferences",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

data class HandoffPreferences(
    val isMuted: Boolean = false,
    val customCategories: List<String> = emptyList(),
)

interface PreferencesRepository {
    val preferences: StateFlow<HandoffPreferences>
    fun setMuted(muted: Boolean)
    fun toggleMute()
    fun addCustomCategory(rawName: String): Boolean
    fun removeCustomCategory(name: String)
}

@OptIn(ExperimentalCoroutinesApi::class)
class HandoffPreferencesStore(
    context: Context,
    private val persistenceScope: CoroutineScope = CoroutineScope(
        SupervisorJob() + Dispatchers.IO.limitedParallelism(1),
    ),
) : PreferencesRepository {
    private val dataStore = context.applicationContext.handoffDataStore

    override val preferences: StateFlow<HandoffPreferences> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val muted = prefs[KEY_MUTED] ?: false
            val customJson = prefs[KEY_CUSTOM_CATEGORIES]
            val categories = customJson?.let { raw ->
                runCatching { Json.decodeFromString<List<String>>(raw) }.getOrDefault(emptyList())
            }.orEmpty()
            HandoffPreferences(
                isMuted = muted,
                customCategories = categories,
            )
        }
        .stateIn(
            scope = persistenceScope,
            started = SharingStarted.Eagerly,
            initialValue = HandoffPreferences(),
        )

    override fun setMuted(muted: Boolean) {
        persistenceScope.launch {
            try {
                dataStore.edit { prefs ->
                    prefs[KEY_MUTED] = muted
                }
            } catch (_: IOException) {
                // Ignore transient storage write errors without crashing the process
            }
        }
    }

    override fun toggleMute() {
        persistenceScope.launch {
            try {
                dataStore.edit { prefs ->
                    prefs[KEY_MUTED] = !(prefs[KEY_MUTED] ?: false)
                }
            } catch (_: IOException) {
                // Ignore transient storage write errors without crashing the process
            }
        }
    }

    override fun addCustomCategory(rawName: String): Boolean {
        val cleaned = rawName.trim().replace(Regex("\\s+"), " ")
        if (cleaned.length < 2 || cleaned.length > 48) return false
        val alreadyExists = preferences.value.customCategories.any {
            it.equals(cleaned, ignoreCase = true)
        }
        if (alreadyExists) return false
        persistenceScope.launch {
            try {
                dataStore.edit { prefs ->
                    val current = prefs[KEY_CUSTOM_CATEGORIES]?.let { raw ->
                        runCatching { Json.decodeFromString<List<String>>(raw) }.getOrDefault(emptyList())
                    }.orEmpty()
                    if (current.none { it.equals(cleaned, ignoreCase = true) }) {
                        prefs[KEY_CUSTOM_CATEGORIES] = Json.encodeToString(current + cleaned)
                    }
                }
            } catch (_: IOException) {
                // Ignore transient storage write errors without crashing the process
            }
        }
        return true
    }

    override fun removeCustomCategory(name: String) {
        persistenceScope.launch {
            try {
                dataStore.edit { prefs ->
                    val current = prefs[KEY_CUSTOM_CATEGORIES]?.let { raw ->
                        runCatching { Json.decodeFromString<List<String>>(raw) }.getOrDefault(emptyList())
                    }.orEmpty()
                    val updated = current.filterNot { it.equals(name, ignoreCase = true) }
                    prefs[KEY_CUSTOM_CATEGORIES] = Json.encodeToString(updated)
                }
            } catch (_: IOException) {
                // Ignore transient storage write errors without crashing the process
            }
        }
    }

    private companion object {
        val KEY_MUTED = booleanPreferencesKey("handoff_muted")
        val KEY_CUSTOM_CATEGORIES = stringPreferencesKey("handoff_custom_categories_v1")
    }
}
