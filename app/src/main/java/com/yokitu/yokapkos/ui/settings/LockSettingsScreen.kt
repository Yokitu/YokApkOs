package com.yokitu.yokapkos.ui.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.yokitu.yokapkos.AppViewModel
import com.yokitu.yokapkos.data.LockStore

/** 设置 > 隐私：锁屏密码的设置 / 修改 / 清除 */
@Composable
fun LockSettingsScreen(vm: AppViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    var style by remember { mutableStateOf(LockStore.style(context)) }
    var first by remember { mutableStateOf("") }
    var second by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val patternPath = remember { mutableStateListOf<Int>() }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("← 返回") }
            Text("锁屏密码", style = MaterialTheme.typography.titleMedium)
        }

        Text(
            text = "当前：" + LockStore.styleName(style),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        // 方式选择
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            MethodOption(LockStore.STYLE_PIN, "数字 PIN", style) { style = it; first = ""; second = ""; patternPath.clear() }
            MethodOption(LockStore.STYLE_ALNUM, "字母数字", style) { style = it; first = ""; second = ""; patternPath.clear() }
            MethodOption(LockStore.STYLE_PATTERN, "图案", style) { style = it; first = ""; second = ""; patternPath.clear() }
        }

        when (style) {
            LockStore.STYLE_PIN -> {
                OutlinedTextField(
                    value = first,
                    onValueChange = { first = it.filter(Char::isDigit).take(16) },
                    label = { Text("数字 PIN") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = second,
                    onValueChange = { second = it.filter(Char::isDigit).take(16) },
                    label = { Text("再输一遍") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            LockStore.STYLE_ALNUM -> {
                OutlinedTextField(
                    value = first,
                    onValueChange = { if (it.length <= 16) first = it },
                    label = { Text("密码（4~16 位，字母数字混用）") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = second,
                    onValueChange = { if (it.length <= 16) second = it },
                    label = { Text("再输一遍") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            LockStore.STYLE_PATTERN -> {
                Text(
                    text = "连续划过四个以上圆点，轨迹会作为图案",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                PatternRecorder(path = patternPath)
                Text(
                    text = "已选 " + patternPath.size + " 个点",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            else -> Text("未设置密码")
        }

        if (error != null) {
            Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = {
                    val secret = when (style) {
                        LockStore.STYLE_PATTERN -> patternPath.joinToString("-")
                        else -> first
                    }
                    when {
                        style == LockStore.STYLE_NONE -> { error = "先选一种方式" }
                        style == LockStore.STYLE_PATTERN && patternPath.size < 4 -> { error = "图案至少四个点" }
                        style != LockStore.STYLE_PATTERN && (secret.length < 4 || secret.length > 16) -> { error = "密码要 4~16 位" }
                        style != LockStore.STYLE_PATTERN && first != second -> { error = "两遍输入不一致" }
                        else -> {
                            LockStore.save(context, style, secret)
                            vm.notify("锁屏密码已保存")
                            onBack()
                        }
                    }
                },
                modifier = Modifier.weight(1f),
            ) { Text("保存") }

            OutlinedButton(
                onClick = {
                    LockStore.clear(context)
                    style = LockStore.STYLE_NONE
                    first = ""; second = ""; patternPath.clear()
                    vm.notify("已清除锁屏密码")
                },
                modifier = Modifier.weight(1f),
            ) { Text("清除密码") }
        }
    }
}

@Composable
private fun MethodOption(
    value: Int,
    label: String,
    current: Int,
    onSelect: (Int) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        RadioButton(selected = current == value, onClick = { onSelect(value) })
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun PatternRecorder(path: MutableList<Int>) {
    Box(
        modifier = Modifier
            .size(220.dp)
            .align(Alignment.CenterHorizontally)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { off -> path.clear(); hit(off, size.width, path) },
                    onDrag = { off, _ -> hit(off, size.width, path) },
                    onDragEnd = { },
                    onDragCancel = { path.clear() },
                )
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = size.width / 3f
            val centers = (0..8).map { i ->
                Offset(step * (i % 3) + step / 2f, step * (i / 3) + step / 2f)
            }
            for (i in 0 until path.size - 1) {
                drawLine(Color(0xFF4DD0B1), centers[path[i]], centers[path[i + 1]], strokeWidth = 6f)
            }
            centers.forEachIndexed { i, c ->
                drawCircle(
                    color = if (path.contains(i)) Color(0xFF4DD0B1) else Color.White.copy(alpha = 0.25f),
                    radius = 14f,
                    center = c,
                )
            }
        }
    }
}

private fun hit(off: Offset, boxWidth: Float, path: MutableList<Int>) {
    val step = boxWidth / 3f
    val centers = (0..8).map { i ->
        Offset(step * (i % 3) + step / 2f, step * (i / 3) + step / 2f)
    }
    val idx = centers.indexOfFirst { (it - off).getDistance() < step * 0.5f }
    if (idx >= 0 && !path.contains(idx) && path.size < 9) path.add(idx)
}
