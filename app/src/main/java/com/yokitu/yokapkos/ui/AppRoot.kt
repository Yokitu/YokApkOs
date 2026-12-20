package com.yokitu.yokapkos.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.yokitu.yokapkos.AppViewModel
import com.yokitu.yokapkos.ui.about.AboutScreen
import com.yokitu.yokapkos.ui.home.ChatScreen
import com.yokitu.yokapkos.ui.onboarding.OnboardingScreen
import com.yokitu.yokapkos.ui.settings.SettingsScreen
import com.yokitu.yokapkos.ui.theme.YokTheme
import com.yokitu.yokapkos.ui.theme.hexToColor
import com.yokitu.yokapkos.ui.yocitu.YocituScreen

private enum class AppTab(val label: String, val icon: ImageVector) {
    Home("主页", Icons.Filled.Home),
    Yocitu("角色", Icons.Filled.Person),
    Settings("设置", Icons.Filled.Settings),
    About("关于", Icons.Filled.Info),
}

@Composable
fun AppRoot(vm: AppViewModel) {
    val themeMode = vm.settings.themeMode
    val dark = when (themeMode) {
        1 -> false
        2 -> true
        else -> isSystemInDarkTheme()
    }
    val seed = hexToColor(vm.settings.themeSeed)

    YokTheme(darkTheme = dark, seed = seed) {
        val snackbarHostState = remember { SnackbarHostState() }
        val toast = vm.toast

        LaunchedEffect(toast) {
            if (toast != null) {
                snackbarHostState.showSnackbar(toast)
                vm.consumeToast()
            }
        }

        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            when {
                vm.loading -> LoadingScreen()
                !vm.settings.onboarded -> OnboardingScreen(vm, snackbarHostState)
                else -> MainShell(vm, snackbarHostState)
            }
        }
    }
}

@Composable
private fun LoadingScreen() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
private fun MainShell(vm: AppViewModel, snackbarHostState: SnackbarHostState) {
    var tab by remember { mutableStateOf(AppTab.Home) }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            NavigationBar {
                AppTab.entries.forEach { item ->
                    NavigationBarItem(
                        selected = tab == item,
                        onClick = { tab = item },
                        icon = { Icon(imageVector = item.icon, contentDescription = item.label) },
                        label = { Text(item.label) },
                    )
                }
            }
        },
    ) { paddingValues ->
        when (tab) {
            AppTab.Home -> Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
                ChatScreen(vm)
            }

            AppTab.Yocitu -> Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
                YocituScreen(vm, onOpenSettings = { tab = AppTab.Settings })
            }

            AppTab.Settings -> Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
                SettingsScreen(vm)
            }

            AppTab.About -> Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
                AboutScreen()
            }
        }
    }
}
