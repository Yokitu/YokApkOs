package com.yokitu.yokapkos.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.text.Collator
import java.util.Locale

/** 桌面上的一个应用：包名、类名、显示名、图标、分组首字 */
data class AppEntry(
    val packageName: String,
    val label: String,
    val icon: ImageBitmap?,
    val initial: String,
    val className: String? = null,
)

/**
 * 本机已安装的可启动应用。Tiyorium 拿它铺应用抽屉与主页。
 * 枚举需要 QUERY_ALL_PACKAGES（manifest 已声明），否则只能看到被 <queries> 放行的包。
 * 传了 iconPack 就先问图标包要图，没有再用系统图标。
 */
object AppIndex {

    private const val ICON_PX = 144

    @Volatile
    private var cache: List<AppEntry>? = null

    @Volatile
    private var cachePack: String = ""

    fun cached(): List<AppEntry>? = cache

    fun load(context: Context, iconPack: String = "", force: Boolean = false): List<AppEntry> {
        if (!force) {
            cache?.let { if (cachePack == iconPack) return it }
        }
        val pm = context.packageManager
        val main = Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(main, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(main, 0)
            }
        }.getOrDefault(emptyList())

        val self = context.packageName
        val list = resolved.mapNotNull { ri ->
            val info = ri.activityInfo ?: return@mapNotNull null
            val pkg = info.packageName ?: return@mapNotNull null
            if (pkg == self) return@mapNotNull null
            val cls = info.name
            val label = runCatching { ri.loadLabel(pm).toString() }.getOrDefault(pkg)
            val packIcon = if (iconPack.isEmpty()) null else IconPack.iconFor(context, iconPack, pkg, cls)
            AppEntry(
                packageName = pkg,
                label = label,
                icon = packIcon ?: toImage(ri.loadIcon(pm)),
                initial = initialOf(label),
                className = cls,
            )
        }.distinctBy { it.packageName }.toMutableList()

        val collator = Collator.getInstance(Locale.CHINA)
        list.sortWith(compareBy(collator) { it.label })
        cache = list
        cachePack = iconPack
        return list
    }

    /** 按首字分组，保持传入列表的顺序（load 已按中文排序） */
    fun group(entries: List<AppEntry>): List<Pair<String, List<AppEntry>>> {
        val map = LinkedHashMap<String, MutableList<AppEntry>>()
        entries.forEach { e -> map.getOrPut(e.initial) { mutableListOf() }.add(e) }
        return map.map { it.key to it.value.toList() }
    }

    fun open(context: Context, pkg: String): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(pkg) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        return runCatching { context.startActivity(intent) }.isSuccess
    }

    fun detailsIntent(pkg: String): Intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", pkg, null),
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun uninstallIntent(pkg: String): Intent = Intent(
        Intent.ACTION_DELETE,
        Uri.fromParts("package", pkg, null),
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    private fun initialOf(label: String): String {
        val text = label.trim()
        if (text.isEmpty()) return "#"
        val c = text[0]
        return when {
            c in 'a'..'z' -> c.uppercaseChar().toString()
            c in 'A'..'Z' -> c.toString()
            c in '0'..'9' -> "#"
            c.isLetter() -> c.toString()
            else -> "#"
        }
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
