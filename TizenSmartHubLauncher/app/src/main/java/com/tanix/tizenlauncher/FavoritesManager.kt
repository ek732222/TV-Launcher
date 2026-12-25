package com.tanix.tizenlauncher

import android.content.Context
import android.content.SharedPreferences

object FavoritesManager {
    private const val PREFS = "tizen_launcher_prefs"
    private const val KEY_ORDER = "favorites_order"
    private const val DELIMITER = ";;"

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun getFavorites(context: Context): MutableList<String> {
        val raw = prefs(context).getString(KEY_ORDER, null) ?: return mutableListOf()
        if (raw.isBlank()) return mutableListOf()
        return raw.split(DELIMITER).toMutableList()
    }

    fun saveFavorites(context: Context, packages: List<String>) {
        val raw = packages.joinToString(DELIMITER)
        prefs(context).edit().putString(KEY_ORDER, raw).apply()
    }

    fun addFavorite(context: Context, packageName: String) {
        val list = getFavorites(context)
        if (!list.contains(packageName)) {
            list.add(packageName)
            saveFavorites(context, list)
        }
    }

    fun removeFavorite(context: Context, packageName: String) {
        val list = getFavorites(context)
        list.remove(packageName)
        saveFavorites(context, list)
    }

    fun isFavorite(context: Context, packageName: String): Boolean =
        getFavorites(context).contains(packageName)
}
