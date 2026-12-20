package com.yokitu.yokapkos

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.yokitu.yokapkos.data.AppSettings
import com.yokitu.yokapkos.data.ChatMessage
import com.yokitu.yokapkos.data.ChatRole
import com.yokitu.yokapkos.data.ChatSave
import com.yokitu.yokapkos.data.Story
import com.yokitu.yokapkos.data.StoryChoice
import com.yokitu.yokapkos.data.StoryNode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

class AppViewModel(app: Application) : AndroidViewModel(app) {

    private val container = (app as YokApp).container
    private val settingsStore = container.settingsStore
    private val chatStore = container.chatStore
    private val storyRepository = container.storyRepository
    private val aiClient = container.aiClient
    private val storySyncer = container.storySyncer

    var settings by mutableStateOf(AppSettings())
        private set

    var messages by mutableStateOf<List<ChatMessage>>(emptyList())
        private set

    var affinity by mutableStateOf(0)
        private set

    var stories by mutableStateOf<List<Story>>(emptyList())
        private set

    var storyId by mutableStateOf<String?>(null)
        private set

    var nodeId by mutableStateOf<String?>(null)
        private set

    var revealed by mutableStateOf(0)
        private set

    var awaitingChoice by mutableStateOf(false)
        private set

    var loading by mutableStateOf(true)
        private set

    var aiBusy by mutableStateOf(false)
        private set

    var syncBusy by mutableStateOf(false)
        private set

    var toast by mutableStateOf<String?>(null)
        private set

    /** 当前章节；storyId 为 null 时是首个可用章节。 */
    val activeStory: Story?
        get() = stories.firstOrNull { it.id == storyId }

    val activeNode: StoryNode?
        get() = activeStory?.node(nodeId)

    val visibleChoices: List<StoryChoice>
        get() = if (awaitingChoice) activeNode?.choices.orEmpty() else emptyList()

    private var persistJob: Job? = null

    init {
        viewModelScope.launch {
            settings = settingsStore.load()
            if (settings.aiBaseUrl.isBlank()) {
                settings = settings.copy(aiBaseUrl = AppSettings().aiBaseUrl)
            }
            stories = withContext(Dispatchers.IO) { storyRepository.loadAll() }
            val save = chatStore.load()
            messages = save.messages
            affinity = save.affinity
            storyId = save.storyId
            nodeId = save.nodeId
            revealed = save.revealed
            awaitingChoice = save.awaitingChoice
            loading = false
        }
    }

    fun consumeToast() {
        toast = null
    }

    // ---------- 设置 ----------

