package com.yokitu.yokapkos.ui.tiyorium

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yokitu.yokapkos.data.AppEntry
import com.yokitu.yokapkos.data.HomeFolder
import com.yokitu.yokapkos.data.HomeItem
import com.yokitu.yokapkos.data.HomeLayout

/**
 * 主页棋盘：网格 + Dock。编辑模式下每格露出 ✕ 与左右移。
 * 只画布局，数据怎么改由外面决定。
 */
@Composable
fun HomeBoard(
    layout: HomeLayout,
    entries: Map<String, AppEntry>,
    edit: Boolean,
    onOpenApp: (AppEntry) -> Unit,
    onOpenFolder: (HomeFolder) -> Unit,
    onRemoveGrid: (HomeItem) -> Unit,
    onMoveGrid: (Int, Int) -> Unit,
    onRemoveDock: (String) -> Unit,
    onMoveDock: (Int, Int) -> Unit,
) {
    val columns = layout.columns.coerceIn(3, 6)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (edit) 10.dp else 6.dp),
    ) {
        if (layout.grid.isEmpty()) {
            Text(
                text = if (edit) "点「添加应用」往这里摆东西" else "主页还空着，点右上「编辑」或菜单键开始摆",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.outline,
                modifier = Modifier.padding(vertical = 12.dp),
            )
        }

        layout.grid.chunked(columns).forEachIndexed { rowIndex, rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                repeat(columns) { col ->
                    val index = rowIndex * columns + col
                    val item = rowItems.getOrNull(col)
                    Box(modifier = Modifier.weight(1f)) {
                        if (item == null) {
                            Spacer(modifier = Modifier.height(if (edit) 96.dp else 74.dp))
                        } else {
                            HomeCell(
                                item = item,
                                entry = item.pkg?.let { entries[it] },
                                folder = layout.folders.firstOrNull { it.id == item.folderId },
                                entries = entries,
                                edit = edit,
                                onOpen = {
                                    val entry = item.pkg?.let { entries[it] }
                                    if (entry != null) {
                                        onOpenApp(entry)
                                    } else {
                                        layout.folders.firstOrNull { it.id == item.folderId }
                                            ?.let(onOpenFolder)
                                    }
                                },
                                onRemove = { onRemoveGrid(item) },
                                onLeft = { if (index > 0) onMoveGrid(index, index - 1) },
                                onRight = { if (index < layout.grid.lastIndex) onMoveGrid(index, index + 1) },
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(5) { slot ->
                    val pkg = layout.dock.getOrNull(slot)
                    val entry = pkg?.let { entries[it] }
                    Box(modifier = Modifier.weight(1f)) {
                        if (entry == null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(if (edit) 82.dp else 58.dp),
                            )
                        } else {
                            DockCell(
                                entry = entry,
                                edit = edit,
                                onOpen = { onOpenApp(entry) },
                                onRemove = { onRemoveDock(entry.packageName) },
                                onLeft = { if (slot > 0) onMoveDock(slot, slot - 1) },
                                onRight = { if (slot < layout.dock.lastIndex) onMoveDock(slot, slot + 1) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeCell(
    item: HomeItem,
    entry: AppEntry?,
    folder: HomeFolder?,
    entries: Map<String, AppEntry>,
    edit: Boolean,
    onOpen: () -> Unit,
    onRemove: () -> Unit,
    onLeft: () -> Unit,
    onRight: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Box {
            if (folder != null) {
                FolderIcon(folder, entries, onClick = onOpen)
            } else if (entry != null) {
                Surface(
                    onClick = onOpen,
                    color = Color.Transparent,
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(4.dp),
                    ) {
                        AppIcon(entry.icon, entry.label)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = entry.label,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            } else {
                Text(
                    text = "已卸载",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline,
                )
            }

            if (edit) {
                TextButton(onClick = onRemove, modifier = Modifier.align(Alignment.TopEnd)) {
                    Text("✕", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        if (edit) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                TextButton(onClick = onLeft) { Text("←", style = MaterialTheme.typography.labelMedium) }
                TextButton(onClick = onRight) { Text("→", style = MaterialTheme.typography.labelMedium) }
            }
        }
    }
}

@Composable
private fun DockCell(
    entry: AppEntry,
    edit: Boolean,
    onOpen: () -> Unit,
    onRemove: () -> Unit,
    onLeft: () -> Unit,
    onRight: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box {
            Surface(
                onClick = onOpen,
                color = Color.Transparent,
                shape = RoundedCornerShape(14.dp),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(4.dp),
                ) {
                    AppIcon(entry.icon, entry.label, size = 36.dp)
                    if (edit) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = entry.label,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            if (edit) {
                TextButton(onClick = onRemove, modifier = Modifier.align(Alignment.TopEnd)) {
                    Text("✕", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        if (edit) {
            Row {
                TextButton(onClick = onLeft) { Text("←", style = MaterialTheme.typography.labelSmall) }
                TextButton(onClick = onRight) { Text("→", style = MaterialTheme.typography.labelSmall) }
            }
        }
    }
}

/** 文件夹：两行两列挤四个小图标，点开看全部 */
@Composable
private fun FolderIcon(folder: HomeFolder, entries: Map<String, AppEntry>, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.size(52.dp),
    ) {
        Column(
            modifier = Modifier.padding(6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            val shown = folder.pkgs.take(4).mapNotNull { entries[it] }
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                shown.take(2).forEach { AppIcon(it.icon, it.label, size = 18.dp) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                shown.drop(2).forEach { AppIcon(it.icon, it.label, size = 18.dp) }
            }
        }
    }
    Spacer(modifier = Modifier.height(2.dp))
    Text(
        text = folder.name,
        style = MaterialTheme.typography.labelSmall,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/** 文件夹展开：网格显示里面的应用 */
@Composable
fun FolderSheet(
    folder: HomeFolder,
    entries: Map<String, AppEntry>,
    edit: Boolean,
    onOpen: (AppEntry) -> Unit,
    onRemove: (String) -> Unit,
    onRename: (String) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(folder.name) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (folder.pkgs.isEmpty()) {
                    Text("空的，编辑模式下把应用放进来", style = MaterialTheme.typography.bodySmall)
                }
                folder.pkgs.chunked(4).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { pkg ->
                            val entry = entries[pkg]
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .pointerInput(pkg) {
                                        detectTapGestures(
                                            onTap = { entry?.let(onOpen) },
                                            onLongPress = { if (edit) onRemove(pkg) },
                                        )
                                    }
                                    .padding(4.dp),
                            ) {
                                AppIcon(entry?.icon, entry?.label ?: pkg, size = 34.dp)
                                Text(
                                    text = entry?.label ?: pkg,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (edit) {
                                    Text(
                                        text = "长按移出",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.outline,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row {
                if (edit) {
                    TextButton(onClick = { onRename(folder.name) }) { Text("改名") }
                    TextButton(onClick = onDelete) { Text("解散") }
                }
                TextButton(onClick = onDismiss) { Text("关掉") }
            }
        },
    )
}
