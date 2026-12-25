package com.tanix.tizenlauncher

import android.graphics.Color
import android.view.Gravity
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class PreviewAdapter(
    private val items: List<String>,
    private val onClick: (String) -> Unit
) : RecyclerView.Adapter<PreviewAdapter.VH>() {

    inner class VH(val textView: TextView) : RecyclerView.ViewHolder(textView)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val tv = TextView(parent.context).apply {
            layoutParams = ViewGroup.MarginLayoutParams(240, ViewGroup.LayoutParams.MATCH_PARENT).apply {
                setMargins(8, 6, 8, 6)
            }
            setBackgroundResource(R.drawable.tile_focus_selector)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            isFocusable = true
            setPadding(20, 8, 20, 8)
            textSize = 14f
        }
        return VH(tv)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = items[position]
        holder.textView.text = item
        holder.textView.setOnFocusChangeListener { v, hasFocus ->
            FocusAnimator.animateFocus(v, hasFocus)
        }
        holder.textView.setOnClickListener { onClick(item) }
    }

    override fun getItemCount(): Int = items.size
}
