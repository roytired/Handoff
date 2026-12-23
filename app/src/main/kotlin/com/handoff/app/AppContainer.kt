package com.handoff.app

import android.content.Context
import com.handoff.app.core.audio.AudioEngine
import com.handoff.app.core.audio.HapticEngine
import com.handoff.app.core.data.HandoffPreferencesStore
import com.handoff.app.core.data.WordRepository
import com.handoff.app.core.timer.MonotonicClock
import com.handoff.app.core.timer.SystemMonotonicClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

/**
 * Lightweight zero-DI manual dependency container holding Handoff's core singletons.
 */
class AppContainer(context: Context) {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val preferencesStore: HandoffPreferencesStore = HandoffPreferencesStore(context)
    val audioEngine: AudioEngine = AudioEngine(context)
    val hapticEngine: HapticEngine = HapticEngine(context)
    val monotonicClock: MonotonicClock = SystemMonotonicClock()
    val wordRepository: WordRepository = WordRepository(preferencesStore)

    init {
        preferencesStore.preferences
            .onEach { prefs ->
                audioEngine.setMuted(prefs.isMuted)
                hapticEngine.setMuted(prefs.isMuted)
            }
            .launchIn(appScope)
    }
}
