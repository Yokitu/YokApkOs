package com.yokitu.yokapkos

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.yokitu.yokapkos.data.CrashHandler
import com.yokitu.yokapkos.ui.recovery.CrashScreen
import com.yokitu.yokapkos.ui.theme.YokTheme

/** 崩溃后那一屏：不依赖 ViewModel，也不读设置，能显示就行 */
class CrashActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val stack = intent?.getStringExtra(EXTRA_STACK).orEmpty()
        setContent {
            var savedPath by remember { mutableStateOf<String?>(null) }
            YokTheme(darkTheme = true) {
                CrashScreen(
                    message = stack.lineSequence().take(3).joinToString("\n").take(240),
                    savedPath = savedPath,
                    onSend = { savedPath = CrashHandler.saveReport(this, stack) },
                    onReboot = {
                        startActivity(
                            Intent(this, MainActivity::class.java)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
                        )
                        finish()
                    },
                )
            }
        }
    }

    companion object {
        const val EXTRA_STACK = "stack"
    }
}
