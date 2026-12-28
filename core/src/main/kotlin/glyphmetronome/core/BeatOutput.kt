package com.glyphmetronome.core

/** Something that shows a beat at the moment it is heard, such as the lights or the screen. */
interface BeatOutput {
    fun onStart()

    /** [indexInBar] is 0 to 3. */
    fun onBeat(indexInBar: Int)

    fun onStop()
}
