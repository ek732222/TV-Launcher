package com.tanix.tizenlauncher

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.content.Context
import android.view.View
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView

class AllAppsOverlay(
    private val rootView: View,
    private val recyclerView: RecyclerView,
    private val context: Context
) {
    var onPinRequested: ((AppInfo) -> Unit)? = null
    var onAppLaunched: ((AppInfo) -> Unit)? = null

    private var isOpen = false

    init {
        recyclerView.layoutManager = GridLayoutManager(context, 6)
        recyclerView.setHasFixedSize(true)
    }

    fun isShowing(): Boolean = isOpen

    fun open() {
        val apps = AppRepository.getAllApps(context)
        val adapter = AllAppsAdapter(
            apps,
            onClick = { app ->
                onAppLaunched?.invoke(app)
                close()
            },
            onLongClick = { app ->
                onPinRequested?.invoke(app)
            }
        )
        recyclerView.adapter = adapter

        rootView.visibility = View.VISIBLE
        rootView.alpha = 0f
        rootView.scaleX = 0.94f
        rootView.scaleY = 0.94f
        rootView.animate()
            .alpha(1f)
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(220)
            .withEndAction {
                recyclerView.post {
                    recyclerView.getChildAt(0)?.requestFocus()
                }
            }
            .start()
        isOpen = true
    }

    fun close() {
        rootView.animate()
            .alpha(0f)
            .scaleX(0.94f)
            .scaleY(0.94f)
            .setDuration(180)
            .setListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    rootView.visibility = View.GONE
                }
            })
            .start()
        isOpen = false
    }
}
