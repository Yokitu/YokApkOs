package com.yokitu.yokapkos.ui.yokisogro

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.yokitu.yokapkos.AppViewModel
import com.yokitu.yokapkos.ui.components.TvMenuDialog
import com.yokitu.yokapkos.ui.components.menuKey
import com.yokitu.yokapkos.ui.shell.AppShell

/** 剧本块：像 Scratch 一样一格一格摆 */
data class YippBlock(
    val type: Int,
    val text: String = "",
    val amount: Int = 0,
)

private val BLOCK_NAMES = listOf("旁白", "台词", "选项", "好感变化", "心情变化")

@Composable
fun YokisogroScreen(vm: AppViewModel) {
    val context = LocalContext.current
    var title by remember { mutableStateOf(vm.settings.displayName + "的剧情") }
    val blocks = remember { mutableStateListOf(YippBlock(0)) }
    var reading by remember { mutableStateOf(false) }
    var readAt by remember { mutableIntStateOf(0) }
    var menu by remember { mutableStateOf(false) }

    val saveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            val ok = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(toYipp(title, blocks).toByteArray()) }
                    ?: error("no stream")
            }.isSuccess
            vm.notify(if (ok) "已存成 .yipp" else "存不下，换个位置再试")
        }
    }

    fun share() {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, toYipp(title, blocks))
        }
        context.startActivity(Intent.createChooser(intent, "分享剧情"))
    }

    AppShell(vm = vm, title = "Yokisogro", subtitle = "Scratch 式剧情工坊 · .yipp") {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .menuKey { menu = true }
                .pointerInput(Unit) { detectTapGestures(onLongPress = { menu = true }) },
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("剧情名字（也是文件名）") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Text("摆块", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "一条直线往下跑的剧本；要分支就先摆几个「选项」块。电视上按菜单键，手机长按，中间的内容也能加块、试读、保存。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            blocks.forEachIndexed { index, block ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = (index + 1).toString() + " · " + BLOCK_NAMES.getOrElse(block.type) { "旁白" },
                            style = MaterialTheme.typography.labelLarge,
                        )
                        if (block.type == 3 || block.type == 4) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = {
                                    blocks[index] = block.copy(amount = block.amount - 1)
                                }) { Text("−1") }
                                Text(
                                    text = (if (block.amount >= 0) "+" else "") + block.amount,
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                TextButton(onClick = {
                                    blocks[index] = block.copy(amount = block.amount + 1)
                                }) { Text("+1") }
                            }
                        } else {
                            OutlinedTextField(
                                value = block.text,
                                onValueChange = { blocks[index] = block.copy(text = it) },
                                label = { Text("内容") },
                                minLines = 2,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TextButton(onClick = {
                                if (index > 0) {
                                    val prev = blocks[index - 1]
                                    blocks[index - 1] = block
                                    blocks[index] = prev
                                }
                            }) { Text("上移") }
                            TextButton(onClick = {
                                if (index < blocks.size - 1) {
                                    val next = blocks[index + 1]
                                    blocks[index + 1] = block
                                    blocks[index] = next
                                }
                            }) { Text("下移") }
                            TextButton(onClick = { blocks.removeAt(index) }) { Text("删掉") }
                        }
                    }
                }
            }

            Text("加一块", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                BLOCK_NAMES.forEachIndexed { type, label ->
                    FilterChip(
                        selected = false,
                        onClick = { blocks.add(YippBlock(type)) },
                        label = { Text(label) },
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    readAt = 0
                    reading = true
                }) { Text("试读") }
                Button(onClick = { saveLauncher.launch(safeName(title) + ".yipp") }) { Text("保存 .yipp") }
                OutlinedButton(onClick = { share() }) { Text("分享") }
            }

            Text(
                text = ".yipp 是一份 JSON：version 1、name、blocks（type / text / amount），后面直接拿去喂给聊天。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (menu) {
        TvMenuDialog(
            title = "Yokisogro",
            items = listOf(
                BLOCK_NAMES[0] to { blocks.add(YippBlock(0)) },
                BLOCK_NAMES[1] to { blocks.add(YippBlock(1)) },
                BLOCK_NAMES[2] to { blocks.add(YippBlock(2)) },
                BLOCK_NAMES[3] to { blocks.add(YippBlock(3)) },
                BLOCK_NAMES[4] to { blocks.add(YippBlock(4)) },
                "试读" to {
                    readAt = 0
                    reading = true
                },
                "保存 .yipp" to { saveLauncher.launch(safeName(title) + ".yipp") },
                "分享" to { share() },
            ),
            onDismiss = { menu = false },
        )
    }

    if (reading) {
        val block = blocks.getOrNull(readAt)
        AlertDialog(
            onDismissRequest = { reading = false },
            title = { Text(title) },
            text = {
                if (block == null) {
                    Text("到底了。", textAlign = TextAlign.Start)
                } else {
                    Text(
                        when (block.type) {
                            3 -> "好感 " + (if (block.amount >= 0) "+" else "") + block.amount
                            4 -> "心情 " + (if (block.amount >= 0) "+" else "") + block.amount
                            else -> block.text
                        },
                    )
                }
            },
            confirmButton = { TextButton(onClick = { readAt += 1 }) { Text("下一块") } },
            dismissButton = { TextButton(onClick = { reading = false }) { Text("关掉") } },
        )
    }
}

private fun safeName(raw: String): String {
    val cleaned = raw.trim().replace("/", "_").replace("\\", "_")
    return cleaned.ifBlank { "未命名" }
}

private fun quote(raw: String): String =
    "\"" + raw.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n") + "\""

private fun toYipp(title: String, blocks: List<YippBlock>): String {
    val body = blocks.joinToString(",") { b ->
        "{\"type\":" + b.type + ",\"text\":" + quote(b.text) + ",\"amount\":" + b.amount + "}"
    }
    return "{\"version\":1,\"name\":" + quote(title) + ",\"blocks\":[" + body + "]}"
}
