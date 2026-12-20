package com.yokitu.yokapkos

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.yokitu.yokapkos.data.AFFINITY_MAX
import com.yokitu.yokapkos.data.AFFINITY_MIN
import com.yokitu.yokapkos.data.AppSettings
import com.yokitu.yokapkos.data.BackupFile
import com.yokitu.yokapkos.data.ChatMessage
import com.yokitu.yokapkos.data.ChatRole
import com.yokitu.yokapkos.data.ChatSave
import com.yokitu.yokapkos.data.OFFICIAL_STORY_OWNER
import com.yokitu.yokapkos.data.OFFICIAL_STORY_PATH
import com.yokitu.yokapkos.data.OFFICIAL_STORY_REPO
import com.yokitu.yokapkos.data.OFFICIAL_STORY_SITE
import com.yokitu.yokapkos.data.OfficialPersona
import com.yokitu.yokapkos.data.SavePoint
import com.yokitu.yokapkos.data.Story
import com.yokitu.yokapkos.data.StoryChoice
import com.yokitu.yokapkos.data.StoryNode
import com.yokitu.yokapkos.data.choicesFor
import com.yokitu.yokapkos.data.fillUserName
import com.yokitu.yokapkos.data.linesFor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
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

    /** 已经领过进门好感度的节点，防止来回跑图重复加分 */
    var claimed by mutableStateOf<List<String>>(emptyList())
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

    /** 全部章节都读完了：首页只留「敬请期待」，不会又从第一章重来 */
    var allDone by mutableStateOf(false)
        private set

    var loading by mutableStateOf(true)
        private set

    var aiBusy by mutableStateOf(false)
        private set

    var syncBusy by mutableStateOf(false)
        private set

    var toast by mutableStateOf<String?>(null)
        private set

    /** 正在逐字打字的角色消息 id */
    var typingId by mutableStateOf<String?>(null)
        private set

    /** 好感度变化提示（显示在聊天区顶部，不挡按钮） */
    var affinityPing by mutableStateOf<String?>(null)
        private set

    var pingStamp by mutableStateOf(0)
        private set

    /** 当前角色名：官方就是 Yocitu，自定义就用用户起的名字 */
    val personaName: String
        get() = settings.displayName

    val isCustomPersona: Boolean
        get() = settings.isCustomPersona

    /** 当前章节；storyId 为 null 时是首个可用章节。 */
    val activeStory: Story?
        get() = stories.firstOrNull { it.id == storyId }

    /** 接下来该读的章节：没开始过是第一章，全部读完是 null。 */
    val nextStory: Story?
        get() {
            if (allDone) return null
            val current = storyId ?: return stories.firstOrNull()
            val index = stories.indexOfFirst { it.id == current }
            return if (index >= 0 && index + 1 < stories.size) stories[index + 1] else null
        }

    val activeNode: StoryNode?
        get() = activeStory?.node(nodeId)

    /** 当前节点在当前好感度下该说的台词（旧剧情没写 variants 时就是 lines） */
    val currentLines: List<String>
        get() = activeNode?.linesFor(affinity).orEmpty()

    val visibleChoices: List<StoryChoice>
        get() = if (awaitingChoice) activeNode?.choicesFor(affinity).orEmpty() else emptyList()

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
            affinity = save.affinity.coerceIn(AFFINITY_MIN, AFFINITY_MAX)
            claimed = save.claimedNodes
            storyId = save.storyId
            nodeId = save.nodeId
            revealed = save.revealed
            awaitingChoice = save.awaitingChoice
            allDone = save.allDone
            loading = false
        }
    }

    fun consumeToast() {
        toast = null
    }

    fun notify(message: String) {
        toast = message
    }

    fun finishTyping(id: String) {
        if (typingId == id) typingId = null
    }

    fun clearPing() {
        affinityPing = null
    }

    // ---------- 设置 ----------

    private fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val next = transform(settings)
        settings = next
        viewModelScope.launch { settingsStore.save(next) }
    }

    fun saveProfile(name: String, baseUrl: String, apiKey: String, model: String) {
        updateSettings {
            it.copy(
                userName = name.trim(),
                aiBaseUrl = baseUrl.trim(),
                aiApiKey = apiKey.trim(),
                aiModel = model.trim(),
            )
        }
        toast = "已保存"
    }

    fun saveCustomPersona(name: String, prompt: String) {
        updateSettings {
            it.copy(
                customName = name.trim().ifBlank { "自定义角色" },
                customPersona = prompt.trim(),
            )
        }
        toast = "角色设定已保存"
    }

    /** 0 = 官方 Yocitu，1 = 自定义角色。切模式会清掉已同步的剧情。 */
    fun setPersonaMode(mode: Int) {
        if (settings.personaMode == mode) return
        updateSettings { it.copy(personaMode = mode) }
        viewModelScope.launch {
            withContext(Dispatchers.IO) { storyRepository.clearSynced() }
            stories = withContext(Dispatchers.IO) { storyRepository.loadAll() }
            storyId = null
            nodeId = null
            revealed = 0
            awaitingChoice = false
            typingId = null
            claimed = emptyList()
            allDone = false
            toast = if (mode == 1) "已切到自定义角色：官方剧情已清空" else "已切回 Yocitu：可以重新同步官方剧情"
            persist()
        }
    }

    fun setThemeMode(mode: Int) = updateSettings { it.copy(themeMode = mode) }

    fun setThemeSeed(hex: String, fromWallpaper: Boolean = false) {
        updateSettings {
            it.copy(
                themeSeed = hex.uppercase(),
                themeSeedSource = if (fromWallpaper) 1 else 0,
            )
        }
    }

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
                addMessage(ChatRole.SYSTEM, "YokituOS 启动完成")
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
        allDone = false
        addMessage(ChatRole.SYSTEM, "章节开始 · " + story.title)
        enterNode(story, story.start)
    }

    fun advanceStory() {
        val story = activeStory ?: return
        val node = activeNode ?: return
        val lines = node.linesFor(affinity)

        if (revealed < lines.size) {
            addMessage(ChatRole.YOCITU, lines[revealed])
            revealed += 1
            if (revealed >= lines.size && node.choicesFor(affinity).isNotEmpty()) {
                awaitingChoice = true
            }
            persist()
            return
        }

        // 选项全部被好感度条件挡住时，不卡在这里，直接往下走
        if (node.choicesFor(affinity).isNotEmpty()) {
            awaitingChoice = true
            persist()
            return
        }

        val next = node.next
        if (next.isNullOrBlank()) {
            finishChapter()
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
            finishChapter()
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
        val lines = node.linesFor(affinity)
        val choices = node.choicesFor(affinity)
        awaitingChoice = lines.isEmpty() && choices.isNotEmpty()

        // 进门好感度：同一章节的同一节点只发一次，避免来回跑重复领
        if (node.affinity != 0) {
            val key = story.id + "/" + node.id
            if (!claimed.contains(key)) {
                claimed = claimed + key
                applyAffinity(node.affinity)
            }
        }

        if (node.narration.isNotBlank()) addMessage(ChatRole.NARRATION, node.narration)

        if (lines.isEmpty() && choices.isEmpty() && node.next.isNullOrBlank()) {
            finishChapter()
            return
        }
        persist()
    }

    /**
     * 一章读完：自动接着读下一章；后面没有章节了就停在「敬请期待」，
     * 不再把用户丢回第一章重来。
     */
    private fun finishChapter() {
        val current = activeStory
        val index = stories.indexOfFirst { it.id == current?.id }
        val next = if (index >= 0 && index + 1 < stories.size) stories[index + 1] else null

        nodeId = null
        revealed = 0
        awaitingChoice = false
        typingId = null

        if (next != null) {
            addMessage(
                ChatRole.SYSTEM,
                "——《" + (current?.title ?: "本章") + "》完 · 接着读《" + next.title + "》——",
            )
            storyId = next.id
            allDone = false
            enterNode(next, next.start)
        } else {
            addMessage(ChatRole.SYSTEM, "——《" + (current?.title ?: "本章") + "》完——")
            addMessage(ChatRole.NARRATION, "后面的章节还在写，敬请期待。")
            storyId = null
            allDone = true
            persist()
        }
    }

    private fun applyAffinity(delta: Int) {
        val next = (affinity + delta).coerceIn(AFFINITY_MIN, AFFINITY_MAX)
        val real = next - affinity
        affinity = next
        if (real != 0) {
            affinityPing = if (real > 0) "好感度 +$real" else "好感度 $real"
            pingStamp += 1
        }
    }

    /** 撤回一条自己发的消息：它和之后的记录全删，好感度/进度回到发之前。 */
    fun undoTo(messageId: String) {
        val index = messages.indexOfFirst { it.id == messageId }
        if (index < 0) return
        val target = messages[index]
        if (target.role != ChatRole.USER.name) {
            toast = "只能撤回自己发的消息"
            return
        }
        target.snap?.let { snap ->
            affinity = snap.affinity.coerceIn(AFFINITY_MIN, AFFINITY_MAX)
            storyId = snap.storyId
            nodeId = snap.nodeId
            revealed = snap.revealed
            awaitingChoice = snap.awaitingChoice
            claimed = snap.claimed
            allDone = snap.allDone
        }
        messages = messages.take(index)
        typingId = null
        affinityPing = null
        toast = "已撤回，进度已回退"
        persist()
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

        if (s.isCustomPersona) {
            val name = s.customName.ifBlank { "自定义角色" }
            builder.appendLine("你现在扮演「" + name + "」，这是用户自己定义的角色，你不是 Yocitu。")
            builder.appendLine("角色设定（用户提供，优先遵守）：")
            builder.appendLine(s.customPersona.ifBlank { "（用户还没写设定，就演一个普通、友善、会接话的角色。）" })
            builder.appendLine("对话风格：口语化，简短（一般 1-3 句），不要写长篇独白。")
            builder.appendLine("边界：不做恋爱向、暧昧向互动；不提供有害内容；遇到这类话题自然地带开。")
        } else {
            OfficialPersona.PROMPT_LINES.forEach { builder.appendLine(it) }
        }

        if (s.userName.isNotBlank()) {
            builder.appendLine("你对用户的称呼是「" + s.userName + "」。")
        }
        builder.appendLine("当前好感度：" + affinity + "（" + AFFINITY_MIN + "-" + AFFINITY_MAX + "，只用来判断熟络程度，不要直接报数字）。")
        if (!s.isCustomPersona && s.aiPersona.isNotBlank()) {
            builder.appendLine("补充设定（用户提供，优先遵守）：")
            builder.append(s.aiPersona)
        }
        return builder.toString()
    }

    // ---------- 同步 ----------

    fun syncStories(owner: String, repo: String, path: String, site: String) {
        if (syncBusy) return
        // 官方 Yocitu 人设下路径是锁死的，只认官方目录；自定义角色才用用户填的仓库
        val o = if (isCustomPersona) owner.trim() else OFFICIAL_STORY_OWNER
        val r = if (isCustomPersona) repo.trim() else OFFICIAL_STORY_REPO
        val pa = if (isCustomPersona) path.trim() else OFFICIAL_STORY_PATH
        val si = if (isCustomPersona) site.trim() else OFFICIAL_STORY_SITE
        if (o.isBlank() || r.isBlank()) {
            toast = if (isCustomPersona) "自定义角色：请填上你自己的仓库 owner / repo" else "请先填写仓库 owner / repo"
            return
        }
        syncBusy = true
        viewModelScope.launch {
            runCatching { storySyncer.sync(o, r, pa, si) }
                .onSuccess { result ->
                    val saved = withContext(Dispatchers.IO) {
                        storyRepository.clearSynced()
                        result.files.count { (name, content) -> storyRepository.saveSynced(name, content) }
                    }
                    stories = withContext(Dispatchers.IO) { storyRepository.loadAll() }
                    updateSettings {
                        it.copy(
                            storyOwner = o,
                            storyRepo = r,
                            storyPath = pa,
                            storySite = si,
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
            claimed = emptyList()
            typingId = null
            allDone = false
            toast = "聊天记录已清空"
            persist()
        }
    }

    // ---------- 备份 ----------

    private val backupJson = Json {
        prettyPrint = true
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    /** 把设置 + 聊天存档打包成 *.ykos 备份文本。 */
    fun exportBackup(): String {
        val file = BackupFile(
            exportedAt = System.currentTimeMillis(),
            settings = settings,
            chat = ChatSave(
                messages = messages,
                affinity = affinity,
                storyId = storyId,
                nodeId = nodeId,
                revealed = revealed,
                awaitingChoice = awaitingChoice,
                claimedNodes = claimed,
                allDone = allDone,
            ),
        )
        return backupJson.encodeToString(BackupFile.serializer(), file)
    }

    /** 读回备份：设置、聊天记录、好感度、进度一起恢复。解析失败返回 false。 */
    fun importBackup(text: String): Boolean {
        val data = runCatching {
            backupJson.decodeFromString(BackupFile.serializer(), text)
        }.getOrNull() ?: return false

        settings = data.settings
        messages = data.chat.messages
        affinity = data.chat.affinity.coerceIn(AFFINITY_MIN, AFFINITY_MAX)
        storyId = data.chat.storyId
        nodeId = data.chat.nodeId
        revealed = data.chat.revealed
        awaitingChoice = data.chat.awaitingChoice
        claimed = data.chat.claimedNodes
        allDone = data.chat.allDone
        typingId = null
        affinityPing = null

        viewModelScope.launch {
            settingsStore.save(settings)
            chatStore.save(data.chat)
            stories = withContext(Dispatchers.IO) { storyRepository.loadAll() }
            toast = "已从备份恢复"
        }
        return true
    }

    fun resetProgress() {
        affinity = 0
        messages = emptyList()
        storyId = null
        nodeId = null
        revealed = 0
        awaitingChoice = false
        claimed = emptyList()
        typingId = null
        allDone = false
        affinityPing = null
        toast = "进度已重置"
        persist()
    }

    // ---------- 内部 ----------

    private fun currentSavePoint(): SavePoint = SavePoint(
        affinity = affinity,
        storyId = storyId,
        nodeId = nodeId,
        revealed = revealed,
        awaitingChoice = awaitingChoice,
        claimed = claimed,
        allDone = allDone,
    )

    /** 所有发给界面的文字都过一遍 {user_name} 替换 */
    private fun addMessage(role: ChatRole, text: String) {
        val message = ChatMessage(
            id = UUID.randomUUID().toString(),
            role = role.name,
            text = text.fillUserName(settings.userName),
            at = System.currentTimeMillis(),
            snap = if (role == ChatRole.USER) currentSavePoint() else null,
        )
        messages = messages + message
        if (role == ChatRole.YOCITU) typingId = message.id
    }

    private fun persist() {
        val snapshot = ChatSave(
            messages = messages,
            affinity = affinity,
            storyId = storyId,
            nodeId = nodeId,
            revealed = revealed,
            awaitingChoice = awaitingChoice,
            claimedNodes = claimed,
            allDone = allDone,
        )
        persistJob?.cancel()
        persistJob = viewModelScope.launch {
            delay(200)
            chatStore.save(snapshot)
        }
    }
}
