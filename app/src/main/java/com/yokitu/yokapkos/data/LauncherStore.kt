package com.yokitu.yokapkos.data

import android.content.Context

/** 记一下谁被点开得多，Tiyorium 主页就摆这几个 */
object LauncherStore {

    private const val PREFS = "yok_launcher"
    private const val KEY = "n_"

    fun bump(context: Context, pkg: String) {
        val sp = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val next = sp.getInt(KEY + pkg, 0) + 1
        sp.edit().putInt(KEY + pkg, next).apply()
    }

    fun top(context: Context, count: Int): List<String> {
        val sp = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return sp.all.asSequence()
            .filter { it.key.startsWith(KEY) && it.value is Int }
            .map { it.key.removePrefix(KEY) to (it.value as Int) }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }
            .take(count)
            .map { it.first }
            .toList()
    }

    fun forget(context: Context, pkg: String) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().remove(KEY + pkg).apply()
    }

    fun clear(context: Context) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().clear().apply()
    }
}
