package com.yokitu.yokapkos.ui.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.yokitu.yokapkos.AppViewModel
import com.yokitu.yokapkos.data.AFFINITY_MAX
import com.yokitu.yokapkos.ui.components.SectionCard

@Composable
fun OnboardingScreen(vm: AppViewModel, snackbarHostState: SnackbarHostState) {
    var step by rememberSaveable { mutableStateOf(0) }
    var name by rememberSaveable { mutableStateOf(vm.settings.userName) }
    var error by remember { mutableStateOf<String?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "APK OS",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = (step + 1).toString() + " / 3",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { (step + 1) / 3f },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(20.dp))

            Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                when (step) {
                    0 -> IntroStep()
                    1 -> TutorialStep()
                    else -> NameStep(
                        name = name,
                        error = error,
                        onNameChange = {
                            name = it
                            error = null
                        },
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (step > 0) {
                    OutlinedButton(onClick = { step -= 1 }, modifier = Modifier.weight(1f)) {
                        Text("上一步")
                    }
                }
                Button(
                    onClick = {
                        if (step < 2) {
                            step += 1
                        } else {
                            val trimmed = name.trim()
                            if (trimmed.length < 2) {
                                error = "用户名至少 2 个字符"
                            } else {
                                vm.completeOnboarding(trimmed)
                            }
                        }
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(if (step < 2) "下一步" else "进入 APK OS")
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp),
        )
    }
}

@Composable
private fun IntroStep() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("欢迎来到 APK OS", style = MaterialTheme.typography.headlineMedium)
        Text(
            text = "先说清楚：它不是一个真的操作系统，只是一个叫这个名字的 Android App。",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = "这里住着 Yocitu —— Yokitu 的分身。屏幕亮起来的时候，他就在那儿。",
            style = MaterialTheme.typography.bodyLarge,
        )
        SectionCard(title = "你会遇到") {
            Bullet("主页是一个聊天窗口，所有对话都在里面")
            Bullet("剧情模式：点「继续」推进，遇到选项就选一个")
            Bullet("AI 模式：填上自己的 API，就能自由聊天")
            Bullet("角色页：里面的人是谁、你现在用什么人设")
        }
        Text(
            text = "下一步讲怎么开始。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.outline,
        )
    }
}

@Composable
private fun TutorialStep() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("新手教程", style = MaterialTheme.typography.headlineMedium)
        Text(
            text = "四件小事，看完就能上手。",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        SectionCard(title = "1 · 聊天窗口怎么用") {
            Text(
                text = "主页顶栏是章节名和好感度，中间是对话，下面是按钮。剧情模式里没有输入框，点「继续」让 Yocitu 一句一句把话说完（逐字显示，点一下可以立即看完）。",
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = "自己发出去的消息轻点一下就能撤回，会先问一句确认；确认后这条之后的记录和好感度一起回退。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        SectionCard(title = "2 · 剧情从哪里来") {
            Text(
                text = "设置 → 剧情同步，填 GitHub 仓库和目录（默认已填 Yokitu/TiryWebsite 的 Tirvod/YokituAPK_OS），点同步就会把全部剧情 JSON 拉到本机，之后没网也能读。",
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = "内置了一章示例，同步之前也能先玩。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        SectionCard(title = "3 · AI 模式（可选）") {
            Text(
                text = "想要自由聊天，就去设置里填 Base URL、API Key、模型名（任何 OpenAI 兼容接口都行）。AI 模式和剧情共用同一个窗口，但 AI 模式不会加减好感度。",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        SectionCard(title = "4 · 好感度与角色") {
            Text(
                text = "不同选项加的好感度不同，范围 0–" + AFFINITY_MAX + "；同一个节点只发一次，来回跑不会刷分。它只是关系熟络程度的记分牌，随时可以在设置里清空重来。",
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = "想换个说话的人，就去设置 → 角色：官方 Yocitu 的人设锁定不可改，自定义角色可以自己写人设、读自己的剧情。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun NameStep(name: String, error: String?, onNameChange: (String) -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("最后一步：起个用户名", style = MaterialTheme.typography.headlineMedium)
        Text(
            text = "Yocitu 会用这个名字叫你。它只保存在这台手机上，不会上传。",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
            value = name,
            onValueChange = onNameChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("用户名") },
            placeholder = { Text("2–16 个字符") },
            singleLine = true,
            isError = error != null,
            supportingText = { Text(error ?: "比如你常用的网名就行") },
            shape = RoundedCornerShape(12.dp),
        )
        Text(
            text = "准备好就点下面的按钮，APK OS 就开机了。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.outline,
        )
    }
}

@Composable
private fun Bullet(text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "·",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.width(280.dp),
        )
    }
}
