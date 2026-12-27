package com.yokitu.yokapkos.ui.tiyorium

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yokitu.yokapkos.data.AppEntry
import com.yokitu.yokapkos.data.HomeFolder
import com.yokitu.yokapkos.data.HomeItem
import com.yokitu.yokapkos.data.HomeLayout

/**
 * 主页网格：图标和文件夹直接浮在壁纸上，不画卡片底、不画格子。
 * 文件夹画成一小簇图标，名字压在图下面。
 * 编辑模式下每格露出 ✕ 与左右移。
 */
@Composable
fun HomeBoard(
    layout: HomeLayout,
    entries: Map<String, AppEntry>,
    edit: Boolean,
    textColor: Color,
    onOpenApp: (AppEntry) -> Unit,
    onOpenFolder: (HomeFolder) -> Unit,
    onRemoveGrid: (HomeItem) -> Unit,
    onMoveGrid: (Int, Int) -> Unit,
) {
    val columns = layout.columns.coerceIn(3, 6)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (edit) 10.dp else 16.dp),
    ) {
        if (layout.grid.isEmpty()) {
            Text(
                text = if (edit) "点「添加应用」往这里摆东西" else "主页还空着，长按或按菜单键开始摆",
                style = TextStyle(
                    fontSize = 12.sp,
                    color = textColor.copy(alpha = 0.75f),
                    shadow = textShadow(),
                ),
                modifier = Modifier.padding(vertical = 12.dp),
            )
        }

        layout.grid.chunked(columns).forEachIndexed { rowIndex, rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                repeat(columns) { col ->
                    val index = rowIndex * columns + col
                    val item = rowItems.getOrNull(col)
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.TopCenter) {
                        if (item == null) {
                            Spacer(modifier = Modifier.height(if (edit) 104.dp else 84.dp))
                        } else {
                            val entry = item.pkg?.let { entries[it] }
                            val folder = layout.folders.firstOrNull { it.id == item.folderId }
                            GridCell(
                                entry = entry,
                                folder = folder,
                                entries = entries,
                                edit = edit,
                                textColor = textColor,
                                onOpen = {
                                    if (entry != null) onOpenApp(entry) else folder?.let(onOpenFolder)
                                },
                                onRemove = { onRemoveGrid(item) },
                                onLeft = { if (index > 0) onMoveGrid(index, index - 1) },
                                onRight = { if (index < layout.grid.lastIndex) onMoveGrid(index, index + 1) },
                                missingLabel = if (item.pkg != null) "已卸载" else "空文件夹",
                            )
                        }
                    }
                }
            }
        }
    }
}

/** 底部 Dock：五个槽，图标同样直接浮着 */
@Composable
fun DockBar(
    layout: HomeLayout,
    entries: Map<String, AppEntry>,
    edit: Boolean,
    textColor: Color,
    onOpenApp: (AppEntry) -> Unit,
    onRemoveDock: (String) -> Unit,
    onMoveDock: (Int, Int) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(5) { slot ->
            val pkg = layout.dock.getOrNull(slot)
            val entry = pkg?.let { entries[it] }
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                if (entry != null) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { onOpenApp(entry) }
                                    .padding(2.dp),
                            ) {
                                AppIcon(entry.icon, entry.label, size = 46.dp)
                            }
                            if (edit) {
                                CloseBadge(
                                    modifier = Modifier.align(Alignment.TopEnd),
                                    onClick = { onRemoveDock(entry.packageName) },
                                )
                            }
                        }
                        if (edit) {
                            Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                                MiniArrow("←", textColor) { if (slot > 0) onMoveDock(slot, slot - 1) }
                                MiniArrow("→", textColor) { if (slot < layout.dock.lastIndex) onMoveDock(slot, slot + 1) }
                            }
                        }
                    }
                } else if (edit) {
                    Text(
                        text = "空",
                        style = TextStyle(fontSize = 11.sp, color = textColor.copy(alpha = 0.45f)),
                        modifier = Modifier.height(46.dp),
                    )
                } else {
                    Spacer(modifier = Modifier.height(46.dp))
                }
            }
        }
    }
}

@Composable
private fun GridCell(
    entry: AppEntry?,
    folder: HomeFolder?,
    entries: Map<String, AppEntry>,
    edit: Boolean,
    textColor: Color,
    onOpen: () -> Unit,
    onRemove: () -> Unit,
    onLeft: () -> Unit,
    onRight: () -> Unit,
    missingLabel: String,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Box {
            when {
                folder != null -> FolderCluster(folder, entries, textColor, onOpen)
                entry != null -> AppTile(entry, textColor, onOpen)
                else -> Text(
                    text = missingLabel,
                    style = TextStyle(fontSize = 11.sp, color = textColor.copy(alpha = 0.5f)),
                )
            }

            if (edit) {
                CloseBadge(
                    modifier = Modifier.align(Alignment.TopEnd),
                    onClick = onRemove,
                )
            }
        }

        if (edit) {
            Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                MiniArrow("←", textColor, onLeft)
                MiniArrow("→", textColor, onRight)
            }
        }
    }
}

@Composable
private fun AppTile(entry: AppEntry, textColor: Color, onOpen: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onOpen)
            .padding(vertical = 2.dp, horizontal = 4.dp),
    ) {
        AppIcon(entry.icon, entry.label, size = 50.dp)
        Spacer(modifier = Modifier.height(6.dp))
        HomeLabel(entry.label, textColor)
    }
}

/** 文件夹图标：把里面前四个图标排成一小簇 */
@Composable
private fun FolderCluster(
    folder: HomeFolder,
    entries: Map<String, AppEntry>,
    textColor: Color,
    onOpen: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onOpen)
            .padding(vertical = 2.dp, horizontal = 4.dp),
    ) {
        Box(modifier = Modifier.size(56.dp), contentAlignment = Alignment.Center) {
            val shown = folder.pkgs.take(4).mapNotNull { entries[it] }
            if (shown.isEmpty()) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(Color.White.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("＋", style = TextStyle(fontSize = 20.sp, color = Color.White.copy(alpha = 0.8f)))
                }
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        shown.take(2).forEach { AppIcon(it.icon, it.label, size = 26.dp) }
                    }
                    if (shown.size > 2) {
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            shown.drop(2).forEach { AppIcon(it.icon, it.label, size = 26.dp) }
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        HomeLabel(folder.name, textColor)
    }
}

@Composable
private fun HomeLabel(text: String, textColor: Color) {
    Text(
        text = text,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
        style = TextStyle(
            fontSize = 10.5.sp,
            color = textColor,
            shadow = textShadow(),
        ),
    )
}

private fun textShadow() = Shadow(
    color = Color.Black.copy(alpha = 0.75f),
    offset = Offset(0f, 1.5f),
    blurRadius = 6f,
)

@Composable
private fun CloseBadge(modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .size(20.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.6f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text("✕", style = TextStyle(fontSize = 11.sp, color = Color.White))
    }
}

@Composable
private fun MiniArrow(label: String, textColor: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.35f))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 2.dp),
    ) {
        Text(label, style = TextStyle(fontSize = 11.sp, color = textColor))
    }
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
