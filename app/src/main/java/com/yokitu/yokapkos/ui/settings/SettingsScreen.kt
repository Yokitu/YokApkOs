package com.yokitu.yokapkos.ui.settings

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
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.yokitu.yokapkos.AppViewModel
import com.yokitu.yokapkos.BuildConfig
import com.yokitu.yokapkos.data.AFFINITY_MAX
import com.yokitu.yokapkos.data.OFFICIAL_STORY_OWNER
import com.yokitu.yokapkos.data.OFFICIAL_STORY_PATH
import com.yokitu.yokapkos.data.OFFICIAL_STORY_REPO
import com.yokitu.yokapkos.data.OFFICIAL_STORY_SITE
import com.yokitu.yokapkos.data.OfficialPersona
import com.yokitu.yokapkos.ui.components.InfoRow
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

@Composable
fun SettingsScreen(vm: AppViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var name by remember(vm.settings.userName) { mutableStateOf(vm.settings.userName) }
    var baseUrl by remember(vm.settings.aiBaseUrl) { mutableStateOf(vm.settings.aiBaseUrl) }
    var apiKey by remember(vm.settings.aiApiKey) { mutableStateOf(vm.settings.aiApiKey) }
    var model by remember(vm.settings.aiModel) { mutableStateOf(vm.settings.aiModel) }
    var owner by remember(vm.settings.storyOwner) { mutableStateOf(vm.settings.storyOwner) }
    var repo by remember(vm.settings.storyRepo) { mutableStateOf(vm.settings.storyRepo) }
    var path by remember(vm.settings.storyPath) { mutableStateOf(vm.settings.storyPath) }
    var site by remember(vm.settings.storySite) { mutableStateOf(vm.settings.storySite) }
    var customName by remember(vm.settings.customName) { mutableStateOf(vm.settings.customName) }
    var customPersona by remember(vm.settings.customPersona) { mutableStateOf(vm.settings.customPersona) }
    var seedText by remember(vm.settings.themeSeed) { mutableStateOf(vm.settings.themeSeed) }

    val picker = rememberLauncherForActivityResult(contract = ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val hex = withContext(Dispatchers.IO) { extractSeedColor(context, uri) }
                if (hex == null) {
                    vm.notify("这张图取不到颜色，换一张试试")
                } else {
                    vm.setThemeSeed(hex, fromWallpaper = true)
                    vm.notify("已从图片取色：" + hex)
                }
            }
        }
    }

    // 导出备份：文件名 backup_日期_时间.ykos
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            val text = vm.exportBackup()
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(text.toByteArray())
                        } ?: error("open failed")
                    }.isSuccess
                }
                vm.notify(if (ok) "备份已保存" else "备份保存失败，换个位置再试")
            }
        }
    }

    // 从备份恢复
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("设置", style = MaterialTheme.typography.headlineSmall)

        SectionCard(title = "账户", subtitle = "角色对你的称呼，只存在本机") {
            SettingField(
                label = "用户名",
                value = name,
                onValueChange = { name = it },
                placeholder = "2–16 个字符",
            )
        }

        // ---------- 角色 ----------
        SectionCard(title = "角色", subtitle = "官方 Yocitu 人设锁定；也可以自己造一个") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !vm.isCustomPersona,
                    onClick = { vm.setPersonaMode(0) },
                    label = { Text("Yocitu（官方）") },
                )
                FilterChip(
                    selected = vm.isCustomPersona,
                    onClick = { vm.setPersonaMode(1) },
                    label = { Text("自定义") },
                )
            }
            if (!vm.isCustomPersona) {
                Text("官方人设（只读预览）", style = MaterialTheme.typography.labelLarge)
                Text(
                    text = OfficialPersona.SUMMARY,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "官方人设不能改，AI 模式也固定用它，只作预览。想改就切到「自定义」。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline,
                )
            } else {
                SettingField(
                    label = "角色名",
                    value = customName,
                    onValueChange = { customName = it },
                    placeholder = "自定义角色",
                )
                SettingField(
                    label = "AI 人设（可改）",
                    value = customPersona,
                    onValueChange = { customPersona = it },
                    placeholder = "例如：一台爱吐槽的旧电脑，说话一问一答",
                    singleLine = false,
                    minLines = 4,
                )
                Button(
                    onClick = { vm.saveCustomPersona(customName, customPersona) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("保存角色设定")
                }
                Text(
                    text = "自定义角色不读官方剧情（切换时已同步的章节会被清空）；要读自己的剧情，在下面的同步里换成你自己的仓库。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // ---------- AI ----------
        SectionCard(title = "AI 对话", subtitle = "任何 OpenAI 兼容接口：Base URL + Key + 模型名") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("AI 模式", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        text = "关掉就是剧情模式",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = vm.settings.useAiMode, onCheckedChange = { vm.setMode(it) })
            }
            SettingField(
                label = "Base URL",
                value = baseUrl,
                onValueChange = { baseUrl = it },
                placeholder = "https://api.openai.com/v1",
            )
            SettingField(
                label = "API Key",
                value = apiKey,
                onValueChange = { apiKey = it },
                placeholder = "sk-…",
                visualTransformation = PasswordVisualTransformation(),
            )
            SettingField(
                label = "模型",
                value = model,
                onValueChange = { model = it },
                placeholder = "gpt-4o-mini",
            )
            Button(
                onClick = { vm.saveProfile(name, baseUrl, apiKey, model) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("保存")
            }
            Text(
                text = "人设在上面「角色」里改；Key 只存在本机 DataStore，不会跟着代码上传。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // ---------- 剧情同步 ----------
        SectionCard(
            title = "剧情同步",
            subtitle = if (vm.isCustomPersona) {
                "自定义角色：可以同步你自己仓库里的剧情"
            } else {
                "先走网站直链，不通再换 GitHub / CDN 线路"
            },
        ) {
            if (vm.isCustomPersona) {
                SettingField(label = "Owner", value = owner, onValueChange = { owner = it })
                SettingField(label = "Repo", value = repo, onValueChange = { repo = it })
                SettingField(
                    label = "路径",
                    value = path,
                    onValueChange = { path = it },
                    placeholder = "Tirvod/YokituAPK_OS",
                )
                SettingField(
                    label = "加速域名",
                    value = site,
                    onValueChange = { site = it },
                    placeholder = "tiry.itlaozai.top",
                )
            } else {
                // 官方 Yocitu 人设：剧情路径锁死，用户不能改
                InfoRow("Owner", OFFICIAL_STORY_OWNER)
                InfoRow("Repo", OFFICIAL_STORY_REPO)
                InfoRow("路径", OFFICIAL_STORY_PATH)
                InfoRow("加速域名", OFFICIAL_STORY_SITE)
                Text(
                    text = "官方 Yocitu 人设下路径是锁定的，改不了；想换成自己的仓库，先在「角色」里切到自定义。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline,
                )
            }
            Button(
                onClick = { vm.syncStories(owner, repo, path, site) },
                enabled = !vm.syncBusy,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (vm.syncBusy) "同步中…" else "同步剧情")
            }
            Text(
                text = "当前可用章节：" + vm.stories.size + " · 上次同步：" + formatTime(vm.settings.lastSyncAt),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "加速域名填自己网站的域名（如 tiry.itlaozai.top），会优先用它直链下载，不限流；留空则只走 GitHub 官方线路。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // ---------- 外观 ----------
        SectionCard(title = "外观", subtitle = "主题色不再锁死绿色：可以自己挑，也可以从壁纸取色") {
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
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .border(
                                        width = if (selected) 3.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant,
                                        shape = CircleShape,
                                    ),
                            )
                            Text(
                                text = preset.label,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("从壁纸 / 图片取色")
            }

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
                    if (hexToColor(seedText) == null) {
                        vm.notify("色值要写成 #RRGGBB")
                    } else {
                        vm.setThemeSeed(seedText)
                        vm.notify("主题色已更新")
                    }
                }) {
                    Text("应用")
                }
            }
            Text(
                text = if (vm.settings.themeSeedSource == 1) {
                    "当前主题色：" + vm.settings.themeSeed + "（从壁纸取的）"
                } else {
                    "当前主题色：" + vm.settings.themeSeed
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // ---------- 数据 ----------
        SectionCard(title = "数据") {
            Text(
                text = "好感度范围 0–" + AFFINITY_MAX + "；同一节点只发一次，来回跑不会重复加。点自己发的消息可以撤回，记录和好感度一起回退。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(onClick = { vm.clearChat() }, modifier = Modifier.fillMaxWidth()) {
                Text("清空聊天记录")
            }
            OutlinedButton(onClick = { vm.resetProgress() }, modifier = Modifier.fillMaxWidth()) {
                Text("重置好感度与进度")
            }
            OutlinedButton(
                onClick = { exportLauncher.launch("backup_" + backupStamp() + ".ykos") },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("导出备份（backup_日期_时间.ykos）")
            }
            OutlinedButton(
                onClick = { importLauncher.launch(arrayOf("*/*")) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("从备份恢复")
            }
            Text(
                text = "备份里放着设置、聊天记录和进度，也会带上 API Key，别随便发给别人。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.outline,
            )
            OutlinedButton(onClick = { vm.replayOnboarding() }, modifier = Modifier.fillMaxWidth()) {
                Text("重新观看新手引导")
            }
        }

        Text(
            text = "YokituOS " + BuildConfig.VERSION_NAME + " · 构建 " + BuildConfig.BUILD_TAG + " · Tiry 团队 · MIT License",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.outline,
            modifier = Modifier.padding(bottom = 8.dp),
        )
    }
}

@Composable
private fun ThemeChip(label: String, mode: Int, vm: AppViewModel) {
    FilterChip(
        selected = vm.settings.themeMode == mode,
        onClick = { vm.setThemeMode(mode) },
        label = { Text(label) },
    )
}

/** 备份文件名里的日期+时间，形如 20261220_2157 */
private fun backupStamp(): String =
    SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())

private fun formatTime(timestamp: Long): String {
    if (timestamp <= 0L) return "从未同步"
    val formatter = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault())
    return formatter.format(Date(timestamp))
}
