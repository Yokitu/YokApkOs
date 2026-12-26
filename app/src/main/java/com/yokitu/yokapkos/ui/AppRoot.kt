package com.yokitu.yokapkos.ui

import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.yokitu.yokapkos.AppViewModel
import com.yokitu.yokapkos.BuildConfig
import com.yokitu.yokapkos.ChatActivity
import com.yokitu.yokapkos.R
import com.yokitu.yokapkos.SettingsActivity
import com.yokitu.yokapkos.TasksActivity
import com.yokitu.yokapkos.TiyoriumActivity
import com.yokitu.yokapkos.ui.components.SectionCard
import com.yokitu.yokapkos.ui.onboarding.OnboardingScreen
import com.yokitu.yokapkos.ui.shell.AppShell
import com.yokitu.yokapkos.ui.theme.YokTheme
import com.yokitu.yokapkos.ui.theme.hexToColor
import kotlinx.coroutines.delay

private const val UPDATE_NOTES =
    "这次更新：\n" +
        "· Tiyorium 真正上线：可选桌面，一目了然文案按早上/中午/下午/晚上/半夜换，带低电量、日期、音乐播放提醒，长按或菜单键开菜单\n" +
        "· YokituOS 能上密码了：4~16 位 PIN、字母数字混用、3×3 图案，三种随你挑；Tiyorium 不锁\n" +
        "· 锁屏长按标题可以缩回去，不输密码也能退回启动器\n" +
        "· 设置里把角色 / AI / 同步搬去了任务管理器，腾出的位置给了 Yokisogro 工坊（存 .yipp）\n" +
        "· 电视上方向键不好操作的页，按菜单键都能弹出一张动作菜单\n\n" +
        "十章都读完了，后面的世界还在搭。谢谢你把这段路走完。"

@Composable
fun AppRoot(vm: AppViewModel) {
    when {
        vm.loading -> LoadingScreen()
        !vm.settings.onboarded -> OnboardingGate(vm)
        else -> HomeScreen(vm)
    }
}

@Composable
private fun LoadingScreen() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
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

/** 主页 = 多任务菜单 */
@Composable
private fun HomeScreen(vm: AppViewModel) {
    val context = LocalContext.current

    Box(modifier = Modifier.fillMaxSize()) {
        AppShell(
            vm = vm,
            title = "YokituOS",
            subtitle = BuildConfig.VERSION_NAME + " · 多任务",
        ) {
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SectionCard(title = "现在", subtitle = "一眼就能看到的数") {
                    Text(
                        text = vm.settings.displayName + " · 好感 " + vm.affinity +
                            " · 心情 " + vm.mood + " · 糖果 " + vm.candy + " · 小花 " + vm.flower,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }

                Text("多任务", style = MaterialTheme.typography.titleMedium)

                TaskRow("聊天 / AI", "剧情、多角色对话、AI 模式") {
                    context.startActivity(Intent(context, ChatActivity::class.java))
                }
                TaskRow("任务管理器", "数值曲线、角色、AI 供应商、同步剧情、隐私仪表盘") {
                    context.startActivity(Intent(context, TasksActivity::class.java))
                }
                TaskRow("设置", "外观、备份、系统开关、Yokisogro（Scratch 式工坊）") {
                    context.startActivity(Intent(context, SettingsActivity::class.java))
                }
                TaskRow("Tiyorium", "启动器、一目了然、密码") {
                    context.startActivity(Intent(context, TiyoriumActivity::class.java))
                }

                Text(
                    text = "遇到不会用的页面，晃一下手机，或在弹窗菜单里选「查看帮助」；电视上按菜单键。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (vm.reboot) {
            RebootSequence(onDone = { vm.dismissReboot() })
        }
    }
}

@Composable
private fun TaskRow(title: String, subtitle: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** 十章读完后的象征性重启：关机 → 带 Logo 的更新开机屏 → 恭喜弹窗 */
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
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            when (step) {
                0 -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    BootLogo(alpha = 0.25f, size = 88)
                    Spacer(modifier = Modifier.height(18.dp))
                    Text("正在关机…", color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.bodyMedium)
                }

                1 -> Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 32.dp),
                ) {
                    BootLogo(alpha = 1f, size = 112)
                    Spacer(modifier = Modifier.height(22.dp))
                    Text(
                        text = "YokituOS",
                        color = Color.White,
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "YokituOS 正在更新，请不要关机，这会花些时间",
                        color = Color.White.copy(alpha = 0.75f),
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(0.7f),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = Color.White.copy(alpha = 0.15f),
                    )
                }

                else -> Unit
            }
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

@Composable
private fun BootLogo(alpha: Float, size: Int) {
    Image(
        painter = painterResource(id = R.drawable.ic_boot_logo),
        contentDescription = null,
        colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.primary.copy(alpha = alpha)),
        modifier = Modifier.size(size.dp).background(Color.Transparent),
    )
}
