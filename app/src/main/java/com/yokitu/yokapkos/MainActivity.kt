package com.yokitu.yokapkos

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.yokitu.yokapkos.data.LockStore
import com.yokitu.yokapkos.ui.AppRoot
import com.yokitu.yokapkos.ui.lock.LockScreen
import com.yokitu.yokapkos.ui.theme.YokTheme
import com.yokitu.yokapkos.ui.theme.hexToColor

class MainActivity : ComponentActivity() {

    /** 用进程级那一份，别再 new 一个 */
    private val viewModel: AppViewModel by lazy { (application as YokApp).vm }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            var unlocked by remember { mutableStateOf(!LockStore.enabled(context)) }
            val vm = viewModel
            YokTheme(
                darkTheme = when (vm.settings.themeMode) {
                    1 -> false
                    2 -> true
                    else -> isSystemInDarkTheme()
                },
                seed = hexToColor(vm.settings.themeSeed),
            ) {
                if (unlocked) {
                    AppRoot(vm)
                } else {
                    LockScreen(
                        style = LockStore.style(context),
                        secret = LockStore.secret(context),
                        onUnlocked = { unlocked = true },
                        onDismiss = { finish() },
                    )
                }
            }
        }
    }
}
