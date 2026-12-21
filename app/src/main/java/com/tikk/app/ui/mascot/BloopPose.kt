package com.tikk.app.ui.mascot

enum class BloopMood {
    Sleepy,
    Waking,
    Focused,
    Cheering,
    Celebrating,
    Worried,
    Night,
    Empty
}

enum class BloopReaction {
    HappyPop,
    Celebrate,
    TouchWobble,
    Hug,
    Wave,
    Dizzy
}

data class BloopPose(
    val bodyScaleX: Float = 1f,
    val bodyScaleY: Float = 1f,
    val bodyTilt: Float = 0f,         // degrees
    val bodyOffsetY: Float = 0f,      // fraction of H (negative = up)
    val bodyRotation: Float = 0f,     // full spin degrees (e.g. Celebrate 360)
    val leftArmAngle: Float = 18f,    // degrees (positive = down/relaxed, negative = up)
    val rightArmAngle: Float = -18f,
    val leftFootAngle: Float = 0f,
    val rightFootAngle: Float = 0f,
    val eyeOpen: Float = 1f,          // 0 = closed, 1 = open
    val eyeShape: Float = 0f,         // 0 = oval, 1 = ^ happy arc
    val eyeLookX: Float = 0f,         // -1..1 (scaled to 3% width)
    val eyeLookY: Float = 0f,         // -1..1
    val smileCurve: Float = 1f,       // >0 happy smile, <0 worried flat/frown
    val smileWidth: Float = 1f,       // multiplier on 0.12H
    val blushAlpha: Float = 0.5f,     // 0..1
    val glow: Float = 0f,             // 0..1 outer glow
    val colourTint: Float = 0f,       // 0 = day, 1 = night (-15% brightness)
    val isDizzy: Boolean = false
)

