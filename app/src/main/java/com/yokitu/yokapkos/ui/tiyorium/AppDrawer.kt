package com.yokitu.yokapkos.ui.tiyorium

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yokitu.yokapkos.data.AppEntry
import com.yokitu.yokapkos.data.AppIndex
import com.yokitu.yokapkos.data.LauncherStore
import com.yokitu.yokapkos.ui.components.TvMenuDialog
import com.yokitu.yokapkos.ui.components.menuKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 应用抽屉：按首字分组、可搜名字或包名。
 * 手机点一下就开、长按出菜单；电视方向键选、按菜单键出整页菜单。
 * 传了 onAdd 就是「往主页加东西」模式：点一下加进网格，长按能选放进 Dock 或新建文件夹。
 */
@Composable
fun AppDrawer(
    onClose: () -> Unit,
    iconPack: String = "",
    onAdd: ((AppEntry, String) -> Unit)? = null,
) {
    val context = LocalContext.current
    var all by remember { mutableStateOf(AppIndex.cached().orEmpty()) }
    var loading by remember { mutableStateOf(all.isEmpty()) }
    var query by remember { mutableStateOf("") }
    var reload by remember { mutableIntStateOf(0) }
    var menu by remember { mutableStateOf(false) }
    var picked by remember { mutableStateOf<AppEntry?>(null) }

    val uninstaller = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { reload++ }

    LaunchedEffect(reload, iconPack) {
        loading = true
        all = withContext(Dispatchers.IO) {
            AppIndex.load(context, iconPack = iconPack, force = reload > 0)
        }
        loading = false
    }

    val shown = remember(all, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) all
        else all.filter {
            it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
        }
    }
    val groups = remember(shown) { AppIndex.group(shown) }

    fun launch(entry: AppEntry) {
        if (onAdd != null) {
            onAdd(entry, "grid")
            return
        }
        LauncherStore.bump(context, entry.packageName)
        if (AppIndex.open(context, entry.packageName)) {
            onClose()
        } else {
            Toast.makeText(context, entry.label + " 打不开，可能被系统限制了", Toast.LENGTH_SHORT).show()
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxSize().menuKey { menu = true },
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            Spacer(modifier = Modifier.height(28.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (onAdd != null) "加到主页" else "全部应用", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (loading) "读着…" else shown.size.toString() + " 个",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.weight(1f))
                TextButton(onClick = onClose) { Text("关掉") }
            }

            if (onAdd != null) {
                Text(
                    text = "点一下加进网格；长按可以放进 Dock 或新建文件夹。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                label = { Text("搜名字或包名") },
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(10.dp))

            if (loading) {
                Box(modifier = Modifier.fillMaxWidth().padding(top = 48.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(modifier = Modifier.size(36.dp), strokeWidth = 3.dp)
                }
            } else if (shown.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = if (query.isBlank()) "这台机器上没找到别的应用" else "没搜到，换个词试试",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 78.dp),
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 32.dp),
                ) {
                    groups.forEach { group ->
                        item(span = { GridItemSpan(maxLineSpan) }, key = "h_" + group.first) {
                            Text(
                                text = group.first,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
                            )
                        }
                        items(group.second, key = { it.packageName }) { entry ->
                            AppCell(
                                entry = entry,
                                onClick = { launch(entry) },
                                onLongClick = { picked = entry },
                            )
                        }
                    }
                }
            }
        }
    }

    if (menu) {
        TvMenuDialog(
            title = "应用抽屉",
            items = listOf(
                "清空搜索" to { query = "" },
                "刷新应用列表" to { reload++ },
                "关掉抽屉" to onClose,
            ),
            onDismiss = { menu = false },
        )
    }

    picked?.let { entry ->
        val items = mutableListOf<Pair<String, () -> Unit>>()
        if (onAdd == null) {
            items += "打开" to { launch(entry) }
        } else {
            items += "加进网格" to { onAdd(entry, "grid") }
            items += "放进 Dock" to { onAdd(entry, "dock") }
            items += "新建文件夹并放入" to { onAdd(entry, "folder") }
        }
        items += "应用信息" to {
            runCatching { context.startActivity(AppIndex.detailsIntent(entry.packageName)) }
        }
        items += "卸载" to {
            runCatching { uninstaller.launch(AppIndex.uninstallIntent(entry.packageName)) }
        }
        if (onAdd == null) {
            items += "从常用里去掉" to { LauncherStore.forget(context, entry.packageName) }
        }
        TvMenuDialog(
            title = entry.label,
            items = items,
            onDismiss = { picked = null },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppCell(entry: AppEntry, onClick: () -> Unit, onLongClick: () -> Unit) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(vertical = 6.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AppIcon(entry.icon, entry.label)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = entry.label,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun AppIcon(icon: ImageBitmap?, label: String, size: Dp = 44.dp) {
    if (icon != null) {
        Image(
            bitmap = icon,
            contentDescription = label,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(size),
        )
    } else {
        Box(
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Text(label.take(1), style = MaterialTheme.typography.titleMedium)
        }
    }
}

/** Dock 里的一格 */
@Composable
fun DockIcon(entry: AppEntry, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = Color.Transparent,
        shape = RoundedCornerShape(14.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(4.dp).width(46.dp),
        ) {
            AppIcon(entry.icon, entry.label, size = 34.dp)
        }
    }
}
