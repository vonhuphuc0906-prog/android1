package com.example.doan1.activity

import android.content.Context
import androidx.core.content.edit

object FavoriteManager {
    private const val PREF = "Favorites"

    private fun key(userId: Int) = "IDS_$userId"

    fun getIds(context: Context, userId: Int): Set<Int> {
        val prefs = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        return prefs.getStringSet(key(userId), emptySet())!!
            .mapNotNull { it.toIntOrNull() }
            .toSet()
    }

    fun isFavorite(context: Context, userId: Int, foodId: Int): Boolean =
        getIds(context, userId).contains(foodId)

    fun toggle(context: Context, userId: Int, foodId: Int): Boolean {
        val ids = getIds(context, userId).map { it.toString() }.toMutableSet()
        val id = foodId.toString()
        val nowFavorite = if (ids.contains(id)) {
            ids.remove(id)
            false
        } else {
            ids.add(id)
            true
        }
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit {
            putStringSet(key(userId), ids)
        }
        return nowFavorite
    }
}
