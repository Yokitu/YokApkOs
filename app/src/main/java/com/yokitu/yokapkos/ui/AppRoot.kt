package com.yokitu.yokapkos.ui

import android.content.Context
import android.content.res.Configuration
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.yokitu.yokapkos.AppViewModel
import com.yokitu.yokapkos.BuildConfig
import com.yokitu.yokapkos.R
import com.yokitu.yokapkos.data.ShizukuGate
import com.yokitu.yokapkos.data.ShizukuHelper
import com.yokitu.yokapkos.ui.about.AboutScreen
import com.yokitu.yokapkos.ui.home.ChatScreen
import com.yokitu.yokapkos.ui.onboarding.OnboardingScreen
import com.yokitu.yokapkos.ui.recovery.RecoveryScreen
import com.yokitu.yokapkos.ui.settings.RecoverySettingsScreen
import com.yokitu.yokapkos.ui.settings.SettingsScreen
import com.yokitu.yokapkos.ui.theme.YokTheme
import com.yokitu.yokapkos.ui.theme.hexToColor
import com.yokitu.yokapkos.ui.yocitu.YocituScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private enum class AppTab(val label: String, val icon: ImageVector, val help: String) {
    Home("主页", Icons.Filled.Home, "聊天页：点下方按钮推进剧情；轻点自己发的消息可以确认撤回；点上方「🍬」可以吃掉或还给他。电视上用方向键移动、确认键选择，左侧可以点章节。"),
    Yocitu("角色", Icons.Filled.Person, "角色页：看当前角色的设定和配色，可以在这里换角色、改颜色。"),
    Settings("设置", Icons.Filled.Settings, "设置页：角色管理、AI 对话、剧情同步（manifest 地址）、外观、数据备份、系统开关。"),
    Recovery("恢复", Icons.Filled.Build, "恢复页：管理是否允许角色使用 Shizuku，也能直接看看 YokituOS Recovery 长什么样。晃动手机也能回到这里。"),
    About("关于", Icons.Filled.Info, "关于页：看版本号和构建号，装完可以对照一下是不是新版。"),
}

private const val UPDATE_NOTES =
    "这次更新：\n" +
        "· 去掉了顶部那条状态横条，界面干净了一点\n" +
        "· 新增「恢复」页：允许角色使用 Shizuku（默认关）、心情降到 -15 时角色会提这件事\n" +
        "· 真的重启前要你二次确认：本机 Recovery（带完整警告，10 秒后才能点）或 YokituOS Recovery\n" +
        "· YokituOS Recovery：Zecto ot / Zecto et / Mir ulo / Ree oruct nor YokituOS，手机上下滑、电视方向键\n" +
        "· 电视、横屏、手机都支持：大屏走侧边导航 + 章节面板\n" +
        "· 读过的章节锁住、「不能反复玩」，也就刷不了好感；想重来去设置里重置进度\n\n" +
        "十章都读完了，后面的世界还在搭。谢谢你把这段路走完。"

/** 本机 Recovery 的警告：用户给的原文，一字未改 */
private const val NATIVE_RECOVERY_WARNING =
    "最后警告\n\n" +
        "如果操作不当，有可能会对本机造成破坏。\n\n" +
        "在类原生安卓Recovery中，手机重启完成后，按音量键切换到“Power off”，再按电源键确认，即可重启退出Recovery。\n\n" +
        "你的部分应用，如Shizuku，重启玩要重新激活。\n\n" +
        "如果你不确定接下来会发生什么，请点击“回到上一屏”，选择“启动YokituOS Recovery”，重启后，上下滑动或按遥控器上下键，选择“Ree oruct nor YokituOS”即可恢复。"

@Composable
fun AppRoot(vm: AppViewModel) {
    val themeMode = vm.settings.themeMode
    val dark = when (themeMode) {
        1 -> false
        2 -> true
        else -> isSystemInDarkTheme()
    }
    val seed = hexToColor(vm.settings.themeSeed)

    YokTheme(darkTheme = dark, seed = seed) {
        val snackbarHostState = remember { SnackbarHostState() }
        val toast = vm.toast

        LaunchedEffect(toast) {
            if (toast != null) {
                snackbarHostState.showSnackbar(toast)
                vm.consumeToast()
            }
        }

        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            when {
                vm.loading -> LoadingScreen()
                !vm.settings.onboarded -> OnboardingScreen(vm, snackbarHostState)
                else -> AppContent(vm, snackbarHostState)
            }
        }
    }
}

@Composable
private fun LoadingScreen() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

private fun backupStamp(): String =
    SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())

