package com.yokitu.yokapkos

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import com.yokitu.yokapkos.ui.theme.YokTheme
import com.yokitu.yokapkos.ui.theme.hexToColor
import com.yokitu.yokapkos.ui.tiyorium.TiyoriumScreen

/** Tiyorium：自研启动器，不要密码，长按开菜单 */
class TiyoriumActivity : ComponentActivity() {

    private val viewModel: AppViewModel by lazy { (application as YokApp).vm }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm = viewModel
            YokTheme(
                darkTheme = when (vm.settings.themeMode) {
                    1 -> false
                    2 -> true
                    else -> isSystemInDarkTheme()
                },
                seed = hexToColor(vm.settings.themeSeed),
            ) {
                TiyoriumScreen(
                    vm = vm,
                    onOpenYokituOS = {
                        startActivity(Intent(this, MainActivity::class.java))
                    },
                    onOpenTasks = {
                        startActivity(Intent(this, TasksActivity::class.java))
                    },
                    onOpenLauncherSettings = {
                        startActivity(Intent(this, TiyoriumSettingsActivity::class.java))
                    },
                )
            }
        }
    }
}

/** 启动器设置（从长按菜单或主页进来） */
class TiyoriumSettingsActivity : ComponentActivity() {

    private val viewModel: AppViewModel by lazy { (application as YokApp).vm }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm = viewModel
            YokTheme(
                darkTheme = when (vm.settings.themeMode) {
                    1 -> false
                    2 -> true
                    else -> isSystemInDarkTheme()
                },
                seed = hexToColor(vm.settings.themeSeed),
            ) {
                com.yokitu.yokapkos.ui.tiyorium.TiyoriumSettingsScreen(vm) { finish() }
            }
        }
    }
}
