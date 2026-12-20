package com.yokitu.yokapkos.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yokitu.yokapkos.AppViewModel
import com.yokitu.yokapkos.data.AFFINITY_MAX
import com.yokitu.yokapkos.data.ChatMessage
import com.yokitu.yokapkos.data.ChatRole
import com.yokitu.yokapkos.data.toChatRole
import kotlinx.coroutines.delay

@Composable
fun ChatScreen(vm: AppViewModel) {
    val listState = rememberLazyListState()
    val messageCount = vm.messages.size
    var pendingUndo by remember { mutableStateOf<ChatMessage?>(null) }
    val ping = vm.affinityPing

    LaunchedEffect(messageCount) {
        if (messageCount > 0) {
            listState.animateScrollToItem(messageCount - 1)
        }
    }

    LaunchedEffect(vm.pingStamp) {
        if (vm.affinityPing != null) {
            delay(1800)
            vm.clearPing()
        }
    }

    Column(modifier = Modifier.fillMaxSize().imePadding()) {
        ChatHeader(vm)
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (vm.messages.isEmpty()) {
                EmptyChat(vm)
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(items = vm.messages, key = { it.id }) { message ->
                        MessageItem(
                            message = message,
                            personaName = vm.personaName,
                            animate = message.id == vm.typingId,
                            onTypingDone = { vm.finishTyping(message.id) },
                            onUndo = { pendingUndo = message },
                        )
                    }
                }
            }

            // 好感度提示放到聊天区顶部，不再挡着底部按钮
            AffinityPingBubble(
                ping = ping,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 12.dp),
            )
        }

        ChatActionArea(vm)
    }

    val undo = pendingUndo
    if (undo != null) {
        AlertDialog(
            onDismissRequest = { pendingUndo = null },
            title = { Text("撤回这条消息？") },
            text = {
                Text(
                    "「" + undo.text.take(20) + "」以及它之后的对话都会被删掉，" +
                        "好感度和剧情进度一起回退到发这条消息之前。"
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.undoTo(undo.id)
                    pendingUndo = null
                }) { Text("撤回") }
            },
            dismissButton = {
                TextButton(onClick = { pendingUndo = null }) { Text("取消") }
            },
        )
    }
}

/**
 * 好感度气泡。单独抽成一个 composable，避免在 Box 里直接调用
 * AnimatedVisibility 时被 Column 的作用域版本（ColumnScope.AnimatedVisibility）抢到。
 */
