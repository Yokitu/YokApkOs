package com.yokitu.yokapkos

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.yokitu.yokapkos.ui.settings.RecoverySettingsScreen
import com.yokitu.yokapkos.ui.settings.SettingsScreen
import com.yokitu.yokapkos.ui.shell.AppShell
import com.yokitu.yokapkos.ui.shell.LocalOpenRecovery

/** 设置：原有设置 + 恢复页（Shizuku 门控）；Yokisogro 工坊后续也放这里 */
class SettingsActivity : ComponentActivity() {

    private val viewModel: AppViewModel by lazy { (application as YokApp).vm }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppShell(
                vm = viewModel,
                title = "设置",
                subtitle = "角色、AI、同步、外观、备份、系统开关",
                onBack = { finish() },
            ) {
                var page by remember { mutableIntStateOf(0) }
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                    TextButton(onClick = { page = 0 }) { Text("设置") }
                    TextButton(onClick = { page = 1 }) { Text("恢复") }
                }
                Box(modifier = Modifier.fillMaxSize()) {
                    if (page == 0) {
                        SettingsScreen(viewModel)
                    } else {
                        RecoverySettingsScreen(viewModel, onOpenRecovery = LocalOpenRecovery.current)
                    }
                }
            }
        }
    }
}
