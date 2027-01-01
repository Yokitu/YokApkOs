package com.yokitu.yokapkos.ui.tasks

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.KeyboardOptions
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import com.yokitu.yokapkos.AppViewModel
import com.yokitu.yokapkos.data.ShizukuHelper
import com.yokitu.yokapkos.data.StatPoint
import com.yokitu.yokapkos.data.StatsStore
import com.yokitu.yokapkos.ui.components.SectionCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private data class Win(val label: String, val millis: Long)

private val WINDOWS = listOf(
    Win("10 分钟", 10 * 60_000L),
    Win("30 分钟", 30 * 60_000L),
    Win("1 小时", 3600_000L),
    Win("3 小时", 3 * 3600_000L),
    Win("6 小时", 6 * 3600_000L),
    Win("24 小时", 24 * 3600_000L),
    Win("7 天", 7 * 24 * 3600_000L),
)

private data class Provider(val name: String, val baseUrl: String, val model: String)

private val PROVIDERS = listOf(
    Provider("OpenAI", "https://api.openai.com/v1", "gpt-4o-mini"),
    Provider("DeepSeek", "https://api.deepseek.com/v1", "deepseek-chat"),
    Provider("Moonshot", "https://api.moonshot.cn/v1", "moonshot-v1-8k"),
    Provider("智谱 GLM", "https://open.bigmodel.cn/api/paas/v4", "glm-4-flash"),
    Provider("本地 / 自建", "http://127.0.0.1:11434/v1", "qwen2.5"),
)

private val TIME_FMT = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault())

