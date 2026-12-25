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
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.yokitu.yokapkos.AppViewModel
import com.yokitu.yokapkos.BuildConfig
import com.yokitu.yokapkos.data.AFFINITY_MAX
import com.yokitu.yokapkos.data.CharacterDef
import com.yokitu.yokapkos.data.MOOD_MAX
import com.yokitu.yokapkos.data.OFFICIAL_MANIFEST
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
    var manifest by remember(vm.settings.manifestUrl) { mutableStateOf(vm.settings.manifestUrl) }
    var customName by remember(vm.settings.customName) { mutableStateOf(vm.settings.customName) }
    var customPersona by remember(vm.settings.customPersona) { mutableStateOf(vm.settings.customPersona) }
    var seedText by remember(vm.settings.themeSeed) { mutableStateOf(vm.settings.themeSeed) }
    var newCharacter by remember { mutableStateOf("") }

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

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("设置", style = MaterialTheme.typography.headlineSmall)

        SectionCard(title = "账户", subtitle = "角色对你的称呼，只存在本机") {
            SettingField(label = "用户名", value = name, onValueChange = { name = it }, placeholder = "2–16 个字符")
        }

        SectionCard(title = "角色", subtitle = "多角色：不只两个人，可以自己加、自己配色") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !vm.isCustomPersona,
                    onClick = { vm.setPersonaMode(0) },
                    label = { Text("官方剧情角色") },
                )
                FilterChip(
                    selected = vm.isCustomPersona,
                    onClick = { vm.setPersonaMode(1) },
                    label = { Text("自定义单角色") },
                )
            }

            if (vm.isCustomPersona) {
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
                Button(onClick = { vm.saveCustomPersona(customName, customPersona) }, modifier = Modifier.fillMaxWidth()) {
                    Text("保存角色设定")
                }
            } else {
                vm.characters.forEach { c ->
                    CharacterRow(vm = vm, character = c, activeId = vm.settings.activeCharacterId)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newCharacter,
                        onValueChange = { newCharacter = it },
                        label = { Text("新角色名字") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                    )
                    Button(onClick = {
                        vm.addCharacter(newCharacter)
                        newCharacter = ""
                    }) { Text("添加") }
                }
            }
        }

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
            SettingField(label = "Base URL", value = baseUrl, onValueChange = { baseUrl = it }, placeholder = "https://api.openai.com/v1")
            SettingField(
                label = "API Key",
                value = apiKey,
                onValueChange = { apiKey = it },
                placeholder = "sk-…",
                visualTransformation = PasswordVisualTransformation(),
            )
            SettingField(label = "模型", value = model, onValueChange = { model = it }, placeholder = "gpt-4o-mini")
            Button(onClick = { vm.saveProfile(name, baseUrl, apiKey, model) }, modifier = Modifier.fillMaxWidth()) {
                Text("保存")
            }
            Text(
                text = "Key 只存在本机 DataStore，不会跟着代码上传。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        SectionCard(title = "剧情同步", subtitle = "只收 manifest 地址，manifest 里顺便写角色信息") {
            if (vm.isCustomPersona) {
                SettingField(
                    label = "manifest 地址",
                    value = manifest,
                    onValueChange = { manifest = it },
                    placeholder = "https://你的域名/…/manifest.json",
                )
            } else {
                InfoRow("manifest", OFFICIAL_MANIFEST)
                Text(
                    text = "官方剧情人设下地址是锁定的，改不了；想读自己的剧情，先在「角色」里切到自定义单角色。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline,
                )
            }
            Button(
                onClick = { vm.syncStories(manifest) },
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
                text = "manifest.json 写成 [\"01.json\",\"02.json\"] 或 {\"files\":[…],\"characters\":[…]} 都可以；文件按 manifest 同目录拉。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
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
            ) { Text("导出备份（backup_日期_时间.ykos）") }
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

        SectionCard(title = "系统", subtitle = "让它更像一台机器") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("晃动查看说明", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        text = "有意灵一下手机，弹当前页面的用法；误触可以去这里关掉",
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
}

@Composable
private fun CharacterRow(vm: AppViewModel, character: CharacterDef, activeId: String) {
    val active = character.key == activeId
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RadioButton(selected = active, onClick = { vm.setActiveCharacter(character.key) })
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = character.name + if (character.official) " · 官方" else "",
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                    text = character.persona.take(28).ifBlank { "（还没写人设）" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (!character.official) {
                TextButton(onClick = { vm.removeCharacter(character.key) }) { Text("删除") }
            }
        }
        if (active) EditCharacter(vm, character)
    }
}

@Composable
private fun EditCharacter(vm: AppViewModel, character: CharacterDef) {
    var editName by remember(character.key, character.name) { mutableStateOf(character.name) }
    var light by remember(character.key, character.light) { mutableStateOf(character.light) }
    var dark by remember(character.key, character.dark) { mutableStateOf(character.dark) }
    var persona by remember(character.key, character.persona) { mutableStateOf(character.persona) }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(start = 40.dp)) {
        SettingField(
            label = "角色名",
            value = editName,
            onValueChange = { editName = it },
            placeholder = "角色名",
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = light,
                onValueChange = { light = it },
                label = { Text("亮色 #RRGGBB") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = dark,
                onValueChange = { dark = it },
                label = { Text("暗色 #RRGGBB") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f),
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(modifier = Modifier.size(24.dp).clip(CircleShape).background(hexToColor(light) ?: MaterialTheme.colorScheme.primary))
            Box(modifier = Modifier.size(24.dp).clip(CircleShape).background(hexToColor(dark) ?: MaterialTheme.colorScheme.surfaceVariant))
            Text("对白配色预览", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (character.official) {
            Text(
                text = "官方人设锁着，只能改配色。\n" + OfficialPersona.SUMMARY,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            SettingField(
                label = "人设",
                value = persona,
                onValueChange = { persona = it },
                placeholder = "这个角色怎么说话、在意什么",
                singleLine = false,
                minLines = 3,
            )
        }
        Button(
            onClick = {
                vm.saveCharacter(
                    character.copy(
                        name = editName.trim().ifBlank { character.name },
                        light = light.trim().ifEmpty { character.light },
                        dark = dark.trim().ifEmpty { character.dark },
                        persona = if (character.official) character.persona else persona,
                    ),
                )
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("保存这个角色") }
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

private fun backupStamp(): String =
    SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())

private fun formatTime(timestamp: Long): String {
    if (timestamp <= 0L) return "从未同步"
    return SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(timestamp))
}
