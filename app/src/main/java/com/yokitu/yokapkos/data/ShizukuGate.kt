package com.yokitu.yokapkos.data

import android.content.Context

/** 「允许角色使用 Shizuku」只需存一个开关，不扰动 AppSettings 的签名 */
object ShizukuGate {

    private const val PREFS = "yok_flags"
    private const val KEY = "allow_shizuku"

    fun allowed(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY, false)

    fun setAllowed(context: Context, on: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY, on).apply()
    }
}