@Composable
fun TaskManagerScreen(vm: AppViewModel) {
    val context = LocalContext.current
    var windowIndex by remember { mutableIntStateOf(1) }
    var all by remember { mutableStateOf<List<StatPoint>>(emptyList()) }
    var picked by remember { mutableStateOf<StatPoint?>(null) }
    var privacy by remember { mutableStateOf(false) }
    var refreshed by remember { mutableIntStateOf(0) }

    LaunchedEffect(refreshed) {
        all = withContext(Dispatchers.IO) { StatsStore.load(context) }
    }

    val from = System.currentTimeMillis() - WINDOWS[windowIndex].millis
    val points = remember(all, windowIndex) { StatsStore.bucket(StatsStore.since(all, from)) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SectionCard(title = "数值变化", subtitle = "从装上新版本那刻开始记；曲线上的点可以点开看") {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                WINDOWS.take(4).forEachIndexed { i, w ->
                    FilterChip(selected = windowIndex == i, onClick = { windowIndex = i }, label = { Text(w.label) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                WINDOWS.drop(4).forEachIndexed { i, w ->
                    val index = i + 4
                    FilterChip(selected = windowIndex == index, onClick = { windowIndex = index }, label = { Text(w.label) })
                }
            }

            if (points.size < 2) {
                Text(
                    text = "这段区间里还没有两个以上的记录。聊几句、掉或涨一次好感，这里就会长线了；也可能是这个时长里本来就没变化。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                TrendChart(points = points, onPick = { picked = it })
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("好感 " + points.first().a + " → " + points.last().a, style = MaterialTheme.typography.labelSmall)
                    Text("心情 " + points.first().m + " → " + points.last().m, style = MaterialTheme.typography.labelSmall)
                }
            }

            val p = picked
            if (p != null) {
                Text(
                    text = TIME_FMT.format(Date(p.t)) + "\n好感 " + p.a + " \n心情 " + p.m + " \n糖果 " + p.c + " \n小花 " + p.f,
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            OutlinedButton(
                onClick = { refreshed += 1 },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("重新读一下记录") }
        }

        SectionCard(title = "角色", subtitle = "换角色也在这里；称呼可按角色单独改") {
            vm.settings.characters.forEach { c ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = vm.settings.activeCharacterId == c.key,
                        onClick = { vm.setActiveCharacter(c.key) },
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(c.name, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = c.persona.take(26).ifBlank { "（还没写人设）" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedTextField(
                            value = vm.addressFor(c.key),
                            onValueChange = { vm.saveAddressFor(c.key, it) },
                            label = { Text("称呼（ta 怎么叫你）") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }

        SectionCard(title = "AI 供应商", subtitle = "任何 OpenAI 兼容接口；填完保存") {
            var baseUrl by remember(vm.settings.aiBaseUrl) { mutableStateOf(vm.settings.aiBaseUrl) }
            var apiKey by remember(vm.settings.aiApiKey) { mutableStateOf(vm.settings.aiApiKey) }
            var model by remember(vm.settings.aiModel) { mutableStateOf(vm.settings.aiModel) }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PROVIDERS.forEach { p ->
                    FilterChip(
                        selected = baseUrl == p.baseUrl && model == p.model,
                        onClick = { baseUrl = p.baseUrl; model = p.model },
                        label = { Text(p.name) },
                    )
                }
            }

            OutlinedTextField(
                value = baseUrl,
                onValueChange = { baseUrl = it },
                label = { Text("Base URL") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = apiKey,
                onValueChange = { apiKey = it },
                label = { Text("API Key") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = model,
                onValueChange = { model = it },
                label = { Text("模型名") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedButton(
                onClick = {
                    vm.saveProfile(vm.settings.userName, baseUrl, apiKey, model)
                    vm.notify("AI 设置已保存")
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("保存") }
        }

        SectionCard(title = "剧情", subtitle = "从 CNAME 站拉 manifest 和章节") {
            Text(
                text = vm.settings.manifestUrl,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(
                onClick = { vm.syncStories(vm.settings.manifestUrl) },
                enabled = !vm.syncBusy,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(if (vm.syncBusy) "同步中…" else "同步剧情") }
        }

        SectionCard(title = "隐私与系统", subtitle = "看应用开了哪些权限、跑了什么") {
            OutlinedButton(onClick = { privacy = true }, modifier = Modifier.fillMaxWidth()) {
                Text("切换到 " + vm.settings.displayName + " 的数据仪表盘")
            }
            Text(
                text = "里面那几个 dumpsys 指令，自己用 adb 跑也行，授权了 Shizuku 也能在这里直接跑。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (privacy) {
        PrivacyDashboard(vm.settings.displayName, onClose = { privacy = false })
    }
}

/** 双线折线图：好感（主色）/ 心情（第三色），点一下取最近的记录 */
@Composable
private fun TrendChart(points: List<StatPoint>, onPick: (StatPoint) -> Unit) {
    val lineA = MaterialTheme.colorScheme.primary
    val lineM = MaterialTheme.colorScheme.tertiary
    val grid = MaterialTheme.colorScheme.outlineVariant

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp)
            .pointerInput(points) {
                detectTapGestures { offset ->
                    if (points.isEmpty()) return@detectTapGestures
                    val ratio = (offset.x / size.width).coerceIn(0f, 1f)
                    val idx = (ratio * (points.size - 1)).roundToInt().coerceIn(0, points.lastIndex)
                    onPick(points[idx])
                }
            },
    ) {
        val w = size.width
        val h = size.height

        drawLine(grid, Offset(0f, h / 2f), Offset(w, h / 2f), strokeWidth = 1f)

        fun drawSeries(values: List<Int>, color: Color) {
            val minV = values.min()
            val maxV = values.max()
            val span = (maxV - minV).coerceAtLeast(1)
            var prev: Offset? = null
            values.forEachIndexed { i, v ->
                val x = if (values.size == 1) 0f else w * i / (values.size - 1)
                val y = h - h * (v - minV) / span
                val cur = Offset(x, y)
                prev?.let { drawLine(color, it, cur, strokeWidth = 3f) }
                prev = cur
            }
            drawCircle(color, radius = 4f, center = prev ?: return)
        }

        drawSeries(points.map { it.a }, lineA)
        drawSeries(points.map { it.m }, lineM)
    }
}

@Composable
private fun PrivacyDashboard(characterName: String, onClose: () -> Unit) {
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var output by remember { mutableStateOf<String?>(null) }

    val commands = listOf(
        "应用权限（AppOps）" to "adb shell dumpsys appops",
        "进程" to "adb shell dumpsys activity processes",
        "服务" to "adb shell dumpsys activity services",
    )

    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Android 隐私仪表盘",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onClose) { Text("返回") }
            }
            Text(
                text = characterName + " 看不到这些东西，所以只能把指令摆给你看。在电脑上接上手机跑，或者让 Shizuku 代跑。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            commands.forEach { (title, cmd) ->
                SectionCard(title = title) {
                    Text(cmd, style = MaterialTheme.typography.bodyMedium)
                    OutlinedButton(
                        onClick = {
                            busy = true
                            scope.launch {
                                val result = withContext(Dispatchers.IO) {
                                    ShizukuHelper.exec(cmd.removePrefix("adb "))
                                }
                                output = result ?: "拿不到输出：Shizuku 没装、没跑或者没授权"
                                busy = false
                            }
                        },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(if (busy) "执行中…" else "用 Shizuku 执行") }
                }
            }

            val text = output
            if (text != null) {
                SectionCard(title = "输出") {
                    Text(
                        text = text.take(6000),
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Start,
                    )
                }
            }
        }
    }
}
