package com.tanix.tizenlauncher

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.KeyEvent
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.LinearSmoothScroller
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var rvDock: RecyclerView
    private lateinit var rvPreview: RecyclerView
    private lateinit var previewBar: View
    private lateinit var tvPreviewTitle: TextView
    private lateinit var tvClock: TextView
    private lateinit var tvDate: TextView
    private lateinit var quickActionsContainer: LinearLayout

    private lateinit var dockAdapter: DockAdapter
    private lateinit var allAppsOverlay: AllAppsOverlay
    private lateinit var packageReceiver: PackageReceiver

    private val handler = Handler(Looper.getMainLooper())
    private var currentPreviewPackage: String? = null

    private val clockRunnable = object : Runnable {
        override fun run() {
            updateClock()
            handler.postDelayed(this, 1000 * 15)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        rvDock = findViewById(R.id.rvDock)
        rvPreview = findViewById(R.id.rvPreview)
        previewBar = findViewById(R.id.previewBar)
        tvPreviewTitle = findViewById(R.id.tvPreviewTitle)
        tvClock = findViewById(R.id.tvClock)
        tvDate = findViewById(R.id.tvDate)
        quickActionsContainer = findViewById(R.id.quickActionsContainer)

        setupQuickActions()
        setupDock()
        setupPreviewBar()
        setupAllAppsOverlay()
        setupPackageReceiver()

        handler.post(clockRunnable)
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacksAndMessages(null)
        unregisterReceiver(packageReceiver)
    }

    private fun updateClock() {
        val now = Date()
        tvClock.text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(now)
        tvDate.text = SimpleDateFormat("d MMMM, EEEE", Locale.getDefault()).format(now)
    }

    private fun setupQuickActions() {
        val actions = listOf(
            Triple(getString(R.string.action_search), R.drawable.ic_search) { openSearch() },
            Triple(getString(R.string.action_inputs), R.drawable.ic_inputs) { openInputs() },
            Triple(getString(R.string.action_settings), R.drawable.ic_settings) { openAndroidSettings() },
            Triple(getString(R.string.action_all_apps), R.drawable.ic_apps_grid) { allAppsOverlay.open() }
        )

        actions.forEach { (label, iconRes, action) ->
            val view = layoutInflater.inflate(R.layout.item_quick_action, quickActionsContainer, false)
            view.findViewById<ImageView>(R.id.ivQuickIcon).setImageResource(iconRes)
            view.findViewById<TextView>(R.id.tvQuickLabel).text = label

            view.setOnFocusChangeListener { v, hasFocus ->
                FocusAnimator.animateFocus(v, hasFocus)
                if (hasFocus) hidePreviewBar()
            }
            view.setOnClickListener { action() }
            quickActionsContainer.addView(view)
        }
    }

    private fun openSearch() {
        try {
            startActivity(Intent(Intent.ACTION_WEB_SEARCH))
        } catch (e: Exception) {
            Toast.makeText(this, "Поиск не установлен", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openInputs() {
        Toast.makeText(this, "Переключение входов (HDMI)", Toast.LENGTH_SHORT).show()
    }

    private fun openAndroidSettings() {
        startActivity(Intent(Settings.ACTION_SETTINGS))
    }

    private fun setupDock() {
        val lm = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        rvDock.layoutManager = lm
        rvDock.setHasFixedSize(true)
        rvDock.itemAnimator = null

        val favoritePackages = FavoritesManager.getFavorites(this)
        val allApps = AppRepository.getAllApps(this)

        val dockApps = if (favoritePackages.isEmpty()) {
            // При первом запуске закрепляем первые 7 установленных приложений
            val initial = allApps.take(7)
            FavoritesManager.saveFavorites(this, initial.map { it.packageName })
            initial.toMutableList()
        } else {
            favoritePackages.mapNotNull { pkg -> allApps.find { it.packageName == pkg } }.toMutableList()
        }

        dockAdapter = DockAdapter(
            items = dockApps,
            onFocusApp = { app, view -> onDockItemFocused(app, view) },
            onLaunch = { app -> AppRepository.launchApp(this, app) },
            onLongClick = { app, pos, view -> showTileMenu(app, pos, view) },
            onUpPressed = { moveFocusToPreview() }
        )

        dockAdapter.onOrderChanged = { newOrder ->
            FavoritesManager.saveFavorites(this, newOrder)
        }

        rvDock.adapter = dockAdapter
        rvDock.post { rvDock.getChildAt(0)?.requestFocus() }
    }

    private fun onDockItemFocused(app: AppInfo, view: View) {
        val position = rvDock.getChildAdapterPosition(view)
        if (position != RecyclerView.NO_POSITION) {
            centerDockItem(position)
        }
        showPreviewBar(app)
    }

    private fun centerDockItem(position: Int) {
        val lm = rvDock.layoutManager as LinearLayoutManager
        val smoothScroller = object : LinearSmoothScroller(this) {
            override fun calculateDtToFit(
                viewStart: Int, viewEnd: Int, boxStart: Int, boxEnd: Int, snapPreference: Int
            ): Int {
                return (boxStart + (boxEnd - boxStart) / 2) - (viewStart + (viewEnd - viewStart) / 2)
            }

            override fun calculateSpeedPerPixel(displayMetrics: android.util.DisplayMetrics): Float {
                return 65f / displayMetrics.densityDpi
            }
        }
        smoothScroller.targetPosition = position
        lm.startSmoothScroll(smoothScroller)
    }

    private fun showTileMenu(app: AppInfo, position: Int, view: View) {
        TileContextMenu(
            context = this,
            app = app,
            position = position,
            onMove = { pos ->
                dockAdapter.dragModePosition = pos
                Toast.makeText(this, getString(R.string.move_hint), Toast.LENGTH_SHORT).show()
                view.requestFocus()
            },
            onUnpin = { pos ->
                FavoritesManager.removeFavorite(this, app.packageName)
                dockAdapter.removeAt(pos)
            },
            onAppInfo = { pkg ->
                AppRepository.openAppInfo(this, pkg)
            }
        ).show()
    }

    private fun setupPreviewBar() {
        rvPreview.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        rvPreview.itemAnimator = null
    }

    private fun showPreviewBar(app: AppInfo) {
        // Проверяем наличие каналов TV Provider или используем превью по умолчанию
        var items = TvChannelsRepository.getPreviewProgramsForPackage(this, app.packageName)
        if (items.isEmpty()) {
            items = when {
                app.packageName.contains("youtube") -> listOf("Тренды", "Подписки", "История", "Музыка")
                app.packageName.contains("kinopoisk") -> listOf("Продолжить просмотр", "Новинки кино", "Популярные сериалы")
                app.packageName.contains("browser") || app.packageName.contains("chrome") -> listOf("Закладки", "История", "Новая вкладка")
                else -> emptyList()
            }
        }

        if (items.isEmpty()) {
            hidePreviewBar()
            return
        }

        if (currentPreviewPackage == app.packageName && previewBar.visibility == View.VISIBLE) return
        currentPreviewPackage = app.packageName

        tvPreviewTitle.text = "${app.label} — Рекомендации"
        rvPreview.adapter = PreviewAdapter(items) { selectedTitle ->
            AppRepository.launchApp(this, app)
        }

        if (previewBar.visibility != View.VISIBLE) {
            previewBar.visibility = View.VISIBLE
            previewBar.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(220)
                .setInterpolator(DecelerateInterpolator())
                .start()
        }
    }

    private fun hidePreviewBar() {
        if (previewBar.visibility != View.VISIBLE) return
        currentPreviewPackage = null
        previewBar.animate()
            .alpha(0f)
            .translationY(40f)
            .setDuration(180)
            .withEndAction { previewBar.visibility = View.INVISIBLE }
            .start()
    }

    private fun moveFocusToPreview(): Boolean {
        if (previewBar.visibility == View.VISIBLE && rvPreview.childCount > 0) {
            rvPreview.getChildAt(0).requestFocus()
            return true
        }
        return false
    }

    private fun setupAllAppsOverlay() {
        val overlayRoot = findViewById<View>(R.id.allAppsRoot)
        val overlayRecycler = findViewById<RecyclerView>(R.id.rvAllApps)

        allAppsOverlay = AllAppsOverlay(overlayRoot, overlayRecycler, this)
        allAppsOverlay.onAppLaunched = { app ->
            AppRepository.launchApp(this, app)
        }
        allAppsOverlay.onPinRequested = { app ->
            FavoritesManager.addFavorite(this, app.packageName)
            refreshDock()
            Toast.makeText(this, getString(R.string.pinned_toast, app.label), Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupPackageReceiver() {
        packageReceiver = PackageReceiver { refreshDock() }
        registerReceiver(packageReceiver, PackageReceiver.createFilter())
    }

    private fun refreshDock() {
        val favoritePackages = FavoritesManager.getFavorites(this)
        val allApps = AppRepository.getAllApps(this)
        val dockApps = favoritePackages.mapNotNull { pkg -> allApps.find { it.packageName == pkg } }
        dockAdapter.submitList(dockApps)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            val focused = currentFocus
            if (focused != null && rvPreview.indexOfChild(focused) != -1 &&
                event.keyCode == KeyEvent.KEYCODE_DPAD_DOWN) {
                rvDock.getChildAt(0)?.requestFocus()
                return true
            }
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onBackPressed() {
        if (allAppsOverlay.isShowing()) {
            allAppsOverlay.close()
            rvDock.requestFocus()
            return
        }
        if (dockAdapter.dragModePosition != RecyclerView.NO_POSITION) {
            dockAdapter.dragModePosition = RecyclerView.NO_POSITION
            return
        }
        // Не выходим из лаунчера
    }
}
