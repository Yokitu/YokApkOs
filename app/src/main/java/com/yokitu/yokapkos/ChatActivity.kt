package com.yokitu.yokapkos

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.yokitu.yokapkos.ui.home.ChatScreen
import com.yokitu.yokapkos.ui.shell.AppShell

/** 聊天 / AI 对话：单独一个 Activity */
class ChatActivity : ComponentActivity() {

    private val viewModel: AppViewModel by lazy { (application as YokApp).vm }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppShell(
                vm = viewModel,
                title = "聊天",
                subtitle = "剧情与 AI 都在这里；轻点自己发的消息可以撤回",
                onBack = { finish() },
                showHeader = false,
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val wide = maxWidth >= 600.dp
                    Box(modifier = Modifier.fillMaxSize()) {
                        ChatScreen(viewModel, wide = wide)
                    }
                }
            }
        }
    }
}
