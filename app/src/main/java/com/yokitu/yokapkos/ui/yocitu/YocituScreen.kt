package com.yokitu.yokapkos.ui.yocitu

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.yokitu.yokapkos.AppViewModel
import com.yokitu.yokapkos.data.AFFINITY_MAX
import com.yokitu.yokapkos.data.ChatRole
import com.yokitu.yokapkos.ui.components.SectionCard

@Composable
fun YocituScreen(vm: AppViewModel, onOpenSettings: () -> Unit) {
    val talkCount = vm.messages.count { it.role == ChatRole.YOCITU.name || it.role == ChatRole.USER.name }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = vm.personaName,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Text(
                    text = if (vm.isCustomPersona) "自定义角色 · 由你设定" else "Yokitu 的分身 · APK OS 的住客",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatPill("好感度", vm.affinity.toString() + "/" + AFFINITY_MAX)
                    StatPill("对话", talkCount.toString())
                    StatPill("章节", vm.stories.size.toString())
                }
                LinearProgressIndicator(
                    progress = { vm.affinity.toFloat() / AFFINITY_MAX.toFloat() },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        if (vm.isCustomPersona) {
            SectionCard(title = "角色设定") {
                Text(
                    text = vm.settings.customPersona.ifBlank { "还没写设定，去「设置 → 角色」里补一段。" },
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            SectionCard(title = "怎么相处") {
                Text("· 剧情模式只能读你自己同步的剧情（官方剧情不会同步）", style = MaterialTheme.typography.bodyMedium)
                Text("· AI 模式下会用你在设置里写的人设，可以随便改", style = MaterialTheme.typography.bodyMedium)
                Text("· 自定义角色的好感度与官方分开计，上限同样是 " + AFFINITY_MAX, style = MaterialTheme.typography.bodyMedium)
            }
            SectionCard(title = "一点说明") {
                Text(
                    text = "自定义角色只存在你自己的手机上；官方 Yocitu 的人设是锁定的，想读官方剧情就切回「Yocitu（官方）」。",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        } else {
            SectionCard(title = "他是谁") {
                Text(
                    text = "Yocitu 是 Yokitu 的分身，一个说话有点冷的男生。他住在这个叫「APK OS」的 App 里，负责跟你讲话、把剧情念完，顺便假装这台手机是一个系统。",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = "他知道自己只是个 App 里的角色，也知道你随时会关掉屏幕。这两件事他都不介意。",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            SectionCard(title = "世界观") {
                Text(
                    text = "APK OS 是独立的一条故事线，跟主小说《Tirvod Rilet (TrVR)》不是同一条时间线，但两边的人物和事件会互相串门——比如 Yk 和 Jd 是怎么认识的，Yc 是知道的。",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            SectionCard(title = "怎么相处") {
                Text("· 主页就是聊天窗口，剧情模式下点「继续」推进", style = MaterialTheme.typography.bodyMedium)
                Text("· 出现选项时选一个，会影响好感度（0–" + AFFINITY_MAX + "）", style = MaterialTheme.typography.bodyMedium)
                Text("· 在设置里同步剧情后，没网也能读", style = MaterialTheme.typography.bodyMedium)
                Text("· 打开 AI 模式可以自由对话（需要自己填 API）", style = MaterialTheme.typography.bodyMedium)
                Text("· 点自己发过的消息可以撤回，进度一起回退", style = MaterialTheme.typography.bodyMedium)
            }

            SectionCard(title = "一点说明") {
                Text(
                    text = "这不是虚拟伴侣，也不做恋爱向互动。他更像一个坐在你手机里的角色：会接话、会吐槽、会记得你叫什么。好感度只是关系熟络程度的记分牌，不是别的什么。",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }

        OutlinedButton(onClick = onOpenSettings, modifier = Modifier.fillMaxWidth()) {
            Text("去设置里调整")
        }
    }
}

@Composable
private fun StatPill(label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.10f),
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(text = label, style = MaterialTheme.typography.labelSmall)
            Text(text = value, style = MaterialTheme.typography.labelMedium)
        }
    }
}
