package com.tanix.tizenlauncher

import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class DockAdapter(
    private val items: MutableList<AppInfo>,
    private val onFocusApp: (AppInfo, View) -> Unit,
    private val onLaunch: (AppInfo) -> Unit,
    private val onLongClick: (AppInfo, Int, View) -> Unit,
    private val onUpPressed: () -> Boolean
) : RecyclerView.Adapter<DockAdapter.VH>() {

    var dragModePosition: Int = RecyclerView.NO_POSITION
        set(value) {
            val old = field
            field = value
            if (old != RecyclerView.NO_POSITION) notifyItemChanged(old)
            if (value != RecyclerView.NO_POSITION) notifyItemChanged(value)
        }

    var onOrderChanged: ((List<String>) -> Unit)? = null

    inner class VH(view: View) : RecyclerView.ViewHolder(view) {
        val icon: ImageView = view.findViewById(R.id.ivIcon)
        val label: TextView = view.findViewById(R.id.tvLabel)
        val root: View = view.findViewById(R.id.tileRoot)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_dock_app, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = items[position]
        holder.icon.setImageDrawable(item.icon)
        holder.label.text = item.label

        val isDrag = (position == dragModePosition)
        holder.root.setBackgroundResource(
            if (isDrag) R.drawable.bg_tile_drag_mode else R.drawable.tile_focus_selector
        )

        holder.root.setOnFocusChangeListener { v, hasFocus ->
            FocusAnimator.animateFocus(v, hasFocus)
            if (hasFocus) onFocusApp(item, v)
        }

        holder.root.setOnClickListener {
            if (dragModePosition != RecyclerView.NO_POSITION) {
                dragModePosition = RecyclerView.NO_POSITION
            } else {
                onLaunch(item)
            }
        }

        holder.root.setOnLongClickListener {
            onLongClick(item, holder.adapterPosition, holder.root)
            true
        }

        holder.root.setOnKeyListener { _, keyCode, event ->
            if (event.action != KeyEvent.ACTION_DOWN) return@setOnKeyListener false

            if (dragModePosition == holder.adapterPosition) {
                when (keyCode) {
                    KeyEvent.KEYCODE_DPAD_LEFT -> {
                        moveItem(holder.adapterPosition, holder.adapterPosition - 1)
                        return@setOnKeyListener true
                    }
                    KeyEvent.KEYCODE_DPAD_RIGHT -> {
                        moveItem(holder.adapterPosition, holder.adapterPosition + 1)
                        return@setOnKeyListener true
                    }
                    KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                        dragModePosition = RecyclerView.NO_POSITION
                        return@setOnKeyListener true
                    }
                }
            } else if (keyCode == KeyEvent.KEYCODE_DPAD_UP) {
                return@setOnKeyListener onUpPressed()
            }
            false
        }
    }

    private fun moveItem(from: Int, to: Int) {
        if (to < 0 || to >= items.size) return
        val item = items.removeAt(from)
        items.add(to, item)
        notifyItemMoved(from, to)
        dragModePosition = to
        onOrderChanged?.invoke(items.map { it.packageName })
    }

    fun removeAt(position: Int) {
        if (position in items.indices) {
            items.removeAt(position)
            notifyItemRemoved(position)
            onOrderChanged?.invoke(items.map { it.packageName })
        }
    }

    fun submitList(newItems: List<AppInfo>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    override fun getItemCount() = items.size
}
