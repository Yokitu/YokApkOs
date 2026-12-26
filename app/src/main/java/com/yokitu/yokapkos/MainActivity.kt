package com.yokitu.yokapkos

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.yokitu.yokapkos.ui.AppRoot

class MainActivity : ComponentActivity() {

    /** 用进程级那一份，别再 new 一个 */
    private val viewModel: AppViewModel by lazy { (application as YokApp).vm }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppRoot(viewModel)
        }
    }
}
