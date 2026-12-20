package com.yokitu.yokapkos.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.yokitu.yokapkos.AppViewModel
import com.yokitu.yokapkos.BuildConfig
import com.yokitu.yokapkos.ui.components.SectionCard
import com.yokitu.yokapkos.ui.components.SettingField
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(vm: AppViewModel) {
    var name by remember(vm.settings.userName) { mutableStateOf(vm.settings.userName) }
    var baseUrl by remember(vm.settings.aiBaseUrl) { mutableStateOf(vm.settings.aiBaseUrl) }
    var apiKey by remember(vm.settings.aiApiKey) { mutableStateOf(vm.settings.aiApiKey) }
    var model by remember(vm.settings.aiModel) { mutableStateOf(vm.settings.aiModel) }
    var persona by remember(vm.settings.aiPersona) { mutableStateOf(vm.settings.aiPersona) }
    var owner by remember(vm.settings.storyOwner) { mutableStateOf(vm.settings.storyOwner) }
    var repo by remember(vm.settings.storyRepo) { mutableStateOf(vm.settings.storyRepo) }
    var path by remember(vm.settings.storyPath) { mutableStateOf(vm.settings.storyPath) }
    var site by remember(vm.settings.storySite) { mutableStateOf(vm.settings.storySite) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("设置", style = MaterialTheme.typography.headlineSmall)

        SectionCard(title = "账户", subtitle = "Yocitu 对你的称呼，只存在本机") {
            SettingField(
                label = "用户名",
                value = name,
                onValueChange = { name = it },
                placeholder = "2–16 个字符",
            )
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
            SettingField(
                label = "人设补充（可选）",
                value = persona,
                onValueChange = { persona = it },
                placeholder = "例如：说话更冷淡一点，多用短句",
                singleLine = false,
                minLines = 3,
            )
            Button(
                onClick = { vm.saveProfile(name, baseUrl, apiKey, model, persona) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("保存")
            }
            Text(
                text = "Key 只存在本机的 DataStore 里，不会跟着代码上传。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        SectionCard(title = "剧情同步", subtitle = "先走网站直链，不通再换 GitHub / CDN 线路") {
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

        SectionCard(title = "外观") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeChip(label = "跟随系统", mode = 0, vm = vm)
                ThemeChip(label = "浅色", mode = 1, vm = vm)
                ThemeChip(label = "深色", mode = 2, vm = vm)
            }
        }

        SectionCard(title = "数据") {
            OutlinedButton(onClick = { vm.clearChat() }, modifier = Modifier.fillMaxWidth()) {
                Text("清空聊天记录")
            }
            OutlinedButton(onClick = { vm.resetProgress() }, modifier = Modifier.fillMaxWidth()) {
                Text("重置好感度与进度")
            }
            OutlinedButton(onClick = { vm.replayOnboarding() }, modifier = Modifier.fillMaxWidth()) {
                Text("重新观看新手引导")
            }
        }

        Text(
            text = "APK OS " + BuildConfig.VERSION_NAME + " · Tiry 团队 · MIT License",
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

private fun formatTime(timestamp: Long): String {
    if (timestamp <= 0L) return "从未同步"
    val formatter = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault())
    return formatter.format(Date(timestamp))
}