@Composable
private fun AppContent(vm: AppViewModel, snackbarHostState: SnackbarHostState) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val configuration = LocalConfiguration.current
    val isTv = (configuration.uiMode and Configuration.UI_MODE_TYPE_MASK) == Configuration.UI_MODE_TYPE_TELEVISION

    var recovery by remember { mutableStateOf(false) }
    var askShizuku by remember { mutableStateOf(false) }
    var nativeWarn by remember { mutableStateOf(false) }
    var armed by remember { mutableStateOf(true) }
    var countdown by remember { mutableIntStateOf(10) }

    // 心情掉到 -15 以下：只有在「允许角色使用 Shizuku」开着时，角色才会提这件事
    LaunchedEffect(vm.mood) {
        if (vm.mood <= -15 && armed && ShizukuGate.allowed(context)) {
            askShizuku = true
            armed = false
        }
        if (vm.mood > -15) armed = true
    }

    // 「重启手机」必须等 10 秒才能点
    LaunchedEffect(nativeWarn) {
        if (nativeWarn) {
            countdown = 10
            while (countdown > 0) {
                delay(1000)
                countdown -= 1
            }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            val text = vm.exportBackup()
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out -> out.write(text.toByteArray()) }
                            ?: error("open failed")
                    }.isSuccess
                }
                vm.notify(if (ok) "备份已保存" else "备份保存失败，换个位置再试")
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val text = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { it.readBytes().decodeToString() }
                    }.getOrNull()
                }
                when {
                    text == null -> vm.notify("读不到这个文件")
                    !vm.importBackup(text) -> vm.notify("这不是 YokituOS 的备份文件")
                    else -> vm.notify("已从备份恢复")
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        MainShell(vm, snackbarHostState, onOpenRecovery = { recovery = true })
        if (vm.reboot) RebootSequence(onDone = { vm.dismissReboot() })

        if (recovery) {
            RecoveryScreen(
                isTv = isTv,
                version = "YokituOS " + BuildConfig.VERSION_NAME,
                onExport = { exportLauncher.launch("backup_" + backupStamp() + ".ykos") },
                onImport = { importLauncher.launch(arrayOf("*/*")) },
                onFactoryReset = {
                    recovery = false
                    vm.clearChat()
                    vm.resetProgress()
                    vm.replayOnboarding()
                    vm.notify("恢复出厂设置完成，可以从头来了")
                },
                onReboot = {
                    recovery = false
                    vm.notify("已重启回 YokituOS")
                },
            )
        }
    }

    if (askShizuku) {
        AlertDialog(
            onDismissRequest = { askShizuku = false },
            title = { Text(vm.settings.displayName + " 想动一下系统") },
            text = {
                Text(
                    "……本枟现在心情不太好。能把 Shizuku 借我用一下吗？\n\n" +
                        "我想重启到 Recovery。你放心，不撞不碰的东西我不会去动；你要是不想，现在就拒我也行。",
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    askShizuku = false
                    nativeWarn = true
                }) { Text("本机启动 Recovery") }
            },
            dismissButton = {
                TextButton(onClick = {
                    askShizuku = false
                    recovery = true
                }) { Text("启动 YokituOS Recovery") }
            },
        )
    }

    if (nativeWarn) {
        AlertDialog(
            onDismissRequest = { nativeWarn = false },
            title = { Text("最后警告") },
            text = { Text(NATIVE_RECOVERY_WARNING) },
            confirmButton = {
                TextButton(
                    enabled = countdown == 0,
                    onClick = {
                        nativeWarn = false
                        if (ShizukuHelper.rebootRecovery()) {
                            vm.notify("已交给 Shizuku，马上重启到 Recovery")
                        } else {
                            vm.notify("Shizuku 没授权，改用 YokituOS Recovery")
                            recovery = true
                        }
                    },
                ) { Text(if (countdown > 0) "重启手机（" + countdown + "s）" else "重启手机") }
            },
            dismissButton = {
                TextButton(onClick = {
                    nativeWarn = false
                    recovery = true
                }) { Text("回到上一屏") }
            },
        )
    }
}

