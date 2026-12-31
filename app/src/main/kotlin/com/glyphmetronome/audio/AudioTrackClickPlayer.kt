package com.glyphmetronome.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRouting
import android.media.AudioTimestamp
import android.media.AudioTrack
import android.os.Process
import android.util.Log
import com.glyphmetronome.LOG_TAG
import com.glyphmetronome.core.BeatClock
import com.glyphmetronome.core.BeatListener
import com.glyphmetronome.core.ClickRenderer
import com.glyphmetronome.core.Tempo
import java.util.concurrent.Executors
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private const val CHANNELS = AudioFormat.CHANNEL_OUT_MONO
private const val ENCODING = AudioFormat.ENCODING_PCM_FLOAT

// Each write is 10 ms long.
private const val WRITES_PER_SECOND = 100

// Both are multiples of the smallest buffer the phone accepts.
private const val START_BUFFERS = 2
private const val MAX_BUFFERS = 4

private val UNDERRUN_CHECK_INTERVAL = 1.seconds

internal val CLICK_ATTRIBUTES: AudioAttributes =
    AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()

class AudioTrackClickPlayer : ClickPlayer {

    private val audioDispatcher = Executors.newSingleThreadExecutor { work ->
        Thread({
            Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO)
            work.run()
        }, "audio")
    }.asCoroutineDispatcher()

    override val sampleRate: Int
        get() = AudioTrack.getNativeOutputSampleRate(AudioManager.STREAM_MUSIC)

    override fun play(
        tempo: StateFlow<Tempo>,
        hasAccent: StateFlow<Boolean>,
        clock: BeatClock,
        listener: BeatListener,
    ): Flow<Int> = channelFlow {
        val smallestBuffer = smallestBufferInFrames(clock.sampleRate)
        val track = createTrack(clock.sampleRate, smallestBuffer)
        try {
            // Waits for the audio thread to finish, so the track is never released during a write.
            coroutineScope {
                launch(audioDispatcher) { writeClicks(track, tempo, hasAccent, listener) }
                launch { track.keepOnTime(clock) }
                track.underrunTotals()
                    .distinctUntilChanged()
                    .onEach { total -> if (total > 0) track.growBuffer(by = smallestBuffer) }
                    .collect(::send)
            }
        } finally {
            track.release()
        }
    }.flowOn(Dispatchers.Default)
}

/** Runs on the audio thread. */

private fun CoroutineScope.writeClicks(
    track: AudioTrack,
    tempo: StateFlow<Tempo>,
    hasAccent: StateFlow<Boolean>,
    listener: BeatListener,
) {

    val renderer = ClickRenderer(track.sampleRate)
    val buffer = FloatArray(track.sampleRate / WRITES_PER_SECOND)

    track.play()
    while (isActive) {
        renderer.render(buffer, tempo.value, hasAccent.value, listener)
        val written = track.write(buffer, 0, buffer.size, AudioTrack.WRITE_BLOCKING)
        check(written == buffer.size) { "Audio write returned $written instead of ${buffer.size}" }
    }
    // Drops the samples that are still waiting, so the sound ends right away.
    track.pause()
    track.flush()
}

/** Every audio device has its own delay, so the clock starts over when the sound moves to another one. */
private suspend fun AudioTrack.keepOnTime(clock: BeatClock) =
    deviceIds().collectLatest { id ->
        Log.i(LOG_TAG, "Audio goes to device $id")
        clock.reset()
        frameTimes(::timestamp, ::estimateFromPlayhead).collect { clock.update(it.frame, it.nanoTime) }
    }

/** Starts with the current device, which is null until Android has chosen one. */
private fun AudioTrack.deviceIds(): Flow<Int?> = callbackFlow {
    val listener = AudioRouting.OnRoutingChangedListener { trySend(it.routedDevice?.id) }
    addOnRoutingChangedListener(listener, null)
    trySend(routedDevice?.id)
    awaitClose { removeOnRoutingChangedListener(listener) }
}.distinctUntilChanged()

private fun AudioTrack.timestamp(): FrameTime? =
    AudioTimestamp().takeIf(::getTimestamp)?.let { FrameTime(it.framePosition, it.nanoTime) }

/** Ignores the delay after the mixer. */
private fun AudioTrack.estimateFromPlayhead(): FrameTime? {
    val frame = playbackHeadPosition.toUInt().toLong()
    return FrameTime(frame, System.nanoTime()).takeIf { frame > 0 }
        ?.also { Log.d(LOG_TAG, "No audio timestamp, using the playhead at frame $frame") }
}


private fun AudioTrack.underrunTotals(): Flow<Int> = flow {
    while (true) {
        delay(UNDERRUN_CHECK_INTERVAL)
        emit(underrunCount)
    }
}

private fun AudioTrack.growBuffer(by: Int) {
    val size = setBufferSizeInFrames(bufferSizeInFrames + by)
    Log.w(LOG_TAG, "Audio ran out of samples, the buffer is now $size frames")
}

private fun smallestBufferInFrames(sampleRate: Int): Int {
    val bytes = AudioTrack.getMinBufferSize(sampleRate, CHANNELS, ENCODING)
    check(bytes > 0) { "No buffer size for $sampleRate Hz, error $bytes" }
    return bytes / Float.SIZE_BYTES
}

private fun createTrack(sampleRate: Int, smallestBuffer: Int): AudioTrack =
    AudioTrack.Builder()
        .setAudioAttributes(CLICK_ATTRIBUTES)
        .setAudioFormat(
            AudioFormat.Builder()
                .setSampleRate(sampleRate)
                .setChannelMask(CHANNELS)
                .setEncoding(ENCODING)
                .build(),
        )
        .setTransferMode(AudioTrack.MODE_STREAM)
        .setBufferSizeInBytes(MAX_BUFFERS * smallestBuffer * Float.SIZE_BYTES)
        .build()
        .apply {
            val size = setBufferSizeInFrames(START_BUFFERS * smallestBuffer)
            Log.i(LOG_TAG, "Audio at $sampleRate Hz, buffer of $size frames, at most $bufferCapacityInFrames")
        }
