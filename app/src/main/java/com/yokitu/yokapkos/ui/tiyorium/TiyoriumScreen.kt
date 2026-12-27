package com.yokitu.yokapkos.ui.tiyorium

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.BatteryManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
    var glance by remember { mutableStateOf(GlanceStore.load(context)) }
    var now by remember { mutableStateOf(Date()) }
    var battery by remember { mutableIntStateOf(100) }
    var charging by remember { mutableStateOf(false) }
    var music by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var drawer by remember { mutableStateOf(false) }
    var favorites by remember { mutableStateOf<List<AppEntry>>(emptyList()) }
    var favTick by remember { mutableIntStateOf(0) }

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

    // 常用应用：点开过的排前面，最多四个
    LaunchedEffect(favTick) {
        favorites = withContext(Dispatchers.IO) {
            val all = AppIndex.load(context)
            val byId = all.associateBy { it.packageName }
            LauncherStore.top(context, 4).mapNotNull { byId[it] }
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

    BackHandler(enabled = drawer) { drawer = false }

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
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(modifier = Modifier.height(40.dp))
            Text(
                text = clock,
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = day,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(28.dp))

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("一目了然", style = MaterialTheme.typography.labelMedium)
                    }
                    Text(
                        text = GlanceStore.forHour(glance, hour),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Text(
                        text = vm.settings.displayName + " 在这里，好感 " + vm.affinity + " · 心情 " + vm.mood,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (battery <= 15 && !charging) {
                        Text(
                            text = "电量只剩 " + battery + "%，找个地方充一会儿吧",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    if (music) {
                        Text(
                            text = "♪ 正在放音乐",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            FavoritesRow(
                favorites = favorites,
                onOpen = { entry ->
                    LauncherStore.bump(context, entry.packageName)
                    AppIndex.open(context, entry.packageName)
                    favTick++
                },
                onAll = { drawer = true },
            )

            Spacer(modifier = Modifier.height(20.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TiyoriumAction("YokituOS") { onOpenYokituOS() }
                TiyoriumAction("任务") { onOpenTasks() }
                TiyoriumAction("设置") { onOpenLauncherSettings() }
            }

            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "菜单键 / 长按打开菜单 · 电量 " + battery + "%" + if (charging) "（充电中）" else "",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.outline,
                textAlign = TextAlign.Center,
            )
        }

        if (drawer) {
            AppDrawer(onClose = {
                drawer = false
                favTick++
            })
        }
    }

    if (menu) {
        TvMenuDialog(
            title = "Tiyorium",
            items = listOf(
                "全部应用" to { drawer = true },
                "启动器设置（密码 / 一目了然）" to { onOpenLauncherSettings() },
                "进 YokituOS" to { onOpenYokituOS() },
                "任务管理器" to { onOpenTasks() },
                "说明：密码只在 YokituOS 用，这里不锁" to {},
            ),
            onDismiss = { menu = false },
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
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
        )
    }
}