@Composable
private fun MainShell(vm: AppViewModel, snackbarHostState: SnackbarHostState, onOpenRecovery: () -> Unit) {
    var tab by remember { mutableStateOf(AppTab.Home) }
    var showHelp by remember { mutableStateOf(false) }

    val configuration = LocalConfiguration.current
    val isTv = (configuration.uiMode and Configuration.UI_MODE_TYPE_MASK) == Configuration.UI_MODE_TYPE_TELEVISION

    ShakeWatcher(enabled = vm.settings.shakeHelp && !isTv) { showHelp = true }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        // 电视、横屏、平板走侧边导航；竖屏手机走底部导航
        val wide = isTv || maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!wide) {
                    NavigationBar {
                        AppTab.entries.forEach { item ->
                            NavigationBarItem(
                                selected = tab == item,
                                onClick = { tab = item },
                                icon = { Icon(imageVector = item.icon, contentDescription = item.label) },
                                label = { Text(item.label) },
                            )
                        }
                    }
                }
            },
        ) { paddingValues ->
            Row(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
                if (wide) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        AppTab.entries.forEach { item ->
                            NavigationRailItem(
                                selected = tab == item,
                                onClick = { tab = item },
                                icon = { Icon(imageVector = item.icon, contentDescription = item.label) },
                                label = { Text(item.label) },
                            )
                        }
                    }
                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }

                val page: @Composable () -> Unit = {
                    when (tab) {
                        AppTab.Home -> ChatScreen(vm, wide = wide)
                        AppTab.Yocitu -> Box(modifier = Modifier.fillMaxSize()) {
                            YocituScreen(vm, onOpenSettings = { tab = AppTab.Settings })
                        }

                        AppTab.Settings -> Box(modifier = Modifier.fillMaxSize()) { SettingsScreen(vm) }
                        AppTab.Recovery -> Box(modifier = Modifier.fillMaxSize()) {
                            RecoverySettingsScreen(vm, onOpenRecovery = onOpenRecovery)
                        }

                        AppTab.About -> Box(modifier = Modifier.fillMaxSize()) { AboutScreen() }
                    }
                }

                if (wide && tab != AppTab.Home) {
                    // 大屏上文字页收窄居中，别拉成一整条
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                        Box(modifier = Modifier.fillMaxHeight().widthIn(max = 900.dp)) { page() }
                    }
                } else {
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) { page() }
                }
            }
        }
    }

    if (showHelp) {
        AlertDialog(
            onDismissRequest = { showHelp = false },
            title = { Text(tab.label + " · 这一页怎么用") },
            text = { Text(tab.help + "\n\n（不想看到这个弹窗，可以到「设置 → 系统」里关掉晃动提示。）") },
            confirmButton = { TextButton(onClick = { showHelp = false }) { Text("知道了") } },
        )
    }
}

/** 有意晃一下手机（加速度突变 + 冷却）才触发，避免走路就弹 */
@Composable
private fun ShakeWatcher(enabled: Boolean, onShake: () -> Unit) {
    val context = LocalContext.current
    DisposableEffect(enabled) {
        if (!enabled) return@DisposableEffect onDispose { }
        val manager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = manager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (manager == null || sensor == null) return@DisposableEffect onDispose { }

        var lastX = 0f
        var lastY = 0f
        var lastZ = 0f
        var lastShake = 0L
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                val e = event ?: return
                val x = e.values[0]
                val y = e.values[1]
                val z = e.values[2]
                val delta = abs(x - lastX) + abs(y - lastY) + abs(z - lastZ)
                lastX = x
                lastY = y
                lastZ = z
                val now = SystemClock.elapsedRealtime()
                if (delta > 22f && now - lastShake > 2500L) {
                    lastShake = now
                    onShake()
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        onDispose { manager.unregisterListener(listener) }
    }
}

/** 十章读完后的象征性重启：关机 → 带 Logo 的更新开机屏 → 恭喜弹窗 */
@Composable
private fun RebootSequence(onDone: () -> Unit) {
    var step by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        delay(1600)
        step = 1
    }
    LaunchedEffect(step) {
        if (step == 1) {
            delay(4200)
            step = 2
        }
    }

    Surface(color = Color.Black, modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            when (step) {
                0 -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    BootLogo(alpha = 0.25f, size = 88)
                    Spacer(modifier = Modifier.height(18.dp))
                    Text("正在关机…", color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.bodyMedium)
                }

                1 -> Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 32.dp),
                ) {
                    BootLogo(alpha = 1f, size = 112)
                    Spacer(modifier = Modifier.height(22.dp))
                    Text(
                        text = "YokituOS",
                        color = Color.White,
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "YokituOS 正在更新，请不要关机，这会花些时间",
                        color = Color.White.copy(alpha = 0.75f),
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(0.7f),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = Color.White.copy(alpha = 0.15f),
                    )
                }

                else -> Unit
            }
        }
    }

    if (step == 2) {
        AlertDialog(
            onDismissRequest = onDone,
            title = { Text("恭喜你完成了十章剧情！") },
            text = { Text(UPDATE_NOTES) },
            confirmButton = { TextButton(onClick = onDone) { Text("重新开机") } },
        )
    }
}

@Composable
private fun BootLogo(alpha: Float, size: Int) {
    Image(
        painter = painterResource(id = R.drawable.ic_boot_logo),
        contentDescription = null,
        colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.primary.copy(alpha = alpha)),
        modifier = Modifier.size(size.dp).background(Color.Transparent),
    )
}
