package com.glyphmetronome.audio

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioFocusRequest
import android.media.AudioManager
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.merge

fun interface AudioAccess {
    /**
     * Holds the right to play sound for as long as the flow is collected.
     *
     * Emits true once the app may play, and false when it must stop or may not play at all.
     */
    fun hold(): Flow<Boolean>
}

/** Follows other apps that want to play sound, and headphones that are unplugged. */
class AndroidAudioAccess(private val context: Context) : AudioAccess {
    override fun hold(): Flow<Boolean> =
        merge(context.getSystemService(AudioManager::class.java).focus(), context.headphonesUnplugged())
}

private fun AudioManager.focus(): Flow<Boolean> = callbackFlow {
    val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
        .setAudioAttributes(CLICK_ATTRIBUTES)
        .setOnAudioFocusChangeListener { change ->
            // Android itself lowers the volume for short sounds such as notifications.
            if (change == AudioManager.AUDIOFOCUS_LOSS || change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) {
                trySend(false)
            }
        }
        .build()

    trySend(requestAudioFocus(request) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED)
    awaitClose { abandonAudioFocusRequest(request) }
}

/** Without this the clicks would suddenly go on through the speaker. */
private fun Context.headphonesUnplugged(): Flow<Boolean> = callbackFlow {
    val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            trySend(false)
        }
    }
    registerReceiver(
        receiver,
        IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY),
        Context.RECEIVER_NOT_EXPORTED,
    )
    awaitClose { unregisterReceiver(receiver) }
}
