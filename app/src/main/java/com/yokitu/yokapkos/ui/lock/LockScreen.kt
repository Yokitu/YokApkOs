package com.yokitu.yokapkos.ui.lock

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
 * 启动锁屏：YokituOS 要密码。
 * 电视遥控器按菜单键弹菜单。
 */
@Composable
fun LockScreen(
    style: Int,
    secret: String,
    title: String = "YokituOS",
    subtitle: String? = null,
    onUnlocked: () -> Unit,
) {
    var error by remember { mutableStateOf<String?>(null) }
    val accent = MaterialTheme.colorScheme.primary

    Surface(color = Color.Black, modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = title,
                color = Color.White,
                style = MaterialTheme.typography.headlineMedium,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle ?: "输入密码进入",
                color = Color.White.copy(alpha = 0.45f),
                style = MaterialTheme.typography.labelSmall,
            )
            Spacer(modifier = Modifier.height(28.dp))

            when (style) {
                LockStore.STYLE_PIN -> PinField(
                    secret = secret,
                    accent = accent,
                    error = error,
                    onError = { error = it },
                    onUnlocked = onUnlocked,
                )

                LockStore.STYLE_ALNUM -> AlnumField(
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
        }
    }
}

/** PIN：用 Material 输入框，不自画数字键盘 */
@Composable
private fun PinField(
    secret: String,
    accent: Color,
    error: String?,
    onError: (String?) -> Unit,
    onUnlocked: () -> Unit,
) {
    var input by remember { mutableStateOf("") }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = input,
            onValueChange = {
                onError(null)
                input = it.filter(Char::isDigit).take(16)
            },
            label = { Text("数字 PIN") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp),
        )
        if (error != null) {
            Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
        }
        OutlinedButton(
            onClick = {
                if (input == secret) onUnlocked() else {
                    onError("不对，再想想")
                    input = ""
                }
            },
            enabled = input.isNotEmpty(),
        ) { Text("解锁") }
    }
}

@Composable
private fun AlnumField(
    secret: String,
    error: String?,
    onError: (String?) -> Unit,
    onUnlocked: () -> Unit,
) {
    var input by remember { mutableStateOf("") }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp),
        )
        if (error != null) {
            Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
        }
        OutlinedButton(
            onClick = {
                if (input == secret) {
                    onUnlocked()
                } else {
                    onError("不对，再想想")
                    input = ""
                }
            },
        ) { Text("解锁", color = MaterialTheme.colorScheme.primary) }
    }
}

/** 3×3 图案：手指划过轨迹依次取点，不用逐个点 */
@Composable
private fun PatternPad(
    secret: String,
    accent: Color,
    error: String?,
    onError: (String?) -> Unit,
    onUnlocked: () -> Unit,
) {
    val path = remember { mutableStateListOf<Int>() }
    var menu by remember { mutableStateOf(false) }

    fun check() {
        val value = path.joinToString("-")
        if (value == secret) {
            onUnlocked()
        } else {
            onError("不对，再想想")
            path.clear()
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.menuKey { menu = true },
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(240.dp)
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { off ->
                            path.clear()
                            hitNode(off, size.width, path)
                        },
                        onDrag = { off, _ -> hitNode(off, size.width, path) },
                        onDragEnd = { check() },
                        onDragCancel = { path.clear() },
                    )
                },
        ) {
            CanvasPattern(path = path, accent = accent)
        }
        if (error != null) {
            Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TextButton(onClick = { onError(null); path.clear() }) {
                Text("重画", color = Color.White.copy(alpha = 0.6f))
            }
            TextButton(enabled = path.size >= 4, onClick = { check() }) { Text("解锁", color = accent) }
        }
        Text(
            text = "连续划过四个以上圆点；电视上按菜单键逐个选",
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
                    if (!path.contains(idx) && path.size < 9) path.add(idx)
                }
            } + listOf(
                "重画" to { onError(null); path.clear() },
                "解锁" to { check() },
            ),
            onDismiss = { menu = false },
        )
    }
}

/** 命中距离最近的未选圆点 */
private fun hitNode(off: Offset, boxWidth: Float, path: MutableList<Int>) {
    val step = boxWidth / 3f
    val centers = (0..8).map { i ->
        Offset(step * (i % 3) + step / 2f, step * (i / 3) + step / 2f)
    }
    val idx = centers.indexOfFirst { (it - off).getDistance() < step * 0.5f }
    if (idx >= 0 && !path.contains(idx) && path.size < 9) path.add(idx)
}

@Composable
private fun CanvasPattern(path: List<Int>, accent: Color) {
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
}
