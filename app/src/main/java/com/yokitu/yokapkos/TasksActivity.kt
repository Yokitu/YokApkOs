package com.yokitu.yokapkos

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.yokitu.yokapkos.ui.shell.AppShell
import com.yokitu.yokapkos.ui.tasks.TaskManagerScreen

/** 任务管理器：统计、角色、AI 供应商、同步、隐私仪表盘 */
class TasksActivity : ComponentActivity() {

    private val viewModel: AppViewModel by lazy { (application as YokApp).vm }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppShell(
                vm = viewModel,
                title = "任务管理器",
                subtitle = "过去的数值、角色、AI 供应商、剧情同步、隐私仪表盘",
                onBack = { finish() },
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    TaskManagerScreen(viewModel)
                }
            }
        }
    }
}
