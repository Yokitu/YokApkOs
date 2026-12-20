package com.yokitu.yokapkos.ui.theme

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlin.math.max

/**
 * 从壁纸/图片里取一个「能当主题色」的颜色，返回 #RRGGBB；取不到返回 null。
 * 做法：缩小采样 -> 按色相分 12 个桶 -> 取像素最多的桶 -> 求平均 -> 抬饱和度。
 */
fun extractSeedColor(context: Context, uri: Uri): String? {
    val bitmap = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val longest = max(bounds.outWidth, bounds.outHeight)
        if (longest <= 0) return null
        var sample = 1
        while (longest / sample > 120) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
    }.getOrNull() ?: return null

    val w = bitmap.width
    val h = bitmap.height
    if (w <= 0 || h <= 0) return null

    val stepX = max(1, w / 64)
    val stepY = max(1, h / 64)
    val buckets = DoubleArray(12)
    val hsv = FloatArray(3)

    var y = 0
    while (y < h) {
        var x = 0
        while (x < w) {
            val px = bitmap.getPixel(x, y)
            android.graphics.Color.colorToHSV(px, hsv)
            if (hsv[1] > 0.22f && hsv[2] > 0.12f) {
                val bucket = (hsv[0] / 30f).toInt().coerceIn(0, 11)
                buckets[bucket] += 1.0
            }
            x += stepX
        }
        y += stepY
    }

    var best = 0
    for (i in 1 until 12) if (buckets[i] > buckets[best]) best = i

    var r = 0.0
    var g = 0.0
    var b = 0.0
    var n = 0
    val hsv2 = FloatArray(3)
    y = 0
    while (y < h) {
        var x = 0
        while (x < w) {
            val px = bitmap.getPixel(x, y)
            android.graphics.Color.colorToHSV(px, hsv2)
            val bucket = (hsv2[0] / 30f).toInt().coerceIn(0, 11)
            val matched = buckets[best] <= 0.0 || bucket == best
            if (matched && hsv2[1] > 0.12f && hsv2[2] > 0.10f) {
                r += android.graphics.Color.red(px).toDouble()
                g += android.graphics.Color.green(px).toDouble()
                b += android.graphics.Color.blue(px).toDouble()
                n += 1
            }
            x += stepX
        }
        y += stepY
    }

    if (n == 0) return null
    val avg = Color(
        (r / n).toInt().coerceIn(0, 255),
        (g / n).toInt().coerceIn(0, 255),
        (b / n).toInt().coerceIn(0, 255),
    )

    val finalHsv = FloatArray(3)
    android.graphics.Color.colorToHSV(avg.toArgb(), finalHsv)
    finalHsv[1] = finalHsv[1].coerceAtLeast(0.35f)
    finalHsv[2] = finalHsv[2].coerceIn(0.35f, 0.85f)
    return colorToHex(Color(android.graphics.Color.HSVToColor(finalHsv)))
}
