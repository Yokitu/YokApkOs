package com.yokitu.yokapkos.ui.tiyorium

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.yokitu.yokapkos.AppViewModel
import com.yokitu.yokapkos.data.GlanceStore
import com.yokitu.yokapkos.data.LockStore
import kotlinx.coroutines.launch

/** 启动器设置：密码样式 + 一目了然文案 */
@Composable
fun TiyoriumSettingsScreen(vm: AppViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var style by remember { mutableIntStateOf(LockStore.style(context)) }
    var pin by remember { mutableStateOf("") }
    var alnum by remember { mutableStateOf("") }
    var picked by remember { mutableStateOf(listOf<Int>()) }
    var glance by remember { mutableStateOf(GlanceStore.load(context)) }
    var msg by remember { mutableStateOf<String?>(null) }

    fun commitLock() {
        when (style) {
            LockStore.STYLE_NONE -> {
                LockStore.clear(context)
                msg = "已关掉启动密码"
            }

            LockStore.STYLE_PIN -> {
                if (pin.length in 4..16 && pin.all { it.isDigit() }) {
                    LockStore.save(context, LockStore.STYLE_PIN, pin)
                    msg = "PIN 已保存"
                } else {
                    msg = "PIN 要 4~16 位、只能数字"
                }
            }

            LockStore.STYLE_ALNUM -> {
                if (alnum.length in 4..16) {
                    LockStore.save(context, LockStore.STYLE_ALNUM, alnum)
                    msg = "密码已保存"
                } else {
                    msg = "密码要 4~16 位"
                }
            }

            else -> {
                if (picked.size >= 4) {
                    LockStore.save(context, LockStore.STYLE_PATTERN, picked.joinToString("-"))
                    msg = "图案已保存"
                } else {
                    msg = "图案至少连 4 个点"
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("← 返回") }
            Text("Tiyorium 设置", style = MaterialTheme.typography.titleLarge)
        }

        Text(
            text = "启动密码（只锁 YokituOS，Tiyorium 不要密码）",
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = "当前：" + LockStore.styleName(LockStore.style(context)),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = style == LockStore.STYLE_NONE,
                onClick = { style = LockStore.STYLE_NONE },
                label = { Text("不用") },
            )
            FilterChip(
                selected = style == LockStore.STYLE_PIN,
                onClick = { style = LockStore.STYLE_PIN },
                label = { Text("数字 PIN") },
            )
            FilterChip(
                selected = style == LockStore.STYLE_ALNUM,
                onClick = { style = LockStore.STYLE_ALNUM },
                label = { Text("字母数字") },
            )
            FilterChip(
                selected = style == LockStore.STYLE_PATTERN,
                onClick = { style = LockStore.STYLE_PATTERN },
                label = { Text("3×3 图案") },
            )
        }

        when (style) {
            LockStore.STYLE_PIN -> OutlinedTextField(
                value = pin,
                onValueChange = { if (it.length <= 16) pin = it.filter { c -> c.isDigit() } },
                label = { Text("新 PIN（4~16 位）") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                modifier = Modifier.fillMaxWidth(),
            )

            LockStore.STYLE_ALNUM -> OutlinedTextField(
                value = alnum,
                onValueChange = { if (it.length <= 16) alnum = it },
                label = { Text("新密码（4~16 位，字母数字混用）") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                modifier = Modifier.fillMaxWidth(),
            )

            LockStore.STYLE_PATTERN -> {
                Text("依次点圆点，至少 4 个", style = MaterialTheme.typography.bodySmall)
                for (r in 0..2) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        for (c in 0..2) {
                            val idx = r * 3 + c
                            val order = picked.indexOf(idx)
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (order >= 0) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceVariant,
                                    )
                                    .clickable {
                                        if (order < 0 && picked.size < 9) picked = picked + idx
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = if (order >= 0) (order + 1).toString() else "",
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { picked = emptyList() }) { Text("重选") }
                    Text("已选 " + picked.size + " 点", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        TextButton(onClick = { commitLock() }) { Text("保存密码") }

        HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))

        Text("「一目了然」文案", style = MaterialTheme.typography.titleMedium)
        Text(
            text = "早上 5~8 / 中午 9~12 / 下午 13~17 / 晚上 18~22 / 半夜 23~4；未开锁是锁屏上的字样。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        GlanceField("早上", glance.morning) { glance = glance.copy(morning = it) }
        GlanceField("中午", glance.noon) { glance = glance.copy(noon = it) }
        GlanceField("下午", glance.afternoon) { glance = glance.copy(afternoon = it) }
        GlanceField("晚上", glance.evening) { glance = glance.copy(evening = it) }
        GlanceField("半夜", glance.midnight) { glance = glance.copy(midnight = it) }
        GlanceField("未开锁", glance.locked) { glance = glance.copy(locked = it) }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = {
                GlanceStore.save(context, glance)
                msg = "文案已保存"
            }) { Text("保存文案") }
            TextButton(onClick = {
                scope.launch {
                    val ok = GlanceStore.syncFrom(context, vm.settings.manifestUrl)
                    glance = GlanceStore.load(context)
                    msg = if (ok) "已从剧本源同步" else "没拉下来，先看下网络和地址"
                }
            }) { Text("从剧本源同步") }
        }

        if (msg != null) {
            Text(msg.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun GlanceField(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth(),
    )
}
