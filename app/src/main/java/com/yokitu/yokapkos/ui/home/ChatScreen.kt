package com.yokitu.yokapkos.ui.home

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yokitu.yokapkos.AppViewModel
import com.yokitu.yokapkos.SettingsActivity
import com.yokitu.yokapkos.TasksActivity
import com.yokitu.yokapkos.data.AFFINITY_MAX
import com.yokitu.yokapkos.data.ChatMessage
import com.yokitu.yokapkos.data.ChatRole
import com.yokitu.yokapkos.data.Story
import com.yokitu.yokapkos.data.toChatRole
import com.yokitu.yokapkos.ui.theme.hexToColor
import kotlinx.coroutines.delay

@Composable
fun ChatScreen(vm: AppViewModel, wide: Boolean = false) {
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val messageCount = vm.messages.size
    var pendingUndo by remember { mutableStateOf<ChatMessage?>(null) }
    var askCandy by remember { mutableStateOf(false) }
    val ping = vm.affinityPing
    val phrase = vm.phrasePing

    LaunchedEffect(messageCount) {
        if (messageCount > 0) listState.animateScrollToItem(messageCount - 1)
    }

    LaunchedEffect(vm.pingStamp) {
        if (vm.affinityPing != null) {
            delay(1800)
            vm.clearPing()
        }
    }

    LaunchedEffect(vm.phraseStamp) {
        if (vm.phrasePing != null) {
            delay(3200)
            vm.clearPhrase()
        }
    }

    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val canvasColor = if (dark) Color(0xFF1A1A1A) else Color(0xFFF3F3F3)
    val pillBorder = if (dark) Color(0xFF3C3C3C) else Color(0xFFDCDCDC)

    Row(modifier = Modifier.fillMaxSize().imePadding()) {
        if (wide) {
            ChapterPanel(vm = vm, modifier = Modifier.width(300.dp).fillMaxHeight())
            VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }

        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
            ChatTabs(
                onTasks = { context.startActivity(Intent(context, TasksActivity::class.java)) },
                onSettings = { context.startActivity(Intent(context, SettingsActivity::class.java)) },
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.8.dp)

            Column(modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = 20.dp)) {
                Spacer(modifier = Modifier.height(16.dp))
                ChapterTitleBar(vm = vm)
                Spacer(modifier = Modifier.height(16.dp))
                StatRow(vm = vm, border = pillBorder, onCandy = { askCandy = true })
                Spacer(modifier = Modifier.height(16.dp))

                Surface(
                    color = canvasColor,
                    shape = RoundedCornerShape(26.dp),
                    modifier = Modifier.fillMaxWidth().weight(1f),
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (vm.messages.isEmpty()) {
                            EmptyChat(vm)
                        } else {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .widthIn(max = if (wide) 900.dp else 10_000.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 18.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                items(items = vm.messages, key = { it.id }) { message ->
                                    MessageItem(
                                        message = message,
                                        personaName = vm.personaName,
                                        animate = message.id == vm.typingId,
                                        wide = wide,
                                        onTypingDone = { vm.finishTyping(message.id) },
                                        onUndo = { pendingUndo = message },
                                    )
                                }
                            }
                        }

                        Column(modifier = Modifier.align(Alignment.TopCenter)) {
                            PingBubble(ping = ping)
                            PhraseBubble(ping = phrase)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                ChatActionArea(vm, wide = wide)
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    val undo = pendingUndo
    if (undo != null) {
        AlertDialog(
            onDismissRequest = { pendingUndo = null },
            title = { Text("撤回这条消息？") },
            text = {
                Text("「" + undo.text.take(20) + "」以及它之后的对话都会被删掉，好感度、糖果、小花、心情和剧情进度一起回退。")
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.undoTo(undo.id)
                    pendingUndo = null
                }) { Text("撤回") }
            },
            dismissButton = { TextButton(onClick = { pendingUndo = null }) { Text("取消") } },
        )
    }

    if (askCandy) {
        AlertDialog(
            onDismissRequest = { askCandy = false },
            title = { Text("这颗糖怎么办？") },
            text = { Text("手里 " + vm.candy + " 颗糖。吃掉或者还给 " + vm.personaName + "，都会弹一句短话。") },
            confirmButton = {
                TextButton(onClick = {
                    askCandy = false
                    vm.eatCandy()
                }) { Text("吃掉") }
            },
            dismissButton = {
                TextButton(onClick = {
                    askCandy = false
                    vm.giveBackCandy()
                }) { Text("还给他") }
            },
        )
    }
}

/** 顶部三格：聊天 / 任务管理器 / 设置 */
@Composable
private fun ChatTabs(onTasks: () -> Unit, onSettings: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth()) {
        TabItem(label = "聊天", selected = true, onClick = { })
        TabItem(label = "任务管理器", selected = false, onClick = onTasks)
        TabItem(label = "设置", selected = false, onClick = onSettings)
    }
}

