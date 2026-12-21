package com.tikk.app.ui.mascot

import java.time.LocalTime

object BloopMoods {

    fun determineMood(
        totalTasks: Int,
        percentage: Int,
        hasOverdue: Boolean,
        now: LocalTime = LocalTime.now()
    ): BloopMood {
        val isNight = now.hour >= 23 || now.hour < 5
        return when {
            totalTasks > 0 && percentage >= 100 -> BloopMood.Celebrating
            isNight -> BloopMood.Night
            hasOverdue -> BloopMood.Worried
            totalTasks == 0 -> BloopMood.Empty
            percentage == 0 -> BloopMood.Sleepy
            percentage < 40 -> BloopMood.Waking
            percentage < 80 -> BloopMood.Focused
            else -> BloopMood.Cheering
        }
    }

    fun basePoseFor(mood: BloopMood): BloopPose = when (mood) {
        BloopMood.Empty -> BloopPose(
            bodyScaleX = 1f,
            bodyScaleY = 1f,
            bodyTilt = -2f,
            leftArmAngle = 20f,
            rightArmAngle = -35f,
            eyeOpen = 1f,
            eyeLookY = -0.35f,
            smileCurve = 0.85f,
            smileWidth = 0.95f,
            blushAlpha = 0.45f
        )
        BloopMood.Sleepy -> BloopPose(
            bodyScaleX = 1.06f,
            bodyScaleY = 0.90f,
            bodyOffsetY = 0.05f,
            leftArmAngle = 28f,
            rightArmAngle = -28f,
            eyeOpen = 0f,
            smileCurve = 0.4f,
            smileWidth = 0.75f,
            blushAlpha = 0.55f
        )
        BloopMood.Waking -> BloopPose(
            bodyScaleX = 1f,
            bodyScaleY = 1f,
            leftArmAngle = 16f,
            rightArmAngle = -16f,
            eyeOpen = 0.92f,
            smileCurve = 0.95f,
            smileWidth = 1f,
            blushAlpha = 0.5f
        )
        BloopMood.Focused -> BloopPose(
            bodyScaleX = 1f,
            bodyScaleY = 1f,
            bodyTilt = 6f,
            leftArmAngle = 22f,
            rightArmAngle = -40f,
            leftFootAngle = -14f,
            rightFootAngle = 18f,
            eyeOpen = 1f,
            smileCurve = 1.05f,
            smileWidth = 1f,
            blushAlpha = 0.5f
        )
        BloopMood.Cheering -> BloopPose(
            bodyScaleX = 0.98f,
            bodyScaleY = 1.02f,
            leftArmAngle = -72f,
            rightArmAngle = 72f,
            eyeOpen = 1f,
            eyeShape = 1f,
            smileCurve = 1.25f,
            smileWidth = 1.15f,
            blushAlpha = 0.65f,
            glow = 0.25f
        )
        BloopMood.Celebrating -> BloopPose(
            bodyScaleX = 0.98f,
            bodyScaleY = 1.03f,
            leftArmAngle = -80f,
            rightArmAngle = 80f,
            eyeOpen = 1f,
            eyeShape = 1f,
            smileCurve = 1.35f,
            smileWidth = 1.2f,
            blushAlpha = 0.75f,
            glow = 0.45f
        )
        BloopMood.Worried -> BloopPose(
            bodyScaleX = 1.02f,
            bodyScaleY = 0.97f,
            leftArmAngle = -48f,
            rightArmAngle = 48f,
            eyeOpen = 0.88f,
            eyeLookX = 0.4f,
            smileCurve = -0.35f,
            smileWidth = 0.8f,
            blushAlpha = 0.35f
        )
        BloopMood.Night -> BloopPose(
            bodyScaleX = 1.02f,
            bodyScaleY = 0.96f,
            bodyOffsetY = 0.02f,
            leftArmAngle = 22f,
            rightArmAngle = -22f,
            eyeOpen = 0.45f,
            smileCurve = 0.6f,
            smileWidth = 0.85f,
            blushAlpha = 0.45f,
            glow = 0.55f,
            colourTint = 1f
        )
    }

    fun accessibilityMoodLabel(mood: BloopMood): String = when (mood) {
        BloopMood.Empty -> "waiting for your first task"
        BloopMood.Sleepy -> "sleepy"
        BloopMood.Waking -> "waking up"
        BloopMood.Focused -> "focused and walking"
        BloopMood.Cheering -> "cheering"
        BloopMood.Celebrating -> "celebrating"
        BloopMood.Worried -> "a little worried about an overdue task"
        BloopMood.Night -> "cozy and sleepy for the night"
    }
}

