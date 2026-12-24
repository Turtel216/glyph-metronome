package com.glyphmetronome.glyph

import kotlinx.coroutines.flow.StateFlow

/** The number of lights, numbered from top to bottom. */
const val LIGHT_COUNT = 4

interface GlyphDriver {
    val status: StateFlow<GlyphStatus>

    /** Call when the app becomes visible. */
    fun connect()

    /** Call before the first write. */
    fun openSession()

    /** Sets the brightness of every light. Blocks until the light service replies. */
    fun write(levels: IntArray)

    /** Call after the last write. */
    fun closeSession()

    /** Call when the app leaves the screen. */
    fun disconnect()
}

sealed interface GlyphStatus {
    data object Connecting : GlyphStatus
    data object Ready : GlyphStatus
    data class Unavailable(val reason: Reason) : GlyphStatus

    enum class Reason { WrongDevice, TimedOut, Rejected, Failed }
}
