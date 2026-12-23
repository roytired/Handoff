package com.handoff.app.forehead

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext

/**
 * Registers [Sensor.TYPE_GRAVITY] (falling back to low-pass filtered [Sensor.TYPE_ACCELEROMETER])
 * during active Forehead rounds and unregisters cleanly on dispose.
 */
@Composable
fun GravityTiltSensorEffect(
    enabled: Boolean,
    onGravityZSample: (z: Float) -> Unit,
) {
    val context = LocalContext.current
    val latestCallback by rememberUpdatedState(onGravityZSample)

    DisposableEffect(context, enabled) {
        if (!enabled) {
            return@DisposableEffect onDispose { }
        }
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val gravitySensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
        val fallbackAccelerometer = if (gravitySensor == null) {
            sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        } else {
            null
        }
        val activeSensor = gravitySensor ?: fallbackAccelerometer
        if (sensorManager == null || activeSensor == null) {
            return@DisposableEffect onDispose { }
        }

        val usingFallback = gravitySensor == null
        var filteredZ = 0f
        var initialized = false

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val rawZ = event.values.getOrNull(2) ?: return
                val z = if (usingFallback) {
                    if (!initialized) {
                        initialized = true
                        filteredZ = rawZ
                    } else {
                        filteredZ = 0.8f * filteredZ + 0.2f * rawZ
                    }
                    filteredZ
                } else {
                    rawZ
                }
                latestCallback(z)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        sensorManager.registerListener(listener, activeSensor, SensorManager.SENSOR_DELAY_GAME)
        onDispose {
            sensorManager.unregisterListener(listener)
        }
    }
}
