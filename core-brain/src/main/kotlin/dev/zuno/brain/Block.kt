package dev.zuno.brain

/** Something solid on screen, in screen px. [pad] is a power the user gave this spot. */
data class Block(val left: Float, val top: Float, val right: Float, val bottom: Float, val pad: Pad? = null)
