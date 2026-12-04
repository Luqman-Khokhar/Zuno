package dev.zuno.signals

import dev.zuno.brain.ScrollDir
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

/** [newSwipe] is true for the first scroll event of a swipe only. */
data class Swipe(val dir: ScrollDir, val newSwipe: Boolean)

/** In-process stream of swipes so the overlay pet can act them out. Counts live in [ScrollStore]. */
object ScrollBus {
    private val _swipes = MutableSharedFlow<Swipe>(extraBufferCapacity = 32, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    val swipes: SharedFlow<Swipe> = _swipes

    fun emit(dir: ScrollDir, newSwipe: Boolean) {
        _swipes.tryEmit(Swipe(dir, newSwipe))
    }
}
