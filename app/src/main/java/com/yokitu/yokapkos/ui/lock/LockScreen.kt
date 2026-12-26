package com.yokitu.yokapkos.ui.lock

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.yokitu.yokapkos.data.LockStore
import com.yokitu.yokapkos.ui.components.TvMenuDialog
import com.yokitu.yokapkos.ui.components.menuKey

/**
 * 启动锁屏：YokituOS 要密码，Tiyorium 不要。
 * 长按标题可以「缩回去」；电视遥控器按菜单键弹菜单。
 */
@Composable
fun LockScreen(
    style: Int,
    secret: String,
    title: String = "YokituOS",
    subtitle: String? = null,
    onUnlocked: () -> Unit,
    onDismiss: () -> Unit,
) {
    var error by remember { mutableStateOf<String?>(null) }
    var menu by remember { mutableStateOf(false) }
    val accent = MaterialTheme.colorScheme.primary

    Surface(color = Color.Black, modifier = Modifier.fillMaxSize().menuKey { menu = true }) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = title,
                color = Color.White,
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.pointerInput(Unit) { detectTapGestures(onLongPress = { onDismiss() }) },
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle ?: "长按标题可以缩回去",
                color = Color.White.copy(alpha = 0.45f),
                style = MaterialTheme.typography.labelSmall,
            )
            Spacer(modifier = Modifier.height(28.dp))

            when (style) {
                LockStore.STYLE_PIN -> PinPad(
                    secret = secret,
                    accent = accent,
                    error = error,
                    onError = { error = it },
                    onUnlocked = onUnlocked,
                )

                LockStore.STYLE_ALNUM -> AlnumPad(
                    secret = secret,
                    error = error,
                    onError = { error = it },
                    onUnlocked = onUnlocked,
                )

                LockStore.STYLE_PATTERN -> PatternPad(
                    secret = secret,
                    accent = accent,
                    error = error,
                    onError = { error = it },
                    onUnlocked = onUnlocked,
                )

                else -> {
                    Text("没有设置密码", color = Color.White.copy(alpha = 0.7f))
                    TextButton(onClick = onUnlocked) { Text("进入", color = accent) }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
            TextButton(onClick = onDismiss) { Text("缩回去", color = Color.White.copy(alpha = 0.5f)) }
        }
    }

    if (menu) {
        TvMenuDialog(
            title = "YokituOS",
            items = listOf(
                "缩回去" to { onDismiss() },
                "说明：密码在 Tiyorium 设置里改" to {},
            ),
            onDismiss = { menu = false },
        )
    }
}

@Composable
private fun PinPad(
    secret: String,
    accent: Color,
    error: String?,
    onError: (String?) -> Unit,
    onUnlocked: () -> Unit,
) {
    var input by remember { mutableStateOf("") }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = if (input.isEmpty()) "输入 PIN" else "●".repeat(input.length),
            color = if (input.isEmpty()) Color.White.copy(alpha = 0.4f) else Color.White,
            style = MaterialTheme.typography.titleLarge,
        )
        if (error != null) {
            Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
        }
        Spacer(modifier = Modifier.height(16.dp))
        val rows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf("删", "0", "好"),
        )
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                row.forEach { key ->
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .background(Color.White.copy(alpha = 0.08f), MaterialTheme.shapes.large)
                            .clickable {
                                onError(null)
                                when (key) {
                                    "删" -> if (input.isNotEmpty()) input = input.dropLast(1)
                                    "好" -> if (input == secret) onUnlocked() else {
                                        onError("不对，再想想")
                                        input = ""
                                    }

                                    else -> if (input.length < 16) input += key
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = key,
                            color = if (key == "好") accent else Color.White,
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun AlnumPad(
    secret: String,
    error: String?,
    onError: (String?) -> Unit,
    onUnlocked: () -> Unit,
) {
    var input by remember { mutableStateOf("") }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        OutlinedTextField(
            value = input,
            onValueChange = {
                onError(null)
                if (it.length <= 16) input = it
            },
            label = { Text("密码（4~16 位，字母数字混用）") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
            modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp),
        )
        if (error != null) {
            Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
        }
        Spacer(modifier = Modifier.height(10.dp))
        TextButton(onClick = {
            if (input == secret) {
                onUnlocked()
            } else {
                onError("不对，再想想")
                input = ""
            }
        }) { Text("解锁", color = MaterialTheme.colorScheme.primary) }
    }
}

@Composable
private fun PatternPad(
    secret: String,
    accent: Color,
    error: String?,
    onError: (String?) -> Unit,
    onUnlocked: () -> Unit,
) {
    var path by remember { mutableStateOf(listOf<Int>()) }
    var menu by remember { mutableStateOf(false) }

    fun check() {
        val value = path.joinToString("-")
        if (value == secret) {
            onUnlocked()
        } else {
            onError("不对，再想想")
            path = emptyList()
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.menuKey { menu = true },
    ) {
        Box(modifier = Modifier.size(240.dp)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val step = size.width / 3f
                val centers = (0..8).map { i ->
                    Offset(step * (i % 3) + step / 2f, step * (i / 3) + step / 2f)
                }
                for (i in 0 until path.size - 1) {
                    drawLine(
                        color = accent,
                        start = centers[path[i]],
                        end = centers[path[i + 1]],
                        strokeWidth = 6f,
                    )
                }
                centers.forEachIndexed { i, c ->
                    drawCircle(
                        color = if (path.contains(i)) accent else Color.White.copy(alpha = 0.25f),
                        radius = 14f,
                        center = c,
                    )
                }
            }
            Column(modifier = Modifier.fillMaxSize()) {
                for (r in 0..2) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        for (c in 0..2) {
                            val idx = r * 3 + c
                            Box(
                                modifier = Modifier.size(80.dp).clickable {
                                    onError(null)
                                    if (!path.contains(idx) && path.size < 9) path = path + idx
                                },
                            )
                        }
                    }
                }
            }
        }
        if (error != null) {
            Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TextButton(onClick = {
                onError(null)
                path = emptyList()
            }) { Text("重画", color = Color.White.copy(alpha = 0.6f)) }
            TextButton(
                enabled = path.size >= 4,
                onClick = { check() },
            ) { Text("解锁", color = accent) }
        }
        Text(
            text = "依次点四个以上圆点；电视上按菜单键逐个选",
            color = Color.White.copy(alpha = 0.4f),
            style = MaterialTheme.typography.labelSmall,
            textAlign = TextAlign.Center,
        )
    }

    if (menu) {
        TvMenuDialog(
            title = "图案：按顺序选点",
            items = (0..8).map { idx ->
                ("第 " + (path.size + 1) + " 步：点 " + (idx / 3 + 1) + " 行 " + (idx % 3 + 1) + " 列") to {
                    onError(null)
                    if (!path.contains(idx) && path.size < 9) path = path + idx
                }
            } + listOf(
                "重画" to {
                    onError(null)
                    path = emptyList()
                },
                "解锁" to { check() },
            ),
            onDismiss = { menu = false },
        )
    }
}
