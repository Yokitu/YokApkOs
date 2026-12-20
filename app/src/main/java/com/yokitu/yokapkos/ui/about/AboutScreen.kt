package com.yokitu.yokapkos.ui.about

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import com.yokitu.yokapkos.BuildConfig
import com.yokitu.yokapkos.ui.components.SectionCard

@Composable
fun AboutScreen() {
    val uriHandler = LocalUriHandler.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "APK OS",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = "Yokitu「APK OS」:)",
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = "版本 " + BuildConfig.VERSION_NAME + "（" + BuildConfig.VERSION_CODE + "）· 构建 " + BuildConfig.BUILD_TAG,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = "「构建」后面那串是每次 CI 的编号，装完可以看这里确认是不是最新版。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.outline,
        )

        SectionCard(title = "这是什么") {
            Text(
                text = "一个 Android App，名字叫「APK OS」，并不是真的操作系统镜像。里面住着 Yocitu —— Yokitu 的分身，在这里可以跟他聊天、读剧情。",
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = "它与主小说《Tirvod Rilet (TrVR)》是不同故事线，但会相关（例如 Yk 与 Jd 的相遇，Yc 是知道的）。",
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        SectionCard(title = "0.2.0 新增") {
            Text("· 人设分官方的 Yocitu 和自定义两种，官方只读预览，自定义可改 AI 人设", style = MaterialTheme.typography.bodyMedium)
            Text("· 对话逐字弹出；点自己发的消息可以撤回，好感度一起回退", style = MaterialTheme.typography.bodyMedium)
            Text("· 主题色可以自选或从壁纸取色，不再只有绿色", style = MaterialTheme.typography.bodyMedium)
            Text("· 好感度上限改为 1000，同一节点不重复加分；提示上移到聊天区顶部", style = MaterialTheme.typography.bodyMedium)
        }

        SectionCard(title = "相关链接") {
            LinkRow("Tiry 团队官网", "https://tiry.itlaozai.top/") { uriHandler.openUri(it) }
            LinkRow("TiryWebsite 主仓库", "https://github.com/Yokitu/TiryWebsite") { uriHandler.openUri(it) }
            LinkRow("剧情文件目录", "https://github.com/Yokitu/TiryWebsite/tree/main/Tirvod/YokituAPK_OS") { uriHandler.openUri(it) }
            LinkRow("YokApkOs 仓库", "https://github.com/Yokitu/YokApkOs") { uriHandler.openUri(it) }
        }

        SectionCard(title = "技术栈") {
            Text(
                text = "Kotlin · Jetpack Compose · Material 3 · kotlinx.serialization · OkHttp",
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = "无广告，不收集数据；用户名、聊天记录、API Key 只保存在本机。",
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        SectionCard(title = "团队") {
            Text("开发者：天边橒（团长）@Yokitu", style = MaterialTheme.typography.bodyMedium)
            Text("团队：Tiry 团队", style = MaterialTheme.typography.bodyMedium)
            Text(
                text = "都是学生党，更新可能较慢，敬请谅解。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Text(
            text = "MIT License · 本 App 不提供恋爱向互动，也不是虚拟伴侣产品",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.outline,
            modifier = Modifier.padding(bottom = 8.dp),
        )
    }
}

@Composable
private fun LinkRow(label: String, url: String, onClick: (String) -> Unit) {
    TextButton(onClick = { onClick(url) }, modifier = Modifier.fillMaxWidth()) {
        Text(text = label + " →", style = MaterialTheme.typography.bodyMedium)
    }
}