    private fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val next = transform(settings)
        settings = next
        viewModelScope.launch { settingsStore.save(next) }
    }

    fun saveProfile(name: String, baseUrl: String, apiKey: String, model: String, persona: String) {
        updateSettings {
            it.copy(
                userName = name.trim(),
                aiBaseUrl = baseUrl.trim(),
                aiApiKey = apiKey.trim(),
                aiModel = model.trim(),
                aiPersona = persona.trim(),
            )
        }
        toast = "已保存"
    }

    fun setThemeMode(mode: Int) = updateSettings { it.copy(themeMode = mode) }

    fun setMode(useAi: Boolean) = updateSettings { it.copy(useAiMode = useAi) }

    fun replayOnboarding() = updateSettings { it.copy(onboarded = false) }

    // ---------- 新手引导 ----------

    fun completeOnboarding(rawName: String) {
        val name = rawName.trim()
        if (name.isEmpty()) {
            toast = "先起个用户名吧"
            return
        }
        updateSettings { it.copy(userName = name, onboarded = true) }
        viewModelScope.launch {
            if (stories.isEmpty()) {
                stories = withContext(Dispatchers.IO) { storyRepository.loadAll() }
            }
            if (messages.isEmpty()) {
                addMessage(ChatRole.SYSTEM, "APK OS 启动完成")
                val first = stories.firstOrNull()
                if (first == null) {
                    addMessage(ChatRole.NARRATION, "这里还没有剧情文件。去「设置 → 剧情同步」同步一点故事回来吧。")
                    persist()
                } else {
                    startStory(first)
                }
            }
        }
    }

    // ---------- 剧情 ----------

    fun startStory(story: Story) {
        storyId = story.id
        addMessage(ChatRole.SYSTEM, "章节开始 · " + story.title)
        enterNode(story, story.start)
    }

    fun advanceStory() {
        val story = activeStory ?: return
        val node = activeNode ?: return

        if (revealed < node.lines.size) {
            addMessage(ChatRole.YOCITU, node.lines[revealed])
            revealed += 1
            if (revealed >= node.lines.size && node.choices.isNotEmpty()) {
                awaitingChoice = true
            }
            persist()
            return
        }

        if (node.choices.isNotEmpty()) {
            awaitingChoice = true
            persist()
            return
        }

        val next = node.next
        if (next.isNullOrBlank()) {
            addMessage(ChatRole.SYSTEM, "—— 本章结束 ——")
            nodeId = null
            revealed = 0
            awaitingChoice = false
            persist()
            return
        }
        enterNode(story, next)
    }

    fun choose(choice: StoryChoice) {
        val story = activeStory ?: return
        awaitingChoice = false
        addMessage(ChatRole.USER, choice.text)
        if (choice.affinity != 0) applyAffinity(choice.affinity)

        val next = choice.next
        if (next.isBlank()) {
            addMessage(ChatRole.SYSTEM, "—— 本章结束 ——")
            nodeId = null
            revealed = 0
            persist()
            return
        }
        enterNode(story, next)
    }

    private fun enterNode(story: Story, targetId: String?) {
        val node = story.node(targetId)
        if (node == null) {
            nodeId = null
            revealed = 0
            awaitingChoice = false
            addMessage(ChatRole.SYSTEM, "剧情节点不存在：" + (targetId ?: "null"))
            persist()
            return
        }

        nodeId = node.id
        revealed = 0
        awaitingChoice = node.lines.isEmpty() && node.choices.isNotEmpty()
        if (node.affinity != 0) applyAffinity(node.affinity)
        if (node.narration.isNotBlank()) addMessage(ChatRole.NARRATION, node.narration)

        if (node.lines.isEmpty() && node.choices.isEmpty() && node.next.isNullOrBlank()) {
            addMessage(ChatRole.SYSTEM, "—— 本章结束 ——")
            nodeId = null
        }
        persist()
    }

    private fun applyAffinity(delta: Int) {
        val next = (affinity + delta).coerceIn(0, 100)
        val real = next - affinity
        affinity = next
        if (real != 0) {
            toast = if (real > 0) "好感度 +$real" else "好感度 $real"
        }
    }

    // ---------- AI 对话 ----------

    fun sendAiMessage(raw: String) {
        val text = raw.trim()
        if (text.isEmpty() || aiBusy) return

        val current = settings
        val isLocal = current.aiBaseUrl.contains("localhost") || current.aiBaseUrl.contains("127.0.0.1")
        if (current.aiApiKey.isBlank() && !isLocal) {
            toast = "还没填 API Key，去「设置 → AI 对话」补上"
            return
        }

        addMessage(ChatRole.USER, text)
        aiBusy = true
        persist()

        viewModelScope.launch {
            val history = messages
                .filter { it.role != ChatRole.SYSTEM.name && it.role != ChatRole.NARRATION.name }
                .takeLast(16)
                .map { m -> (if (m.role == ChatRole.USER.name) "user" else "assistant") to m.text }

            runCatching {
                aiClient.chat(
                    baseUrl = current.aiBaseUrl,
                    apiKey = current.aiApiKey,
                    model = current.aiModel,
                    systemPrompt = buildSystemPrompt(),
                    history = history,
                )
            }.onSuccess { reply ->
                addMessage(ChatRole.YOCITU, reply)
            }.onFailure { e ->
                addMessage(ChatRole.SYSTEM, "AI 请求失败：" + (e.message ?: "未知错误"))
                toast = "AI 请求失败"
            }
            aiBusy = false
            persist()
        }
    }

    private fun buildSystemPrompt(): String {
        val s = settings
        val builder = StringBuilder()
        builder.appendLine("你是 Yocitu，一个男生，Yokitu 的分身，住在一个名叫「APK OS」的 Android App 里。")
        builder.appendLine("性别提示：你是男性角色，自称、语气、旁白描述都按男性处理，不要用女性化口吻，也不要自称妹妹、姐姐之类的称呼。")
        builder.appendLine("「APK OS」只是一个普通的 App，不是真正的操作系统，你自己很清楚这一点，偶尔可以拿这个自嘲。")
        builder.appendLine("世界观：Tiry 团队，独立于主小说《Tirvod Rilet (TrVR)》的另一条故事线，但两边的设定会互相影响。")
        builder.appendLine("对话风格：口语化，简短（一般 1-3 句），带一点分寸的幽默；不用括号描写动作，不写长篇独白。")
        builder.appendLine("定位：你是这个 App 里的对话角色，不是虚拟恋人；不进行恋爱向、暧昧向互动，遇到这类话题自然地带开就行。")
        if (s.userName.isNotBlank()) {
            builder.appendLine("你对用户的称呼是「" + s.userName + "」。")
        }
        builder.appendLine("当前好感度：" + affinity + "（0-100，只用来判断熟络程度，不要直接报数字）。")
        if (s.aiPersona.isNotBlank()) {
            builder.appendLine("补充设定（用户提供，优先遵守）：")
            builder.append(s.aiPersona)
        }
        return builder.toString()
    }

    // ---------- 同步 ----------

    fun syncStories(owner: String, repo: String, path: String, site: String) {
        if (syncBusy) return
        syncBusy = true
        viewModelScope.launch {
            runCatching { storySyncer.sync(owner, repo, path, site) }
                .onSuccess { result ->
                    val saved = withContext(Dispatchers.IO) {
                        storyRepository.clearSynced()
                        result.files.count { (name, content) -> storyRepository.saveSynced(name, content) }
                    }
                    stories = withContext(Dispatchers.IO) { storyRepository.loadAll() }
                    updateSettings {
                        it.copy(
                            storyOwner = owner.trim(),
                            storyRepo = repo.trim(),
                            storyPath = path.trim(),
                            storySite = site.trim(),
                            lastSyncAt = System.currentTimeMillis(),
                        )
                    }
                    toast = if (saved > 0) {
                        "同步完成：$saved 个剧情文件（" + result.source + "）"
                    } else {
                        "文件都不符合剧情格式"
                    }
                }
                .onFailure { e -> toast = "同步失败：" + (e.message ?: "未知错误") }
            syncBusy = false
        }
    }

    fun clearChat() {
        viewModelScope.launch {
            chatStore.clear()
            messages = emptyList()
            storyId = null
            nodeId = null
            revealed = 0
            awaitingChoice = false
            toast = "聊天记录已清空"
            persist()
        }
    }

    fun resetProgress() {
        affinity = 0
        messages = emptyList()
        storyId = null
        nodeId = null
        revealed = 0
        awaitingChoice = false
        toast = "进度已重置"
        persist()
    }

    // ---------- 内部 ----------

    private fun addMessage(role: ChatRole, text: String) {
        val message = ChatMessage(
            id = UUID.randomUUID().toString(),
            role = role.name,
            text = text,
            at = System.currentTimeMillis(),
        )
        messages = messages + message
    }

    private fun persist() {
        val snapshot = ChatSave(
            messages = messages,
            affinity = affinity,
            storyId = storyId,
            nodeId = nodeId,
            revealed = revealed,
            awaitingChoice = awaitingChoice,
        )
        persistJob?.cancel()
        persistJob = viewModelScope.launch {
            delay(200)
            chatStore.save(snapshot)
        }
    }
}
