package com.gameturbo.booster

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.sin
import kotlin.random.Random

object CoolerSoundPlayer {
    private var track: AudioTrack? = null
    private var thread: Thread? = null
    @Volatile private var running = false
    var isPlaying = false; private set

    fun start() {
        if (running) return
        running = true; isPlaying = true
        val sampleRate = 22050
        val bufferSize = AudioTrack.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT).coerceAtLeast(4096)
        try {
            track = AudioTrack.Builder()
                .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(sampleRate).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                .setBufferSizeInBytes(bufferSize).setTransferMode(AudioTrack.MODE_STREAM).build()
            track?.play()
            thread = Thread {
                val buf = ShortArray(1024)
                var phase = 0.0; var filteredNoise = 0.0
                while (running) {
                    for (i in buf.indices) {
                        phase += 2.0 * Math.PI * 95.0 / sampleRate
                        val hum = sin(phase) * 0.18 + sin(phase * 2.0) * 0.06
                        val rawNoise = Random.nextDouble(-1.0, 1.0)
                        filteredNoise = filteredNoise * 0.92 + rawNoise * 0.08
                        val sample = (hum + filteredNoise * 0.35).coerceIn(-1.0, 1.0)
                        buf[i] = (sample * 9000).toInt().toShort()
                    }
                    try { track?.write(buf, 0, buf.size) } catch (_: Exception) { break }
                }
            }.apply { isDaemon = true; start() }
        } catch (_: Exception) { running = false; isPlaying = false }
    }
    fun stop() {
        running = false; isPlaying = false
        try { thread?.join(200) } catch (_: Exception) {}
        thread = null
        try { track?.stop(); track?.release() } catch (_: Exception) {}
        track = null
    }
    fun toggle(): Boolean = if (isPlaying) { stop(); false } else { start(); true }
}
