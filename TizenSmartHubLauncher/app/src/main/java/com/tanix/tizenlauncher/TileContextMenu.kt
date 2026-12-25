package com.tanix.tizenlauncher

import android.app.Dialog
import android.content.Context
import android.view.Window
import android.widget.Button
import android.widget.TextView

class TileContextMenu(
    context: Context,
    private val app: AppInfo,
    private val position: Int,
    private val onMove: (Int) -> Unit,
    private val onUnpin: (Int) -> Unit,
    private val onAppInfo: (String) -> Unit
) {
    private val dialog = Dialog(context, android.R.style.Theme_Translucent_NoTitleBar)

    fun show() {
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(R.layout.dialog_tile_context_menu)
        dialog.setCancelable(true)

        dialog.findViewById<TextView>(R.id.tvMenuTitle).text = app.label

        dialog.findViewById<Button>(R.id.btnMove).setOnClickListener {
            dialog.dismiss()
            onMove(position)
        }
        dialog.findViewById<Button>(R.id.btnUnpin).setOnClickListener {
            dialog.dismiss()
            onUnpin(position)
        }
        dialog.findViewById<Button>(R.id.btnAppInfo).setOnClickListener {
            dialog.dismiss()
            onAppInfo(app.packageName)
        }
        dialog.findViewById<Button>(R.id.btnCancel).setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
        dialog.findViewById<Button>(R.id.btnMove).requestFocus()
    }
}
