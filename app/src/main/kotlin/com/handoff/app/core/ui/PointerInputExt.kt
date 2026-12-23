package com.handoff.app.core.ui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput

/**
 * Registers an action instantaneously on pointer-down (before lift) for zero-latency
 * hardware-like reflex games (Say a Thing, Blind Time).
 */
fun Modifier.onPointerDown(
    enabled: Boolean = true,
    key: Any? = Unit,
    onDown: () -> Unit,
): Modifier = pointerInput(enabled, key) {
    if (!enabled) return@pointerInput
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false)
        onDown()
        waitForUpOrCancellation()
    }
}

/**
 * Fires [onPressStart] immediately on pointer-down and guarantees [onPressEnd] runs
 * as soon as the finger lifts or the gesture cancels (Hold-to-Peek, Hold-to-Reveal).
 */
fun Modifier.onHoldGesture(
    enabled: Boolean = true,
    key: Any? = Unit,
    onPressStart: () -> Unit,
    onPressEnd: () -> Unit,
): Modifier = pointerInput(enabled, key) {
    if (!enabled) return@pointerInput
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false)
        onPressStart()
        try {
            waitForUpOrCancellation()
        } finally {
            onPressEnd()
        }
    }
}
