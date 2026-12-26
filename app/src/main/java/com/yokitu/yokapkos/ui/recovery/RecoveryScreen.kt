package com.yokitu.yokapkos.ui.recovery

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/** 应用内的 YokituOS Recovery：一个能看、能按、能滑的演出屏。不做真刷机。 */
@Composable
fun RecoveryScreen(
    isTv: Boolean,
    version: String,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onFactoryReset: () -> Unit,
    onReboot: () -> Unit,
) {
    var index by remember { mutableIntStateOf(0) }
    var confirmReset by remember { mutableStateOf(false) }
    var drag by remember { mutableFloatStateOf(0f) }
    val focus = remember { FocusRequester() }

    fun activate(i: Int) {
        when (i) {
            0 -> onExport()
            1 -> onImport()
            2 -> confirmReset = true
            else -> onReboot()
        }
    }

    val codes = listOf("Zecto ot", "Zecto et", "Mir ulo", "Ree oruct nor YokituOS")
    val labels = listOf("导出", "导入", "恢复出厂设置", "重启回 YokituOS")

    LaunchedEffect(Unit) { focus.requestFocus() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(focus)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) {
                    false
                } else {
                    when (event.key) {
                        Key.DirectionUp -> {
                            index = (index + codes.size - 1) % codes.size
                            true
                        }

                        Key.DirectionDown -> {
                            index = (index + 1) % codes.size
                            true
                        }

                        Key.DirectionCenter, Key.Enter -> {
                            activate(index)
                            true
                        }

                        else -> false
                    }
                }
            }
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = { drag = 0f },
                    onDragEnd = {
                        if (drag > 40f) {
                            index = (index + codes.size - 1) % codes.size
                        } else if (drag < -40f) {
                            index = (index + 1) % codes.size
                        }
                        drag = 0f
                    },
                    onVerticalDrag = { _, delta -> drag += delta },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp).padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "YokituOS Recovery",
                color = Color.White,
                style = MaterialTheme.typography.titleLarge,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = version,
                color = Color.White.copy(alpha = 0.45f),
                style = MaterialTheme.typography.labelSmall,
            )
            Spacer(modifier = Modifier.height(28.dp))

            codes.forEachIndexed { i, code ->
                val chosen = i == index
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .background(
                            color = if (chosen) Color.White.copy(alpha = 0.10f) else Color.Transparent,
                            shape = RoundedCornerShape(10.dp),
                        )
                        .clickable {
                            if (i == index) activate(i) else index = i
                        }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = if (chosen) "▸ " + code else code,
                        color = if (chosen) Color.White else Color.White.copy(alpha = 0.62f),
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = labels[i],
                        color = if (chosen) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.35f),
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }

            Spacer(modifier = Modifier.height(30.dp))
            Text(
                text = if (isTv) "方向键切换 · 确认键选择" else "上下滑动切换 · 点击确认",
                color = Color.White.copy(alpha = 0.5f),
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
            )
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Mir ulo") },
            text = {
                Text(
                    "恢复出厂设置会清掉设置、角色、聊天记录、好感度与进度，回到第一次打开的样子。" +
                        "Shizuku 授权不在本应用里，不用管。要继续吗？",
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmReset = false
                    onFactoryReset()
                }) { Text("恢复出厂设置") }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) { Text("回到上一屏") }
            },
        )
    }
}
