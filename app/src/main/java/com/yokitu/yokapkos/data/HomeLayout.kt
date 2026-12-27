package com.yokitu.yokapkos.data

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** 主页上的一个文件夹 */
@Serializable
data class HomeFolder(
    val id: String,
    val name: String,
    val pkgs: List<String> = emptyList(),
)

/** 主页网格里的一格：要么是个应用，要么是个文件夹 */
@Serializable
data class HomeItem(
    val pkg: String? = null,
    val folderId: String? = null,
)

/**
 * 主页布局：网格、Dock、文件夹、行列数、图标包、小部件 id。
 * 全部存本地 SharedPreferences，一个 JSON 搞定。
 */
@Serializable
data class HomeLayout(
    val grid: List<HomeItem> = emptyList(),
    val dock: List<String> = emptyList(),
    val folders: List<HomeFolder> = emptyList(),
    val columns: Int = 5,
    val rows: Int = 4,
    val iconPack: String = "",
    val widgets: List<Int> = emptyList(),
)

object HomeLayoutStore {

    private const val PREFS = "yok_home"
    private const val KEY = "layout"

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun load(context: Context): HomeLayout {
        val sp = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val raw = sp.getString(KEY, null)
        if (raw.isNullOrBlank()) return HomeLayout()
        return runCatching { json.decodeFromString(HomeLayout.serializer(), raw) }
            .getOrDefault(HomeLayout())
    }

    fun save(context: Context, layout: HomeLayout) {
        val sp = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        runCatching {
            sp.edit().putString(KEY, json.encodeToString(HomeLayout.serializer(), layout)).apply()
        }
    }

    fun clear(context: Context) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().clear().apply()
    }

    fun folder(layout: HomeLayout, id: String?): HomeFolder? =
        layout.folders.firstOrNull { it.id == id }

    fun inFolder(layout: HomeLayout, pkg: String): HomeFolder? =
        layout.folders.firstOrNull { it.pkgs.contains(pkg) }

    /** 把包加进网格（已经在网格、Dock、任一文件夹里就不重复加） */
    fun addToGrid(layout: HomeLayout, pkg: String): HomeLayout {
        if (layout.grid.any { it.pkg == pkg }) return layout
        if (layout.dock.contains(pkg)) return layout
        if (inFolder(layout, pkg) != null) return layout
        return layout.copy(grid = layout.grid + HomeItem(pkg = pkg))
    }

    fun newFolder(layout: HomeLayout, name: String, first: String?): HomeLayout {
        val id = "f" + System.currentTimeMillis().toString(36)
        val pkgs = if (first.isNullOrBlank()) emptyList() else listOf(first)
        val folder = HomeFolder(id = id, name = name, pkgs = pkgs)
        return layout.copy(
            folders = layout.folders + folder,
            grid = layout.grid.filterNot { first != null && it.pkg == first } + HomeItem(folderId = id),
            dock = if (first == null) layout.dock else layout.dock - first,
        )
    }

    fun moveIntoFolder(layout: HomeLayout, pkg: String, folderId: String): HomeLayout {
        val target = layout.folders.firstOrNull { it.id == folderId } ?: return layout
        val cleaned = layout.folders.map { f ->
            if (f.id == (target.id)) f.copy(pkgs = f.pkgs + pkg) else f.copy(pkgs = f.pkgs - pkg)
        }
        return layout.copy(
            folders = cleaned,
            grid = layout.grid.filterNot { it.pkg == pkg },
        )
    }

    fun removeFromFolder(layout: HomeLayout, pkg: String, folderId: String): HomeLayout {
        return layout.copy(
            folders = layout.folders.map { f ->
                if (f.id == folderId) f.copy(pkgs = f.pkgs - pkg) else f
            },
        )
    }

    fun deleteFolder(layout: HomeLayout, folderId: String): HomeLayout {
        val folder = layout.folders.firstOrNull { it.id == folderId } ?: return layout
        return layout.copy(
            folders = layout.folders.filterNot { it.id == folderId },
            grid = layout.grid.filterNot { it.folderId == folderId } +
                folder.pkgs.map { HomeItem(pkg = it) },
        )
    }

    fun removeGridItem(layout: HomeLayout, item: HomeItem): HomeLayout {
        return layout.copy(grid = layout.grid.filterNot { it == item })
    }

    fun moveGrid(layout: HomeLayout, from: Int, to: Int): HomeLayout {
        if (from !in layout.grid.indices || to !in layout.grid.indices) return layout
        val list = layout.grid.toMutableList()
        val moved = list.removeAt(from)
        list.add(to, moved)
        return layout.copy(grid = list)
    }

    fun toggleDock(layout: HomeLayout, pkg: String): HomeLayout {
        val dock = layout.dock.toMutableList()
        if (dock.contains(pkg)) {
            dock.remove(pkg)
        } else {
            dock.add(pkg)
            if (dock.size > 5) dock.removeAt(0)
        }
        return layout.copy(
            dock = dock,
            grid = layout.grid.filterNot { it.pkg == pkg },
        )
    }

    fun moveDock(layout: HomeLayout, from: Int, to: Int): HomeLayout {
        if (from !in layout.dock.indices || to !in layout.dock.indices) return layout
        val list = layout.dock.toMutableList()
        val moved = list.removeAt(from)
        list.add(to, moved)
        return layout.copy(dock = list)
    }
}
