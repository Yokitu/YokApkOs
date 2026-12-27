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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

/**
 * Tiyorium 启动器：壁纸直接透出来，图标浮在上面。
 * 上面一条「一目了然」轮流显示日期、角色的话、音乐、低电量，下面的小圆点就表示换到第几条。
 */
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
    var powerMenu by remember { mutableStateOf(false) }
    var edit by remember { mutableStateOf(false) }
    var drawer by remember { mutableStateOf(false) }
    var openFolder by remember { mutableStateOf<HomeFolder?>(null) }
    var renameFolder by remember { mutableStateOf<HomeFolder?>(null) }
    var renameText by remember { mutableStateOf("") }
    var pickWidget by remember { mutableStateOf(false) }
    var widgetList by remember { mutableStateOf<List<AppWidgetProviderInfo>>(emptyList()) }
    var pendingWidget by remember { mutableIntStateOf(-1) }
    var tick by remember { mutableIntStateOf(0) }
    var cardIndex by remember { mutableIntStateOf(0) }

    val wallpaper = remember { loadWallpaper(context) }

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

    fun restartLauncher() {
        (context as? Activity)?.recreate()
    }

    fun closeLauncher() {
        Toast.makeText(
            context,
            "回系统桌面。要是 Tiyorium 是默认桌面，系统会再把它拉起来",
            Toast.LENGTH_SHORT,
        ).show()
        (context as? Activity)?.finishAffinity()
    }

    BackHandler(enabled = drawer || openFolder != null) {
        if (drawer) drawer = false else openFolder = null
    }

    val hour = SimpleDateFormat("H", Locale.getDefault()).format(now).toIntOrNull() ?: 12
    val clock = SimpleDateFormat("HH:mm", Locale.getDefault()).format(now)
    val dayText = SimpleDateFormat("M月d日", Locale.getDefault()).format(now)
    val weekText = SimpleDateFormat("EEEE", Locale.getDefault()).format(now)

    val cards = buildList {
        add(
            GlanceCard(
                kicker = weekText,
                title = dayText,
                subtitle = clock,
                big = true,
            ),
        )
        add(
            GlanceCard(
                kicker = "一目了然",
                title = vm.settings.displayName,
                subtitle = GlanceStore.forHour(glance, hour),
            ),
        )
        if (music) {
            add(GlanceCard(kicker = "现在在放", title = "正在放音乐", subtitle = "♪ 声音从别处飘过来"))
        }
        if (battery <= 15 && !charging) {
            add(GlanceCard(kicker = "电量低", title = battery.toString() + "%", subtitle = "找个地方充一会儿吧"))
        }
    }

    LaunchedEffect(cards.size) {
        cardIndex = 0
        while (cards.size > 1) {
            delay(6000)
            cardIndex = (cardIndex + 1) % cards.size
        }
    }

    val card = cards.getOrNull(cardIndex % cards.size) ?: cards.first()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .menuKey { menu = true },
    ) {
        // 壁纸：读到了就铺满，读不到退回主题底色
        if (wallpaper != null) {
            Image(
                bitmap = wallpaper,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                                MaterialTheme.colorScheme.background,
                            ),
                        ),
                    ),
            )
        }
        // 上下压一点黑，白字才看得清
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.52f),
                        0.32f to Color.Black.copy(alpha = 0.08f),
                        1f to Color.Black.copy(alpha = 0.55f),
                    ),
                ),
        )

        Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
            GlanceHeader(
                card = card,
                dots = cards.size,
                active = cardIndex % cards.size,
                onTap = onOpenYokituOS,
                onLongPress = { menu = true },
            )

            if (layout.widgets.isNotEmpty()) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    layout.widgets.forEach { id ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(20.dp)),
                            ) {
                                WidgetBridge.HostedWidget(
                                    id = id,
                                    modifier = Modifier.fillMaxWidth().height(120.dp),
                                )
                            }
                            if (edit) {
                                TextButton(onClick = { removeWidget(id) }) {
                                    Text("✕", color = Color.White)
                                }
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            ) {
                HomeBoard(
                    layout = layout,
                    entries = entries,
                    edit = edit,
                    textColor = Color.White,
                    onOpenApp = { openApp(it) },
                    onOpenFolder = { folder -> openFolder = folder },
                    onRemoveGrid = { item -> update(HomeLayoutStore.removeGridItem(layout, item)) },
                    onMoveGrid = { from, to -> update(HomeLayoutStore.moveGrid(layout, from, to)) },
                )
            }

            if (edit) {
                EditBar(
                    onAddApp = { drawer = true },
                    onNewFolder = {
                        update(
                            HomeLayoutStore.newFolder(
                                layout,
                                "文件夹 " + (layout.folders.size + 1),
                                null,
                            ),
                        )
                    },
                    onAddWidget = {
                        widgetList = WidgetBridge.providers(context)
                        pickWidget = true
                    },
                    onDone = { edit = false },
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            DockBar(
                layout = layout,
                entries = entries,
                edit = edit,
                textColor = Color.White,
                onOpenApp = { openApp(it) },
                onRemoveDock = { pkg -> update(layout.copy(dock = layout.dock - pkg)) },
                onMoveDock = { from, to -> update(HomeLayoutStore.moveDock(layout, from, to)) },
            )

            Spacer(modifier = Modifier.height(18.dp).navigationBarsPadding())
        }

        // 右下角圆形电源钮，点开电源菜单
        PowerButton(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 20.dp, bottom = 118.dp),
            onClick = { powerMenu = true },
        )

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
                "电源菜单" to { powerMenu = true },
            ),
            onDismiss = { menu = false },
        )
    }

    if (powerMenu) {
        TvMenuDialog(
            title = "电源菜单",
            items = listOf(
                "重启 Tiyorium" to { restartLauncher() },
                "关掉 Tiyorium" to { closeLauncher() },
                "进 YokituOS" to { onOpenYokituOS() },
                "任务管理器" to { onOpenTasks() },
                "启动器设置" to { onOpenLauncherSettings() },
                "全部应用" to { drawer = true },
            ),
            onDismiss = { powerMenu = false },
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

/** 一条「一目了然」：小标题、主标题、副标题，下面一排小圆点 */
private data class GlanceCard(
    val kicker: String,
    val title: String,
    val subtitle: String,
    val big: Boolean = false,
)

@Composable
private fun GlanceHeader(
    card: GlanceCard,
    dots: Int,
    active: Int,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 24.dp, top = 18.dp, bottom = 4.dp)
            .clip(RoundedCornerShape(18.dp))
            .pointerInput(Unit) { detectTapGestures(onTap = { onTap() }, onLongPress = { onLongPress() }) }
            .padding(vertical = 6.dp),
    ) {
        Text(
            text = card.kicker,
            style = TextStyle(
                fontSize = 11.sp,
                color = Color.White.copy(alpha = 0.72f),
                shadow = glanceShadow(),
            ),
        )
        Spacer(modifier = Modifier.height(2.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = card.title,
                style = TextStyle(
                    fontSize = if (card.big) 25.sp else 22.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White,
                    shadow = glanceShadow(),
                ),
            )
            Spacer(modifier = Modifier.size(if (card.big) 10.dp else 8.dp))
            Text(
                text = card.subtitle,
                style = TextStyle(
                    fontSize = if (card.big) 17.sp else 13.sp,
                    color = Color.White.copy(alpha = 0.85f),
                    shadow = glanceShadow(),
                    lineHeight = 17.sp,
                ),
                maxLines = 2,
            )
        }
        if (dots > 1) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                repeat(dots) { i ->
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(
                                Color.White.copy(alpha = if (i == active) 0.95f else 0.32f),
                            ),
                    )
                }
            }
        }
    }
}

