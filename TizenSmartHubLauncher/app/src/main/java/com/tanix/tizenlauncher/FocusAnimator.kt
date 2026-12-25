package com.tanix.tizenlauncher

import android.view.View
import android.view.animation.OvershootInterpolator

object FocusAnimator {
    private const val SCALE_FOCUSED = 1.14f
    private const val SCALE_NORMAL = 1.0f
    private const val DURATION = 180L

    fun animateFocus(view: View, focused: Boolean) {
        view.animate().cancel()
        val scale = if (focused) SCALE_FOCUSED else SCALE_NORMAL

        view.animate()
            .scaleX(scale)
            .scaleY(scale)
            .setDuration(DURATION)
            .setInterpolator(OvershootInterpolator(1.2f))
            .start()

        if (focused) {
            view.bringToFront()
            (view.parent as? View)?.invalidate()
        }
    }
}
