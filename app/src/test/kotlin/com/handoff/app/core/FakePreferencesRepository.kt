package com.handoff.app.core

import com.handoff.app.core.data.HandoffPreferences
import com.handoff.app.core.data.PreferencesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class FakePreferencesRepository(
    initial: HandoffPreferences = HandoffPreferences(),
) : PreferencesRepository {
    private val _preferences = MutableStateFlow(initial)
    override val preferences: StateFlow<HandoffPreferences> = _preferences.asStateFlow()

    override fun setMuted(muted: Boolean) {
        _preferences.update { it.copy(isMuted = muted) }
    }

    override fun toggleMute() {
        _preferences.update { it.copy(isMuted = !it.isMuted) }
    }

    override fun addCustomCategory(rawName: String): Boolean {
        val cleaned = rawName.trim().replace(Regex("\\s+"), " ")
        if (cleaned.length < 2 || cleaned.length > 48) return false
        val alreadyExists = _preferences.value.customCategories.any {
            it.equals(cleaned, ignoreCase = true)
        }
        if (alreadyExists) return false
        _preferences.update { it.copy(customCategories = it.customCategories + cleaned) }
        return true
    }

    override fun removeCustomCategory(name: String) {
        _preferences.update { state ->
            state.copy(
                customCategories = state.customCategories.filterNot {
                    it.equals(name, ignoreCase = true)
                },
            )
        }
    }
}
