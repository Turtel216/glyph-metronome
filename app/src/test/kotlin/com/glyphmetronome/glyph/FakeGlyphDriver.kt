package com.glyphmetronome.glyph

import kotlinx.coroutines.flow.MutableStateFlow

sealed interface Call {
    data object Open : Call
    data object Close : Call
    data class Write(val levels: List<Int>) : Call
}

/** Remembers every call. */
class FakeGlyphDriver : GlyphDriver {
    override val status = MutableStateFlow<GlyphStatus>(GlyphStatus.Ready)
    val calls = mutableListOf<Call>()

    override fun connect() = Unit
    override fun openSession() { calls += Call.Open }
    override fun write(levels: IntArray) { calls += Call.Write(levels.toList()) }
    override fun closeSession() { calls += Call.Close }
    override fun disconnect() = Unit
}
