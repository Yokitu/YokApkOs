package com.yokitu.yokapkos

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.yokitu.yokapkos.ui.yokisogro.YokisogroScreen

/** Scratch 式剧情工坊 */
class YokisogroActivity : ComponentActivity() {

    private val viewModel: AppViewModel by lazy { (application as YokApp).vm }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            YokisogroScreen(viewModel)
        }
    }
}
