package com.yokitu.yokapkos.ui.story

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.yokitu.yokapkos.AppViewModel
import com.yokitu.yokapkos.data.ShizukuGate
import com.yokitu.yokapkos.data.ShizukuHelper
import com.yokitu.yokapkos.data.StoryShell
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 剧情跑到带 shell 的节点时弹一次确认。
 * 不危险的命令确认过一次就不再问；危险命令（reboot recovery 这类）每次都问。
 */
@Composable
fun StoryShellGate(vm: AppViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val command = vm.activeNode?.shell?.trim().orEmpty()

    var pending by remember { mutableStateOf<String?>(null) }
    var danger by remember { mutableStateOf(false) }
    var seen by remember { mutableStateOf("") }
    var output by remember { mutableStateOf<String?>(null) }
    var logPath by remember { mutableStateOf("") }

    fun run(cmd: String) {
        if (!ShizukuGate.allowed(context)) {
            vm.notify("剧情要跑命令，但设置里没开「允许角色使用 Shizuku」")
            return
        }
        scope.launch {
            val text = withContext(Dispatchers.IO) { ShizukuHelper.exec(StoryShell.normalize(cmd)) }
            logPath = StoryShell.log(context, StoryShell.normalize(cmd), text)
            output = text?.take(2000) ?: "（没有输出，可能是 Shizuku 没授权）"
        }
    }

    LaunchedEffect(vm.storyId, vm.nodeId, command) {
        if (command.isBlank()) return@LaunchedEffect
        val key = (vm.storyId ?: "-") + "|" + (vm.nodeId ?: "-") + "|" + command
        if (key == seen) return@LaunchedEffect
        seen = key
        val isDanger = StoryShell.isDangerous(command)
        if (!isDanger && StoryShell.acked(context)) {
            run(command)
        } else {
            danger = isDanger
            pending = command
        }
    }

    val cmd = pending
    if (cmd != null) {
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text(if (danger) "这条指令会动到系统" else "剧情想跑一条命令") },
            text = {
                Column {
                    Text(cmd, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = if (danger) {
                            "这类命令可能重启、清数据或改系统设置，每次都要你点一次。不确定就选「跳过」。"
                        } else {
                            "只是一条只读或你看看就行的命令；确认过一次，以后同类不再打扰你。"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    pending = null
                    if (!danger) StoryShell.ack(context)
                    run(cmd)
                }) { Text("执行") }
            },
            dismissButton = { TextButton(onClick = { pending = null }) { Text("跳过") } },
        )
    }

    val out = output
    if (out != null) {
        AlertDialog(
            onDismissRequest = { output = null },
            title = { Text("命令输出") },
            text = {
                Column(modifier = Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                    Text(out, style = MaterialTheme.typography.bodySmall)
                    Text(
                        text = "已存到 " + logPath,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = { TextButton(onClick = { output = null }) { Text("知道了") } },
        )
    }
}
