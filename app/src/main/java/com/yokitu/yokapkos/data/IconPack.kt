package com.yokitu.yokapkos.data

import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import org.xmlpull.v1.XmlPullParser

/**
 * 图标包：读 ADW / Nova 那一套 appfilter.xml，把包名+类名映射到主题里的 drawable。
 * 找不到就返回 null，调用方退回系统图标。
 */
object IconPack {

    data class Pack(val pkg: String, val label: String)

    private const val ICON_PX = 144

    private val mapCache = HashMap<String, String>()
    private val iconCache = HashMap<String, ImageBitmap?>()

    fun installed(context: Context): List<Pack> {
        val pm = context.packageManager
        val intent = Intent("org.adw.launcher.THEMES")
        val list = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(intent, android.content.pm.PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, 0)
            }
        }.getOrDefault(emptyList())
        return list.mapNotNull { ri ->
            val pkg = ri.activityInfo?.packageName ?: return@mapNotNull null
            Pack(pkg, runCatching { ri.loadLabel(pm).toString() }.getOrDefault(pkg))
        }.distinctBy { it.pkg }
    }

    fun iconFor(context: Context, pack: String, pkg: String, cls: String?): ImageBitmap? {
        if (pack.isEmpty()) return null
        val key = pack + "|" + pkg + "/" + (cls ?: "")
        iconCache[key]?.let { return it }
        if (iconCache.containsKey(key)) return null
        val image = runCatching { resolve(context, pack, pkg, cls) }.getOrNull()
        iconCache[key] = image
        return image
    }

    private fun resolve(context: Context, pack: String, pkg: String, cls: String?): ImageBitmap? {
        val res = context.packageManager.getResourcesForApplication(pack)
        val key = pack + "|" + pkg + "/" + (cls ?: "")
        val name = mapCache.getOrPut(key) { lookupName(res, pack, pkg, cls) ?: "" }
        if (name.isEmpty()) return null
        val id = res.getIdentifier(name, "drawable", pack)
        if (id == 0) return null
        val drawable = res.getDrawable(id, null)
        return toImage(drawable)
    }

    /** 在 appfilter.xml 里找这个组件；component 形如 ComponentInfo{pkg/包类全名} */
    private fun lookupName(res: Resources, pack: String, pkg: String, cls: String?): String? {
        val id = res.getIdentifier("appfilter", "xml", pack)
        if (id == 0) return null
        val parser = res.getXml(id)
        val wantFull = if (cls == null) null else pkg + "/" + cls
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG && parser.name == "item") {
                val component = parser.getAttributeValue(null, "component")
                val drawable = parser.getAttributeValue(null, "drawable")
                if (component != null && drawable != null) {
                    val plain = component.removePrefix("ComponentInfo{").removeSuffix("}")
                    val hit = plain == pkg || (wantFull != null && (plain == wantFull || plain.startsWith(pkg + "/")))
                    if (hit) return drawable
                }
            }
            event = parser.next()
        }
        return null
    }

    private fun toImage(drawable: Drawable?): ImageBitmap? = runCatching {
        if (drawable == null) return null
        if (drawable is BitmapDrawable) {
            val raw = drawable.bitmap
            if (raw != null && raw.width in 1..ICON_PX && raw.height in 1..ICON_PX) {
                return raw.asImageBitmap()
            }
        }
        val bmp = Bitmap.createBitmap(ICON_PX, ICON_PX, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, ICON_PX, ICON_PX)
        drawable.draw(canvas)
        bmp.asImageBitmap()
    }.getOrNull()
}
