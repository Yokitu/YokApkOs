package com.yokitu.yokapkos.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.yokitu.yokapkos.AppViewModel
import com.yokitu.yokapkos.ui.home.ChatScreen
import com.yokitu.yokapkos.ui.onboarding.OnboardingScreen
import com.yokitu.yokapkos.ui.settings.SettingsScreen
import com.yokitu.yokapkos.ui.shell.AppShell
import com.yokitu.yokapkos.ui.shell.AppTab
import com.yokitu.yokapkos.ui.shell.AppTabs
import com.yokitu.yokapkos.ui.shell.BootScreen
import com.yokitu.yokapkos.ui.tasks.TaskManagerScreen
import com.yokitu.yokapkos.ui.theme.YokTheme
import com.yokitu.yokapkos.ui.theme.hexToColor
import kotlinx.coroutines.delay

private const val UPDATE_NOTES =
    "十章都读完了，后面的世界还在搭。谢谢你把这段路走完。"

@Composable
fun AppRoot(vm: AppViewModel) {
    when {
        vm.loading -> BootScreen(text = "开机中……", spinning = true)
        !vm.settings.onboarded -> OnboardingGate(vm)
        else -> MainShell(vm)
    }
}

@Composable
private fun OnboardingGate(vm: AppViewModel) {
    val themeMode = vm.settings.themeMode
    val dark = when (themeMode) {
        1 -> false
        2 -> true
        else -> isSystemInDarkTheme()
    }
    YokTheme(darkTheme = dark, seed = hexToColor(vm.settings.themeSeed)) {
        val snackbar = remember { SnackbarHostState() }
        val toast = vm.toast
        LaunchedEffect(toast) {
            if (toast != null) {
                snackbar.showSnackbar(toast)
                vm.consumeToast()
            }
        }
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            OnboardingScreen(vm, snackbar)
        }
    }
}

/** 主界面：聊天 / 任务管理器 / 设置 三个标签，共用一个 Activity */
@Composable
private fun MainShell(vm: AppViewModel) {
    var tab by remember { mutableStateOf(AppTab.CHAT) }

    AppShell(
        vm = vm,
        title = "YokituOS",
        showHeader = false,
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val wide = maxWidth >= 600.dp
            Column(modifier = Modifier.fillMaxSize()) {
                AppTabs(selected = tab, onSelect = { tab = it })
                Box(modifier = Modifier.weight(1f)) {
                    when (tab) {
                        AppTab.CHAT -> ChatScreen(vm, wide = wide)
                        AppTab.TASKS -> TaskManagerScreen(vm)
                        AppTab.SETTINGS -> SettingsScreen(vm)
                    }
                }
            }
        }
    }

    if (vm.reboot) {
        RebootSequence(onDone = { vm.dismissReboot() })
    }
}

/** 十章读完后的象征性重启：关机 → 开机屏 → 恭喜弹窗 */
@Composable
private fun RebootSequence(onDone: () -> Unit) {
    var step by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        delay(1600)
        step = 1
    }
    LaunchedEffect(step) {
        if (step == 1) {
            delay(4200)
            step = 2
        }
    }

    Surface(color = Color.Black, modifier = Modifier.fillMaxSize()) {
        when (step) {
            0 -> BootScreen(text = "关机……")
            1 -> BootScreen(text = "正在更新 YokituOS，请不要关机……")
            else -> Unit
        }
    }

    if (step == 2) {
        AlertDialog(
            onDismissRequest = onDone,
            title = { Text("恭喜你完成了十章剧情！") },
            text = { Text(UPDATE_NOTES) },
            confirmButton = { TextButton(onClick = onDone) { Text("重新开机") } },
        )
    }
}