@Composable
private fun RowScope.TabItem(label: String, selected: Boolean, onClick: () -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    Column(
        modifier = Modifier.weight(1f).clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().height(50.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 16.sp,
                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                maxLines = 1,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.5.dp)
                .background(if (selected) accent else Color.Transparent),
        )
    }
}

/** 「第 N 章 · 标题」+ 右边一个 ⋯ 菜单（选章节 / 切模式） */
@Composable
private fun ChapterTitleBar(vm: AppViewModel) {
    var menu by remember { mutableStateOf(false) }
    val story = vm.activeStory
    val index = vm.playableStories.indexOfFirst { it.id == story?.id }
    val heading = when {
        story == null -> "还没有开始"
        index >= 0 -> "第 " + (index + 1) + " 章 · " + story.title
        else -> story.title
    }

    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Text(
            text = heading,
            fontSize = 26.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 40.dp),
        )
        Box(modifier = Modifier.align(Alignment.CenterEnd)) {
            Text(
                text = "⋯",
                fontSize = 24.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .clickable { menu = true }
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            )
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(
                    text = { Text((if (vm.settings.useAiMode) "✓ " else "") + "AI 对话") },
                    onClick = {
                        menu = false
                        vm.setMode(true)
                    },
                )
                DropdownMenuItem(
                    text = { Text((if (!vm.settings.useAiMode) "✓ " else "") + "剧情模式") },
                    onClick = {
                        menu = false
                        vm.setMode(false)
                    },
                )
                HorizontalDivider()
                val list = vm.playableStories
                if (list.isEmpty()) {
                    DropdownMenuItem(text = { Text("暂无剧情") }, onClick = { menu = false })
                } else {
                    list.forEach { s ->
                        val done = vm.isFinished(s)
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = s.title + if (done) " · 已读完" else "",
                                    color = if (done) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface,
                                )
                            },
                            enabled = !done,
                            onClick = {
                                menu = false
                                vm.startStory(s)
                            },
                        )
                    }
                }
            }
        }
    }
}

/** 好感 / 心情 / 糖 / 花 四颗描边药丸 */
@Composable
private fun StatRow(vm: AppViewModel, border: Color, onCandy: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StatPill(text = "♡ 好感 " + vm.affinity + "/" + AFFINITY_MAX, border = border, onClick = null)
        StatPill(text = "☺ 心情 " + vm.mood, border = border, onClick = null)
        StatPill(text = "🍬 糖 " + vm.candy, border = border, onClick = onCandy)
        StatPill(text = "🌸 花 " + vm.flower, border = border, onClick = null)
    }
}

@Composable
private fun StatPill(text: String, border: Color, onClick: (() -> Unit)?) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, border),
        modifier = if (onClick != null) Modifier.clickable { onClick() } else Modifier,
    ) {
        Text(
            text = text,
            fontSize = 13.sp,
            maxLines = 1,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
        )
    }
}

