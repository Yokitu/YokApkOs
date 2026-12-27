package com.yokitu.yokapkos.ui.tiyorium

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

/** 小部件宿主：进程内共用一个 AppWidgetHost，主页只存 id */
object WidgetBridge {

    private const val HOST_ID = 0x594F4B

    @Volatile
    private var host: AppWidgetHost? = null

    fun host(context: Context): AppWidgetHost {
        host?.let { return it }
        synchronized(this) {
            host?.let { return it }
            val created = AppWidgetHost(context.applicationContext, HOST_ID)
            runCatching { created.startListening() }
            host = created
            return created
        }
    }

    fun providers(context: Context): List<AppWidgetProviderInfo> {
        val manager = AppWidgetManager.getInstance(context)
        return runCatching { manager.installedProviders }.getOrDefault(emptyList())
    }

    fun label(context: Context, info: AppWidgetProviderInfo): String {
        val own = runCatching { info.label }.getOrNull()
        if (!own.isNullOrBlank()) return own.toString()
        return runCatching {
            val pm = context.packageManager
            pm.getApplicationLabel(pm.getApplicationInfo(info.provider.packageName, 0)).toString()
        }.getOrDefault(info.provider.packageName)
    }

    /** 分配一个 id，并给出让系统弹「允许创建小部件」的 intent */
    fun bindRequest(context: Context, info: AppWidgetProviderInfo): Pair<Intent, Int>? {
        val id = runCatching { host(context).allocateAppWidgetId() }.getOrNull() ?: return null
        val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
        }
        return intent to id
    }

    fun release(context: Context, id: Int) {
        runCatching { host(context).deleteAppWidgetId(id) }
    }

    @Composable
    fun HostedWidget(id: Int, modifier: Modifier = Modifier) {
        val context = LocalContext.current
        AndroidView(
            modifier = modifier,
            factory = {
                val manager = AppWidgetManager.getInstance(context)
                val info = runCatching { manager.getAppWidgetInfo(id) }.getOrNull()
                val view = if (info == null) null else runCatching {
                    host(context).createView(context, id, info)
                }.getOrNull()
                view ?: android.widget.TextView(context).apply {
                    text = "这个小部件没接上，编辑模式下 ✕ 掉再重加"
                    textSize = 12f
                }
            },
        )
    }
}

@Composable
fun WidgetPicker(
    items: List<AppWidgetProviderInfo>,
    onPick: (AppWidgetProviderInfo) -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("选一个小部件") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (items.isEmpty()) {
                    Text("这台机器上没装支持小部件的应用")
                }
                items.forEach { info ->
                    TextButton(onClick = { onPick(info) }) {
                        Text(WidgetBridge.label(context, info))
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("关掉") } },
    )
}
