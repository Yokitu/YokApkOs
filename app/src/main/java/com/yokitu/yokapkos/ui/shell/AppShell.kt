package com.yokitu.yokapkos.ui.shell

import android.content.Context
import android.content.res.Configuration
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.yokitu.yokapkos.AppViewModel
import com.yokitu.yokapkos.BuildConfig
import com.yokitu.yokapkos.YokApp
import com.yokitu.yokapkos.data.ShizukuGate
import com.yokitu.yokapkos.data.ShizukuHelper
import com.yokitu.yokapkos.ui.recovery.RecoveryScreen
import com.yokitu.yokapkos.ui.story.StoryShellGate
import com.yokitu.yokapkos.ui.theme.YokTheme
import com.yokitu.yokapkos.ui.theme.hexToColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

/** 任何页面都能叫出 Recovery */
val LocalOpenRecovery = staticCompositionLocalOf<() -> Unit> { {} }

private const val NATIVE_WARNING =
    "最后警告\n\n" +
        "如果操作不当，有可能会对本机造成破坏。\n\n" +
        "在类原生安卓Recovery中，手机重启完成后，按音量键切换到“Power off”，再按电源键确认，即可重启退出Recovery。\n\n" +
        "你的部分应用，如Shizuku，重启玩要重新激活。\n\n" +
        "如果你不确定接下来会发生什么，请点击“回到上一屏”，选择“启动YokituOS Recovery”，重启后，上下滑动或按遥控器上下键，选择“Ree oruct nor YokituOS”即可恢复。"

private fun stampNow(): String = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())

/** 每个 Activity 共用的外壳：主题、标题行、帮助、摇一摇、Shizuku、Recovery。 */
@Composable
fun AppShell(
    vm: AppViewModel,
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    showHeader: Boolean = true,
    body: @Composable ColumnScope.() -> Unit,
) {
    val themeMode = vm.settings.themeMode
    val dark = when (themeMode) {
        1 -> false
        2 -> true
        else -> isSystemInDarkTheme()
    }
    val seed = hexToColor(vm.settings.themeSeed)
    val context = LocalContext.current
    val app = context.applicationContext as YokApp
    val scope = rememberCoroutineScope()
    val configuration = LocalConfiguration.current
    val isTv = (configuration.uiMode and Configuration.UI_MODE_TYPE_MASK) == Configuration.UI_MODE_TYPE_TELEVISION

    YokTheme(darkTheme = dark, seed = seed) {
        val snackbar = remember { SnackbarHostState() }
        var showHelp by remember { mutableStateOf(false) }
        var recovery by remember { mutableStateOf(false) }
        var askShizuku by remember { mutableStateOf(false) }
        var nativeWarn by remember { mutableStateOf(false) }
        var armed by remember { mutableStateOf(true) }
        var countdown by remember { mutableIntStateOf(10) }

        val toast = vm.toast
        LaunchedEffect(toast) {
            if (toast != null) {
                snackbar.showSnackbar(toast)
                vm.consumeToast()
            }
        }

        ShakeWatcher(enabled = vm.settings.shakeHelp && !isTv) { showHelp = true }

        LaunchedEffect(vm.mood) {
            if (vm.mood <= -15 && armed && !app.shizukuAsked && ShizukuGate.allowed(context)) {
                askShizuku = true
                app.shizukuAsked = true
                armed = false
            }
            if (vm.mood > -15) armed = true
        }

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

        BackHandler(enabled = onBack != null) { onBack?.invoke() }

        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Box(modifier = Modifier.fillMaxSize()) {
                CompositionLocalProvider(LocalOpenRecovery provides { recovery = true }) {
                    Scaffold(
                        topBar = {
                            if (showHeader) Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (onBack != null) {
                                    TextButton(onClick = onBack) { Text("← 主页") }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(title, style = MaterialTheme.typography.titleMedium)
                                    if (!subtitle.isNullOrBlank()) {
                                        Text(
                                            text = subtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                if (isTv) {
                                    Text(
                                        text = "方向键移动 · 确认键选择",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(end = 12.dp),
                                    )
                                }
                            }
                        },
                        snackbarHost = { SnackbarHost(hostState = snackbar) },
                    ) { padding ->
                        Column(
                            modifier = Modifier.fillMaxSize().padding(padding),
                            content = body,
                        )
                    }
                }

                if (recovery) {
                    RecoveryScreen(
                        isTv = isTv,
                        version = "YokituOS " + BuildConfig.VERSION_NAME,
                        onExport = { exportLauncher.launch("backup_" + stampNow() + ".ykos") },
                        onImport = { importLauncher.launch(arrayOf("*/*")) },
                        onFactoryReset = {
                            recovery = false
                            vm.clearChat()
                            vm.resetProgress()
                            vm.replayOnboarding()
                            vm.notify("恢复出厂设置完成")
                        },
                        onReboot = {
                            recovery = false
                            vm.notify("已重启回 YokituOS")
                        },
                    )
                }

                StoryShellGate(vm)
            }
        }

        if (showHelp) {
            AlertDialog(
                onDismissRequest = { showHelp = false },
                title = { Text(title + " · 这一页怎么用") },
                text = {
                    Text(
                        "遇到不知道怎么用的页面，晃一下手机、或者在弹窗菜单里选「查看帮助」。电视上按菜单键。\n\n（不想看到这个弹窗，可以到设置里关掉晃动提示。）",
                    )
                },
                confirmButton = { TextButton(onClick = { showHelp = false }) { Text("知道了") } },
            )
        }

        if (askShizuku) {
            AlertDialog(
                onDismissRequest = { askShizuku = false },
                title = { Text(vm.settings.displayName + " 想动一下系统") },
                text = {
                    Text("……本枟现在心情不太好。能把 Shizuku 借我用一下吗？\n\n我想重启到 Recovery。你要是不想，现在就拒我也行。")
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
                text = { Text(NATIVE_WARNING) },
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
