package com.yokitu.yokapkos.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.yokitu.yokapkos.AppViewModel
import com.yokitu.yokapkos.data.ShizukuGate
import com.yokitu.yokapkos.data.ShizukuHelper
import com.yokitu.yokapkos.ui.components.SectionCard
import kotlinx.coroutines.delay

@Composable
fun RecoverySettingsScreen(vm: AppViewModel, onOpenRecovery: () -> Unit) {
    val context = LocalContext.current
    var allowed by remember { mutableStateOf(ShizukuGate.allowed(context)) }
    var status by remember { mutableStateOf(ShizukuHelper.statusText(context)) }

    LaunchedEffect(Unit) {
        while (true) {
            status = ShizukuHelper.statusText(context)
            delay(3000)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("恢复", style = MaterialTheme.typography.headlineSmall)

        SectionCard(title = "Shizuku", subtitle = "默认关。开了以后角色才会提这件事") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("允许角色使用 Shizuku", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        text = "心情降到 -15 时角色会自己提出来，你可以拒绝；真要执行还得二次确认，选本机 Recovery 还是 YokituOS Recovery。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = allowed,
                    onCheckedChange = {
                        allowed = it
                        ShizukuGate.setAllowed(context, it)
                        vm.notify(if (it) "已允许角色使用 Shizuku" else "已禁止角色使用 Shizuku")
                    },
                )
            }
            Text(
                text = "Shizuku 状态：" + status,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(
                onClick = {
                    if (ShizukuHelper.request()) {
                        vm.notify("已请求授权，去 Shizuku 的弹窗里点允许")
                    } else {
                        vm.notify("Shizuku 没在运行，先去启动它")
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("申请 Shizuku 授权") }
            OutlinedButton(onClick = onOpenRecovery, modifier = Modifier.fillMaxWidth()) {
                Text("看看 YokituOS Recovery")
            }
            OutlinedButton(
                onClick = {
                    if (ShizukuHelper.rebootRecovery()) {
                        vm.notify("已交给 Shizuku，马上重启到 Recovery")
                    } else {
                        vm.notify("Shizuku 还没授权，先在 Shizuku 里允许本应用")
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("立刻用 Shizuku 重启到 Recovery") }
        }

        SectionCard(title = "Recovery 菜单", subtitle = "应用内的演出，不是真刷机") {
            Text("Zecto ot — 导出", style = MaterialTheme.typography.bodyMedium)
            Text("Zecto et — 导入", style = MaterialTheme.typography.bodyMedium)
            Text("Mir ulo — 恢复出厂设置", style = MaterialTheme.typography.bodyMedium)
            Text("Ree oruct nor YokituOS — 重启回 YokituOS", style = MaterialTheme.typography.bodyMedium)
            Text(
                text = "操作：手机上下滑移动、点击确认；电视方向键或确认键。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
