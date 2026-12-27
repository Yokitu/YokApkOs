package com.yokitu.yokapkos.ui.tiyorium

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlin.math.max
import kotlin.math.min

/**
 * 把系统壁纸读成一张位图，给 Tiyorium 当背景。
 * 读不到（系统没给、没设壁纸、老 ROM 要权限）就返回 null，调用方退回主题底色。
 */
fun loadWallpaper(context: Context): ImageBitmap? {
    val drawable: Drawable = runCatching {
        val manager = WallpaperManager.getInstance(context.applicationContext)
        manager.peekDrawable() ?: manager.drawable
    }.getOrNull() ?: return null

    val srcW = drawable.intrinsicWidth
    val srcH = drawable.intrinsicHeight
    if (srcW <= 0 || srcH <= 0) return null

    // 壁纸原图常常比屏幕大很多，压到 1440 长边，省内存也够看
    val scale = min(1f, 1440f / max(srcW, srcH).toFloat())
    val w = max(1, (srcW * scale).toInt())
    val h = max(1, (srcH * scale).toInt())

    return runCatching {
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, w, h)
        drawable.draw(canvas)
        bitmap.asImageBitmap()
    }.getOrNull()
}