@Composable
private fun AffinityPingBubble(ping: String?, modifier: Modifier = Modifier) {
    AnimatedVisibility(
        visible = ping != null,
        modifier = modifier,
        enter = fadeIn() + slideInVertically { -it },
        exit = fadeOut() + slideOutVertically { -it },
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            tonalElevation = 3.dp,
        ) {
            Text(
                text = ping ?: "",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}

@Composable
private fun ChatHeader(vm: AppViewModel) {
    var chapterMenu by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "YokituOS",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = vm.activeStory?.title ?: "聊天窗口",
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            AssistChip(
                onClick = { },
                label = { Text("好感度 " + vm.affinity + " / " + AFFINITY_MAX) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Favorite,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                },
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = !vm.settings.useAiMode,
                onClick = { vm.setMode(false) },
                label = { Text("剧情") },
            )
            FilterChip(
                selected = vm.settings.useAiMode,
                onClick = { vm.setMode(true) },
                label = { Text("AI") },
            )
            Spacer(modifier = Modifier.weight(1f))
            if (!vm.settings.useAiMode) {
                Box {
                    TextButton(onClick = { chapterMenu = true }) {
                        Text(text = vm.activeStory?.title ?: "选择章节", maxLines = 1)
                        Icon(imageVector = Icons.Filled.KeyboardArrowDown, contentDescription = null)
                    }
                    DropdownMenu(expanded = chapterMenu, onDismissRequest = { chapterMenu = false }) {
                        if (vm.stories.isEmpty()) {
                            DropdownMenuItem(
                                text = { Text("暂无剧情") },
                                onClick = { chapterMenu = false },
                            )
                        } else {
                            vm.stories.forEach { story ->
                                DropdownMenuItem(
                                    text = { Text(story.title) },
                                    onClick = {
                                        chapterMenu = false
                                        vm.startStory(story)
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MessageItem(
    message: ChatMessage,
    personaName: String,
    animate: Boolean,
    onTypingDone: () -> Unit,
    onUndo: () -> Unit,
) {
    val role = message.role.toChatRole()
    when (role) {
        ChatRole.NARRATION -> Text(
            text = message.text,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            fontStyle = FontStyle.Italic,
        )

        ChatRole.SYSTEM -> Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
            Text(
                text = " " + message.text + " ",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.outline,
            )
            HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
        }

        ChatRole.USER, ChatRole.YOCITU -> {
            val isUser = role == ChatRole.USER
            var shown by remember(message.id) {
                mutableIntStateOf(if (animate) 0 else message.text.length)
            }

            LaunchedEffect(message.id, animate) {
                if (!animate) {
                    shown = message.text.length
                } else {
                    while (shown < message.text.length) {
                        delay(26)
                        shown += 1
                    }
                    onTypingDone()
                }
            }

            val visible = if (shown >= message.text.length) {
                message.text
            } else {
                message.text.take(shown) + "▍"
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
            ) {
                Column(horizontalAlignment = if (isUser) Alignment.End else Alignment.Start) {
                    if (!isUser) {
                        Text(
                            text = personaName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 6.dp, bottom = 3.dp),
                        )
                    }
                    Surface(
                        color = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = if (isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        shape = RoundedCornerShape(
                            topStart = if (isUser) 16.dp else 4.dp,
                            topEnd = if (isUser) 4.dp else 16.dp,
                            bottomStart = 16.dp,
                            bottomEnd = 16.dp,
                        ),
                        modifier = Modifier
                            .widthIn(max = 300.dp)
                            .then(
                                when {
                                    isUser -> Modifier.clickable { onUndo() }
                                    // 逐字显示还没走完时，点一下立刻补全
                                    shown < message.text.length -> Modifier.clickable {
                                        shown = message.text.length
                                    }

                                    else -> Modifier
                                }
                            ),
                    ) {
                        Text(
                            text = visible,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                    if (isUser) {
                        Text(
                            text = "轻点可撤回",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.padding(end = 6.dp, top = 2.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyChat(vm: AppViewModel) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "YokituOS",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = vm.settings.userName.ifBlank { "你" } + "，屏幕已经亮着。\n" + vm.personaName + " 在等你开口。",
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "点下面的「继续」进入剧情，或在设置的 AI 模式里自由聊天。\n自己发出去的消息轻点一下就能撤回，进度和好感度会一起退回去。",
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.outline,
        )
    }
}

@Composable
private fun ChatActionArea(vm: AppViewModel) {
    Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 3.dp) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (vm.aiBusy) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Text(
                    text = vm.personaName + " 正在想…",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            when {
                vm.settings.useAiMode -> AiInputRow(vm)
                vm.visibleChoices.isNotEmpty() -> {
                    vm.visibleChoices.forEach { choice ->
                        OutlinedButton(
                            onClick = { vm.choose(choice) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(text = choice.text)
                        }
                    }
                }

                vm.activeNode != null -> Button(
                    onClick = { vm.advanceStory() },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("继续")
                }

                else -> StartBar(vm)
            }
        }
    }
}

@Composable
private fun AiInputRow(vm: AppViewModel) {
    var text by remember { mutableStateOf("") }

    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            modifier = Modifier.weight(1f),
            placeholder = { Text("和 " + vm.personaName + " 说点什么…") },
            maxLines = 4,
            shape = RoundedCornerShape(16.dp),
        )
        FilledIconButton(
            onClick = {
                val content = text.trim()
                if (content.isNotEmpty()) {
                    text = ""
                    vm.sendAiMessage(content)
                }
            },
            enabled = !vm.aiBusy && text.isNotBlank(),
        ) {
            Icon(imageVector = Icons.Filled.Send, contentDescription = "发送")
        }
    }
}

@Composable
private fun StartBar(vm: AppViewModel) {
    val story = vm.activeStory ?: vm.nextStory
    when {
        // 全部章节都读完了：只留一句「敬请期待」，不会又从头重来
        story == null && vm.stories.isNotEmpty() -> Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(text = "敬请期待", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "所有章节都读完了，后面的故事还在写。想重读一遍，可以在「设置 → 数据」里重置进度。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        story == null -> Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(text = "还没有可用剧情", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "去「设置 → 剧情同步」拉一下剧情 JSON，或者在设置里打开 AI 模式直接聊。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        else -> Button(onClick = { vm.startStory(story) }, modifier = Modifier.fillMaxWidth()) {
            Text(if (vm.messages.isEmpty()) "开始《" + story.title + "》" else "接着读《" + story.title + "》")
        }
    }
}