/** 大屏 / 电视左侧的章节列表：读过的章节直接禁用 */
@Composable
private fun ChapterPanel(vm: AppViewModel, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("章节", style = MaterialTheme.typography.titleSmall)
        val list = vm.playableStories
        if (list.isEmpty()) {
            Text(
                text = "暂无剧情，去「任务管理器 → 同步剧情」拉一份",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(items = list, key = { it.id }) { story ->
                    ChapterEntry(vm = vm, story = story)
                }
                item {
                    Text(
                        text = "读过的章节锁住了：想重来，去「设置 → 数据」重置进度。",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ChapterEntry(vm: AppViewModel, story: Story) {
    val done = vm.isFinished(story)
    val active = vm.activeStory?.id == story.id

    Surface(
        onClick = { vm.startStory(story) },
        enabled = !done,
        shape = RoundedCornerShape(14.dp),
        color = when {
            active -> MaterialTheme.colorScheme.primaryContainer
            done -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            else -> MaterialTheme.colorScheme.surfaceVariant
        },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = story.title + if (done) " · 已读完" else "",
                style = MaterialTheme.typography.bodyMedium,
                color = if (done) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PingBubble(ping: String?) {
    AnimatedVisibility(
        visible = ping != null,
        modifier = Modifier.padding(top = 12.dp),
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
private fun PhraseBubble(ping: String?) {
    AnimatedVisibility(
        visible = ping != null,
        enter = fadeIn(),
        exit = fadeOut(),
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            tonalElevation = 4.dp,
            modifier = Modifier.padding(top = 44.dp, start = 24.dp, end = 24.dp),
        ) {
            Text(
                text = ping ?: "",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun MessageItem(
    message: ChatMessage,
    personaName: String,
    animate: Boolean,
    wide: Boolean,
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

            val visible = if (shown >= message.text.length) message.text else message.text.take(shown) + "▍"
            val accent = hexToColor(message.light ?: "#4DD0B1") ?: MaterialTheme.colorScheme.primary
            val ghost = message.ghost
            val outline = message.outline && !ghost
            val bubbleMax = if (wide) 560.dp else 300.dp

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
            ) {
                Column(horizontalAlignment = if (isUser) Alignment.End else Alignment.Start) {
                    if (!isUser) {
                        Text(
                            text = message.speaker ?: personaName,
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            modifier = Modifier.padding(start = 6.dp, bottom = 3.dp),
                        )
                    }
                    Surface(
                        color = when {
                            isUser -> MaterialTheme.colorScheme.primary
                            ghost -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            outline -> Color.Transparent
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        },
                        contentColor = if (isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        border = if (outline) BorderStroke(1.5.dp, accent) else null,
                        shape = RoundedCornerShape(
                            topStart = if (isUser) 16.dp else 6.dp,
                            topEnd = if (isUser) 6.dp else 16.dp,
                            bottomStart = 16.dp,
                            bottomEnd = 16.dp,
                        ),
                        modifier = Modifier
                            .widthIn(max = bubbleMax)
                            .then(
                                when {
                                    isUser -> Modifier.clickable { onUndo() }
                                    shown < message.text.length -> Modifier.clickable { shown = message.text.length }
                                    else -> Modifier
                                }
                            ),
                    ) {
                        Text(
                            text = visible,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            style = MaterialTheme.typography.bodyLarge.takeIf { !ghost } ?: MaterialTheme.typography.bodyMedium,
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
            text = "点下面的按钮进剧情。上面「糖」可以点，吃掉或还给他都会弹一句短话。",
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.outline,
        )
    }
}

@Composable
private fun ChatActionArea(vm: AppViewModel, wide: Boolean) {
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier
                .widthIn(max = if (wide) 720.dp else 10_000.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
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
                    vm.visibleChoices.forEachIndexed { index, choice ->
                        CapsuleButton(
                            text = choice.text,
                            filled = index == 0,
                            onClick = { vm.choose(choice) },
                        )
                    }
                }

                vm.activeNode != null -> CapsuleButton(
                    text = "继续",
                    filled = true,
                    onClick = { vm.advanceStory() },
                )

                else -> StartBar(vm)
            }
        }
    }
}

/** 稿子上那种整条大按钮：实心青绿 / 透明描边 */
@Composable
private fun CapsuleButton(text: String, filled: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(28.dp)
    val base = Modifier.fillMaxWidth().height(56.dp)
    if (filled) {
        Surface(
            onClick = onClick,
            shape = shape,
            color = MaterialTheme.colorScheme.primary,
            modifier = base,
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = text,
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    } else {
        Surface(
            onClick = onClick,
            shape = shape,
            color = Color.Transparent,
            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = base,
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = text,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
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
            shape = RoundedCornerShape(24.dp),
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
        story == null && vm.playableStories.isNotEmpty() -> Card(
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
                    text = "去「任务管理器 → 同步剧情」填 manifest 地址拉一份剧情，或者打开 AI 模式直接聊。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        else -> CapsuleButton(
            text = if (vm.messages.isEmpty()) "开始《" + story.title + "》" else "接着读《" + story.title + "》",
            filled = true,
            onClick = { vm.startStory(story) },
        )
    }
}