private fun glanceShadow() = Shadow(
    color = Color.Black.copy(alpha = 0.6f),
    offset = Offset(0f, 1.5f),
    blurRadius = 7f,
)

/** 编辑模式下浮在 Dock 上面的那排按钮 */
@Composable
private fun EditBar(
    onAddApp: () -> Unit,
    onNewFolder: () -> Unit,
    onAddWidget: () -> Unit,
    onDone: () -> Unit,
) {
    Row(
        modifier = Modifier
            .padding(horizontal = 14.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Color.Black.copy(alpha = 0.45f))
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EditAction("添加应用", onAddApp)
        EditAction("新建文件夹", onNewFolder)
        EditAction("添加小部件", onAddWidget)
        EditAction("完成", onDone)
    }
}

@Composable
private fun EditAction(label: String, onClick: () -> Unit) {
    TextButton(onClick = onClick) {
        Text(label, style = TextStyle(fontSize = 13.sp, color = Color.White))
    }
}

/** 右下角的电源圆钮：白圈 + 电源符号，下面一行小字 */
@Composable
private fun PowerButton(modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(62.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.94f))
                .pointerInput(Unit) { detectTapGestures(onTap = { onClick() }) },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.size(30.dp)) {
                val stroke = 2.4.dp.toPx()
                val inset = stroke
                drawArc(
                    color = Color(0xFF1B1B1B),
                    startAngle = -60f,
                    sweepAngle = 300f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - inset * 2, size.height - inset * 2),
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
                drawLine(
                    color = Color(0xFF1B1B1B),
                    start = Offset(size.width / 2f, 1.dp.toPx()),
                    end = Offset(size.width / 2f, size.height * 0.46f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
            }
            // 右下角的小角标：四格点，表示「还有别的」
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(2.dp)
                    .size(16.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color(0xFF2A2A2A)),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.size(9.dp)) {
                    val d = 2.6.dp.toPx()
                    val gap = 1.8.dp.toPx()
                    for (row in 0..1) {
                        for (col in 0..1) {
                            drawCircle(
                                color = Color.White.copy(alpha = 0.92f),
                                radius = d / 2f,
                                center = Offset(
                                    if (col == 0) size.width / 2f - d / 2f - gap / 2f else size.width / 2f + d / 2f + gap / 2f,
                                    if (row == 0) size.height / 2f - d / 2f - gap / 2f else size.height / 2f + d / 2f + gap / 2f,
                                ),
                            )
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "显示电源菜单",
            style = TextStyle(
                fontSize = 10.sp,
                color = Color.White,
                textAlign = TextAlign.Center,
                shadow = glanceShadow(),
            ),
        )
    }
}
