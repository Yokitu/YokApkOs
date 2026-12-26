package com.yokitu.yokapkos.data

import android.content.Context

/** 启动密码：4~16 位 PIN / 字母数字混用 / 3×3 图案。Tiyorium 不读这个。 */
object LockStore {

    private const val PREFS = "yok_lock"
    private const val KEY_STYLE = "style"
    private const val KEY_SECRET = "secret"

    const val STYLE_NONE = 0
    const val STYLE_PIN = 1
    const val STYLE_ALNUM = 2
    const val STYLE_PATTERN = 3

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun style(context: Context): Int = prefs(context).getInt(KEY_STYLE, STYLE_NONE)

    fun secret(context: Context): String = prefs(context).getString(KEY_SECRET, "").orEmpty()

    fun enabled(context: Context): Boolean = style(context) != STYLE_NONE && secret(context).isNotEmpty()

    fun save(context: Context, style: Int, value: String) {
        prefs(context).edit().putInt(KEY_STYLE, style).putString(KEY_SECRET, value).apply()
    }

    fun clear(context: Context) {
        prefs(context).edit().clear().apply()
    }

    fun verify(context: Context, input: String): Boolean = input == secret(context)

    fun styleName(style: Int): String = when (style) {
        STYLE_PIN -> "数字 PIN（4~16 位）"
        STYLE_ALNUM -> "字母数字混用"
        STYLE_PATTERN -> "3×3 图案"
        else -> "未设置"
    }
}
