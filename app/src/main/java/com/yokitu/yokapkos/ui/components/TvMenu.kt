package com.yokitu.yokapkos.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp

/**
 * 电视方向键不好搞的地方，给菜单键留个口子：按一下就弹一张动作列表。
 * 放在页面根节点的 modifier 上即可；孩子有焦点时事件会先过这里。
 */
fun Modifier.menuKey(onMenu: () -> Unit): Modifier = this.onPreviewKeyEvent { event ->
    if (event.type == KeyEventType.KeyDown && event.key == Key.Menu) {
        onMenu()
        true
    } else {
        false
    }
}

/** 菜单键弹出的动作列表；手机上长按也可以调它 */
@Composable
fun TvMenuDialog(
    title: String,
    items: List<Pair<String, () -> Unit>>,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                items.forEach { item ->
                    TextButton(onClick = {
                        onDismiss()
                        item.second()
                    }) { Text(item.first) }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("关掉") } },
    )
}
