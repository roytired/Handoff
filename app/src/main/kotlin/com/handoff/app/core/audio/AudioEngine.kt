package com.handoff.app.core.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.SoundPool
import com.handoff.app.R
import java.util.EnumMap
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

interface SoundPlayer {
    fun play(effect: SoundEffect, volume: Float = 1f)
    fun setMuted(muted: Boolean)
}

object NoOpSoundPlayer : SoundPlayer {
    override fun play(effect: SoundEffect, volume: Float) = Unit
    override fun setMuted(muted: Boolean) = Unit
}

class AudioEngine(context: Context) : SoundPlayer {
    private val appContext = context.applicationContext

    @Volatile
    private var muted: Boolean = false

    private val attributes: AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(6)
        .setAudioAttributes(attributes)
        .build()

    private val sampleIds: EnumMap<SoundEffect, Int> = EnumMap(SoundEffect::class.java)
    private val loadedSampleIds = ConcurrentHashMap.newKeySet<Int>()
    private val pcmFallbackCache = ConcurrentHashMap<SoundEffect, ShortArray>()
    private val fallbackExecutor: ExecutorService = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "handoff-audio-fallback").apply { isDaemon = true }
    }
    private val fallbackPlaying = AtomicBoolean(false)

    init {
        soundPool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) {
                loadedSampleIds.add(sampleId)
            }
        }
        preload(SoundEffect.CLICK, R.raw.sfx_click)
        preload(SoundEffect.TICK, R.raw.sfx_tick)
        preload(SoundEffect.TICK_SHARP, R.raw.sfx_tick_sharp)
        preload(SoundEffect.CHIME, R.raw.sfx_chime)
        preload(SoundEffect.THUD, R.raw.sfx_thud)
        preload(SoundEffect.BUZZER, R.raw.sfx_buzzer)
    }

    private fun preload(effect: SoundEffect, rawResId: Int) {
        runCatching {
            val id = soundPool.load(appContext, rawResId, 1)
            if (id != 0) {
                sampleIds[effect] = id
            }
        }
    }

    override fun setMuted(muted: Boolean) {
        this.muted = muted
    }

    override fun play(effect: SoundEffect, volume: Float) {
        if (muted) return
        val clampedVolume = volume.coerceIn(0f, 1f)
        val sampleId = sampleIds[effect]
        if (sampleId != null && loadedSampleIds.contains(sampleId)) {
            val streamId = soundPool.play(sampleId, clampedVolume, clampedVolume, 1, 0, 1f)
            if (streamId != 0) return
        }
        playPcmFallback(effect, clampedVolume)
    }

    private fun playPcmFallback(effect: SoundEffect, volume: Float) {
        if (fallbackExecutor.isShutdown || !fallbackPlaying.compareAndSet(false, true)) return
        runCatching {
            fallbackExecutor.execute {
                try {
                    if (muted) return@execute
                    runCatching {
                        val pcm = pcmFallbackCache.computeIfAbsent(effect) { PcmSynthesizer.synthesize(it) }
                        val bufferBytes = pcm.size * 2
                        val track = AudioTrack.Builder()
                            .setAudioAttributes(attributes)
                            .setAudioFormat(
                                AudioFormat.Builder()
                                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                    .setSampleRate(PcmSynthesizer.SAMPLE_RATE)
                                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                    .build(),
                            )
                            .setTransferMode(AudioTrack.MODE_STATIC)
                            .setBufferSizeInBytes(bufferBytes)
                            .build()
                        try {
                            track.setVolume(volume)
                            track.write(pcm, 0, pcm.size)
                            track.play()
                            val durationMs = (pcm.size * 1000L / PcmSynthesizer.SAMPLE_RATE) + 25L
                            Thread.sleep(durationMs)
                        } finally {
                            runCatching { track.stop() }
                            track.release()
                        }
                    }
                } finally {
                    fallbackPlaying.set(false)
                }
            }
        }.onFailure {
            fallbackPlaying.set(false)
        }
    }

    fun release() {
        soundPool.release()
        fallbackExecutor.shutdownNow()
    }
}
