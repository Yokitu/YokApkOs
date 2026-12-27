package com.yokitu.yokapkos.ui.tiyorium

import android.app.Activity
import android.appwidget.AppWidgetProviderInfo
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.BatteryManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.yokitu.yokapkos.AppViewModel
import com.yokitu.yokapkos.data.AppEntry
import com.yokitu.yokapkos.data.AppIndex
import com.yokitu.yokapkos.data.GlanceStore
import com.yokitu.yokapkos.data.HomeFolder
import com.yokitu.yokapkos.data.HomeLayout
import com.yokitu.yokapkos.data.HomeLayoutStore
import com.yokitu.yokapkos.data.LauncherStore
import com.yokitu.yokapkos.ui.components.TvMenuDialog
import com.yokitu.yokapkos.ui.components.menuKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Tiyorium 启动器：不要密码，看一眼就知道现在几点、角色在想什么 */
@Composable
fun TiyoriumScreen(
    vm: AppViewModel,
    onOpenYokituOS: () -> Unit,
    onOpenTasks: () -> Unit,
    onOpenLauncherSettings: () -> Unit,
) {
    val context = LocalContext.current
    var layout by remember { mutableStateOf(HomeLayoutStore.load(context)) }
    var entries by remember { mutableStateOf<Map<String, AppEntry>>(emptyMap()) }
    var glance by remember { mutableStateOf(GlanceStore.load(context)) }
    var now by remember { mutableStateOf(Date()) }
    var battery by remember { mutableIntStateOf(100) }
    var charging by remember { mutableStateOf(false) }
    var music by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var edit by remember { mutableStateOf(false) }
    var drawer by remember { mutableStateOf(false) }
    var openFolder by remember { mutableStateOf<HomeFolder?>(null) }
    var renameFolder by remember { mutableStateOf<HomeFolder?>(null) }
    var renameText by remember { mutableStateOf("") }
    var pickWidget by remember { mutableStateOf(false) }
    var widgetList by remember { mutableStateOf<List<AppWidgetProviderInfo>>(emptyList()) }
    var pendingWidget by remember { mutableIntStateOf(-1) }
    var tick by remember { mutableIntStateOf(0) }

    fun update(next: HomeLayout) {
        layout = next
        HomeLayoutStore.save(context, next)
    }

    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            delay(1000)
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            music = audio?.isMusicActive == true
            delay(3000)
        }
    }

    LaunchedEffect(layout.iconPack, tick) {
        entries = withContext(Dispatchers.IO) {
            AppIndex.load(context, iconPack = layout.iconPack, force = tick > 0)
                .associateBy { it.packageName }
        }
    }

    DisposableEffect(Unit) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
                val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
                if (level >= 0 && scale > 0) battery = level * 100 / scale
                val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
                charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == BatteryManager.BATTERY_STATUS_FULL
            }
        }
        context.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }

    val binder = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val id = pendingWidget
        if (id >= 0) {
            if (result.resultCode == Activity.RESULT_OK) {
                update(layout.copy(widgets = layout.widgets + id))
                Toast.makeText(context, "小部件已放上主页", Toast.LENGTH_SHORT).show()
            } else {
                WidgetBridge.release(context, id)
            }
        }
        pendingWidget = -1
    }

    fun addWidget(info: AppWidgetProviderInfo) {
        val request = WidgetBridge.bindRequest(context, info)
        if (request == null) {
            Toast.makeText(context, "系统没给分配小部件 id", Toast.LENGTH_SHORT).show()
            return
        }
        pendingWidget = request.second
        val ok = runCatching { binder.launch(request.first) }.isSuccess
        if (!ok) {
            WidgetBridge.release(context, request.second)
            pendingWidget = -1
            Toast.makeText(context, "这个部件绑不上，可能不允许被第三方创建", Toast.LENGTH_SHORT).show()
        }
    }

    fun removeWidget(id: Int) {
        WidgetBridge.release(context, id)
        update(layout.copy(widgets = layout.widgets - id))
    }

    fun openApp(entry: AppEntry) {
        LauncherStore.bump(context, entry.packageName)
        if (!AppIndex.open(context, entry.packageName)) {
            Toast.makeText(context, entry.label + " 打不开", Toast.LENGTH_SHORT).show()
        }
    }

    BackHandler(enabled = drawer || openFolder != null) {
        if (drawer) drawer = false else openFolder = null
    }

    val hour = SimpleDateFormat("H", Locale.getDefault()).format(now).toIntOrNull() ?: 12
    val clock = SimpleDateFormat("HH:mm", Locale.getDefault()).format(now)
    val day = SimpleDateFormat("M月d日 EEEE", Locale.getDefault()).format(now)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .menuKey { menu = true }
            .pointerInput(Unit) { detectTapGestures(onLongPress = { menu = true }) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 24.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = clock,
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = day,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(onClick = { edit = !edit }) {
                    Text(if (edit) "完成" else "编辑")
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("一目了然", style = MaterialTheme.typography.labelMedium)
                    }
                    Text(
                        text = GlanceStore.forHour(glance, hour),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = vm.settings.displayName + " 在这里，好感 " + vm.affinity + " · 心情 " + vm.mood,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (battery <= 15 && !charging) {
                        Text(
                            text = "电量只剩 " + battery + "%，找个地方充一会儿吧",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    if (music) {
                        Text(
                            text = "♪ 正在放音乐",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            if (edit) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    TextButton(onClick = { drawer = true }) { Text("添加应用") }
                    TextButton(onClick = {
                        update(HomeLayoutStore.newFolder(layout, "文件夹 " + (layout.folders.size + 1), null))
                    }) { Text("新建文件夹") }
                    TextButton(onClick = {
                        widgetList = WidgetBridge.providers(context)
                        pickWidget = true
                    }) { Text("添加小部件") }
                    TextButton(onClick = { edit = false }) { Text("完成") }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (layout.widgets.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    layout.widgets.forEach { id ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            WidgetBridge.HostedWidget(
                                id = id,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(130.dp),
                            )
                            if (edit) {
                                TextButton(onClick = { removeWidget(id) }) { Text("✕") }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            HomeBoard(
                layout = layout,
                entries = entries,
                edit = edit,
                onOpenApp = { openApp(it) },
                onOpenFolder = { folder -> openFolder = folder },
                onRemoveGrid = { item -> update(HomeLayoutStore.removeGridItem(layout, item)) },
                onMoveGrid = { from, to -> update(HomeLayoutStore.moveGrid(layout, from, to)) },
                onRemoveDock = { pkg -> update(layout.copy(dock = layout.dock - pkg)) },
                onMoveDock = { from, to -> update(HomeLayoutStore.moveDock(layout, from, to)) },
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TiyoriumAction("YokituOS") { onOpenYokituOS() }
                TiyoriumAction("任务") { onOpenTasks() }
                TiyoriumAction("设置") { onOpenLauncherSettings() }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "菜单键 / 长按打开菜单 · 电量 " + battery + "%" +
                    if (charging) "（充电中）" else "",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.outline,
                textAlign = TextAlign.Center,
            )
        }

        if (drawer) {
            AppDrawer(
                onClose = {
                    drawer = false
                    tick++
                },
                iconPack = layout.iconPack,
                onAdd = { entry, target ->
                    when (target) {
                        "dock" -> update(HomeLayoutStore.toggleDock(layout, entry.packageName))
                        "folder" -> {
                            update(HomeLayoutStore.newFolder(layout, entry.label, entry.packageName))
                            tick++
                        }

                        else -> {
                            val cap = layout.columns * layout.rows
                            if (layout.grid.size >= cap) {
                                Toast.makeText(context, "这一页满了，去设置把行数调大", Toast.LENGTH_SHORT).show()
                            } else if (layout.dock.contains(entry.packageName)) {
                                Toast.makeText(context, "它已经在 Dock 里了", Toast.LENGTH_SHORT).show()
                            } else {
                                update(HomeLayoutStore.addToGrid(layout, entry.packageName))
                            }
                        }
                    }
                },
            )
        }
    }

    val editLabel = if (edit) "退出编辑" else "编辑主页"

    if (menu) {
        TvMenuDialog(
            title = "Tiyorium",
            items = listOf(
                "全部应用" to { drawer = true },
                editLabel to { edit = !edit },
                "启动器设置（密码 / 一目了然）" to { onOpenLauncherSettings() },
                "进 YokituOS" to { onOpenYokituOS() },
                "任务管理器" to { onOpenTasks() },
            ),
            onDismiss = { menu = false },
        )
    }

    if (pickWidget) {
        WidgetPicker(
            items = widgetList,
            onPick = { info ->
                pickWidget = false
                addWidget(info)
            },
            onClose = { pickWidget = false },
        )
    }

    openFolder?.let { folder ->
        val fresh = layout.folders.firstOrNull { it.id == folder.id } ?: folder
        FolderSheet(
            folder = fresh,
            entries = entries,
            edit = edit,
            onOpen = { entry -> openApp(entry) },
            onRemove = { pkg -> update(HomeLayoutStore.removeFromFolder(layout, pkg, fresh.id)) },
            onRename = { current ->
                renameFolder = fresh
                renameText = current
                openFolder = null
            },
            onDelete = {
                update(HomeLayoutStore.deleteFolder(layout, fresh.id))
                openFolder = null
            },
            onDismiss = { openFolder = null },
        )
    }

    renameFolder?.let { folder ->
        AlertDialog(
            onDismissRequest = { renameFolder = null },
            title = { Text("文件夹改名") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    label = { Text("名字") },
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val name = renameText.trim().ifEmpty { folder.name }
                    update(
                        layout.copy(
                            folders = layout.folders.map {
                                if (it.id == folder.id) it.copy(name = name) else it
                            },
                        ),
                    )
                    renameFolder = null
                }) { Text("好") }
            },
            dismissButton = { TextButton(onClick = { renameFolder = null }) { Text("算了") } },
        )
    }
}

@Composable
private fun TiyoriumAction(label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.medium,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 11.dp),
        )
    }
}
