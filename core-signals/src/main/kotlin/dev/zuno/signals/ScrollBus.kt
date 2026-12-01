package dev.zuno.signals

import dev.zuno.brain.ScrollDir
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

/** In-process stream of swipe directions so the overlay pet can look up or down. Counts live in [ScrollStore]. */
object ScrollBus {
    private val _swipes = MutableSharedFlow<ScrollDir>(extraBufferCapacity = 8, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    val swipes: SharedFlow<ScrollDir> = _swipes

    fun emit(dir: ScrollDir) {
        _swipes.tryEmit(dir)
    }
}
