package com.yokitu.yokapkos.ui.settings

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.yokitu.yokapkos.AppViewModel
import com.yokitu.yokapkos.BuildConfig
import com.yokitu.yokapkos.data.AFFINITY_MAX
import com.yokitu.yokapkos.data.LockStore
import com.yokitu.yokapkos.data.MOOD_MAX
import com.yokitu.yokapkos.ui.components.SectionCard
import com.yokitu.yokapkos.ui.components.SettingField
import com.yokitu.yokapkos.ui.theme.ThemePresets
import com.yokitu.yokapkos.ui.theme.extractSeedColor
import com.yokitu.yokapkos.ui.theme.hexToColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 设置页：外观、备份、系统；角色 / AI / 同步在任务管理器 */
@Composable
fun SettingsScreen(vm: AppViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var name by remember(vm.settings.userName) { mutableStateOf(vm.settings.userName) }
    var seedText by remember(vm.settings.themeSeed) { mutableStateOf(vm.settings.themeSeed) }
    var askExtension by remember { mutableStateOf(false) }
    var lockSettings by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(contract = ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val hex = withContext(Dispatchers.IO) { extractSeedColor(context, uri) }
                if (hex == null) vm.notify("这张图取不到颜色，换一张试试") else {
                    vm.setThemeSeed(hex, fromWallpaper = true)
                    vm.notify("已从图片取色：" + hex)
                }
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
                }
            }
        }
    }

    if (lockSettings) {
        LockSettingsScreen(vm = vm, onBack = { lockSettings = false })
        return
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("设置", style = MaterialTheme.typography.headlineSmall)

        SectionCard(title = "称呼", subtitle = "作为所有角色的默认称呼；可在角色里单独改，只存在本机") {
            SettingField(label = "称呼（默认）", value = name, onValueChange = { name = it }, placeholder = "2–16 个字符")
            Button(
                onClick = {
                    vm.saveProfile(name, vm.settings.aiBaseUrl, vm.settings.aiApiKey, vm.settings.aiModel)
                    vm.notify("称呼已保存")
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("保存称呼") }
        }

        SectionCard(title = "TurboWarp 扩展", subtitle = "剧情工坊以浏览器扩展形式提供，本地草稿、不回写官档") {
            Text(
                text = "角色切换、AI 供应商、剧情同步都在任务管理器；这里只留扩展入口。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = { askExtension = true },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("下载 TurboWarp 扩展") }
        }

        SectionCard(title = "外观", subtitle = "主题色不锁死；开机 Logo 也跟着变色") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeChip(label = "跟随系统", mode = 0, vm = vm)
                ThemeChip(label = "浅色", mode = 1, vm = vm)
                ThemeChip(label = "深色", mode = 2, vm = vm)
            }

            Text("主题色", style = MaterialTheme.typography.labelLarge)
            ThemePresets.chunked(4).forEach { rowPresets ->
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    rowPresets.forEach { preset ->
                        val color = hexToColor(preset.hex) ?: MaterialTheme.colorScheme.primary
                        val selected = vm.settings.themeSeed.equals(preset.hex, ignoreCase = true)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable { vm.setThemeSeed(preset.hex) },
                        ) {
                            Box(
                                modifier = Modifier.size(40.dp).clip(CircleShape).background(color).border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant,
                                    shape = CircleShape,
                                ),
                            )
                            Text(preset.label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 4.dp))
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("从壁纸 / 图片取色") }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = seedText,
                    onValueChange = { seedText = it },
                    label = { Text("自定义色值 #RRGGBB") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f),
                )
                Button(onClick = {
                    if (hexToColor(seedText) == null) vm.notify("色值要写成 #RRGGBB")
                    else {
                        vm.setThemeSeed(seedText)
                        vm.notify("主题色已更新")
                    }
                }) { Text("应用") }
            }
        }

        SectionCard(title = "数据") {
            Text(
                text = "好感度 " + vm.affinity + "（" + AFFINITY_MAX + " 封顶，可为负） · 心情 " + vm.mood +
                    "（" + MOOD_MAX + "，单次不超过 ±15） · 糖果 " + vm.candy + " · 小花 " + vm.flower,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(onClick = { vm.clearChat() }, modifier = Modifier.fillMaxWidth()) { Text("清空聊天记录") }
            OutlinedButton(onClick = { vm.resetProgress() }, modifier = Modifier.fillMaxWidth()) { Text("重置好感度、心情与进度") }
            OutlinedButton(
                onClick = { exportLauncher.launch("backup_" + backupStamp() + ".ykos") },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("导出备份") }
            OutlinedButton(
                onClick = { importLauncher.launch(arrayOf("*/*")) },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("从备份恢复") }
            Text(
                text = "备份里放着设置、角色、聊天记录、奖励和进度，也会带上 API Key，别随便发给别人。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.outline,
            )
            OutlinedButton(onClick = { vm.replayOnboarding() }, modifier = Modifier.fillMaxWidth()) {
                Text("重新观看新手引导")
            }
        }

        SectionCard(title = "隐私", subtitle = "锁屏密码与本机权限") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("锁屏密码", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        text = LockStore.styleName(LockStore.style(context)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OutlinedButton(onClick = { lockSettings = true }) { Text("设置") }
            }
        }

        SectionCard(title = "系统", subtitle = "让它更像一台机器") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("晃动查看说明", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        text = "有意晃一下手机，弹当前页面的用法；误触可以去这里关掉",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = vm.settings.shakeHelp, onCheckedChange = { vm.setShakeHelp(it) })
            }
        }

        Text(
            text = "YokituOS " + BuildConfig.VERSION_NAME + " · 构建 " + BuildConfig.BUILD_TAG + " · Tiry 团队 · MIT License",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.outline,
            modifier = Modifier.padding(bottom = 8.dp),
        )
    }

    if (askExtension) {
        AlertDialog(
            onDismissRequest = { askExtension = false },
            title = { Text("下载 TurboWarp 扩展？") },
            text = { Text("将在浏览器打开扩展脚本：\n" + EXTENSION_URL) },
            confirmButton = {
                TextButton(onClick = {
                    askExtension = false
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(EXTENSION_URL)))
                    }
                }) { Text("打开") }
            },
            dismissButton = { TextButton(onClick = { askExtension = false }) { Text("算了") } },
        )
    }
}

private const val EXTENSION_URL = "https://tiry.itlaozai.top/sb3/tiryextension.js"

@Composable
private fun ThemeChip(label: String, mode: Int, vm: AppViewModel) {
    FilterChip(
        selected = vm.settings.themeMode == mode,
        onClick = { vm.setThemeMode(mode) },
        label = { Text(label) },
    )
}

private fun backupStamp(): String =
    SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())
