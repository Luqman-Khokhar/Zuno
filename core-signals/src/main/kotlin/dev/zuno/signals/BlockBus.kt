package dev.zuno.signals

import dev.zuno.brain.Block
import kotlinx.coroutines.flow.MutableStateFlow

/** Home screen icon rectangles for the pet to bump into in Zuno Block mode. */
object BlockBus {
    /** True while a Zuno Block pet is on screen and awake. */
    @Volatile var wanted = false

    val blocks = MutableStateFlow<List<Block>>(emptyList())
}
