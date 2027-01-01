package com.yokitu.yokapkos

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.yokitu.yokapkos.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.time.LocalDate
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

    var mood by mutableStateOf(0)
        private set

    var candy by mutableStateOf(0)
        private set

    var flower by mutableStateOf(0)
        private set

    var claimed by mutableStateOf<List<String>>(emptyList())
        private set

    /** 已读完的章节：不能重复玩，也就刷不了好感 */
    var finished by mutableStateOf<List<String>>(emptyList())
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

    var typingId by mutableStateOf<String?>(null)
        private set

    var affinityPing by mutableStateOf<String?>(null)
        private set

    var pingStamp by mutableStateOf(0)
        private set

    var phrasePing by mutableStateOf<String?>(null)
        private set

    var phraseStamp by mutableStateOf(0)
        private set

    var reboot by mutableStateOf(false)
        private set

    val personaName: String
        get() = settings.displayName

    /** 当前角色对玩家的称呼（有独立称呼用独立的，否则回退全局默认） */
    val userAddress: String
        get() = settings.addressFor(settings.activeCharacter.key)

    fun addressFor(characterKey: String): String = settings.addressFor(characterKey)

    fun saveAddressFor(characterKey: String, raw: String) {
        val clean = raw.trim()
        updateSettings { s ->
            val map = s.nameOverrides.toMutableMap()
            if (clean.isEmpty()) map.remove(characterKey) else map[characterKey] = clean
            s.copy(nameOverrides = map)
        }
    }

    val isCustomPersona: Boolean
        get() = settings.isCustomPersona

    val activeCharacter: CharacterDef
        get() = settings.activeCharacter

    val characters: List<CharacterDef>
        get() = settings.characters

    /** 时令剧本只在日期窗口内出现在列表里 */
    val playableStories: List<Story>
        get() {
            val today = LocalDate.now()
            return stories.filter { it.inSeason(today) }
        }

    /** 能玩的章节：时令在窗口内 + 还没读完 */
    val openStories: List<Story>
        get() = playableStories.filterNot { finished.contains(it.id) }

    fun isFinished(story: Story): Boolean = finished.contains(story.id)

    val activeStory: Story?
        get() = stories.firstOrNull { it.id == storyId }

    val nextStory: Story?
        get() {
            if (allDone) return null
            val list = openStories
            val current = storyId ?: return list.firstOrNull()
            val index = list.indexOfFirst { it.id == current }
            return if (index >= 0 && index + 1 < list.size) list[index + 1] else null
        }

    val activeNode: StoryNode?
        get() = activeStory?.node(nodeId)

    val currentLines: List<StoryLine>
        get() = activeNode?.linesFor(affinity, mood).orEmpty()

    val visibleChoices: List<StoryChoice>
        get() = if (awaitingChoice) activeNode?.choicesFor(affinity, mood).orEmpty() else emptyList()

    private var persistJob: Job? = null

    init {
        viewModelScope.launch {
            settings = settingsStore.load()
            if (settings.aiBaseUrl.isBlank()) settings = settings.copy(aiBaseUrl = AppSettings().aiBaseUrl)
            if (settings.characters.isEmpty()) settings = settings.copy(characters = defaultCharacters())
            if (settings.manifestUrl.isBlank()) settings = settings.copy(manifestUrl = OFFICIAL_MANIFEST)
            stories = withContext(Dispatchers.IO) { storyRepository.loadAll() }
            val save = chatStore.load()
            messages = save.messages
            affinity = save.affinity.coerceIn(AFFINITY_MIN, AFFINITY_MAX)
            mood = save.mood.coerceIn(MOOD_MIN, MOOD_MAX)
            candy = save.candy.coerceAtLeast(0)
            flower = save.flower.coerceAtLeast(0)
            claimed = save.claimedNodes
            finished = save.finished
            storyId = save.storyId
            nodeId = save.nodeId
            revealed = save.revealed
            awaitingChoice = save.awaitingChoice
            allDone = save.allDone
            loading = false
        }
    }

    fun consumeToast() { toast = null }

    fun notify(message: String) { toast = message }

    fun finishTyping(id: String) { if (typingId == id) typingId = null }

    fun clearPing() { affinityPing = null }

    fun clearPhrase() { phrasePing = null }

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
        updateSettings { it.copy(customName = name.trim().ifBlank { "自定义角色" }, customPersona = prompt.trim()) }
        toast = "角色设定已保存"
    }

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
            finished = emptyList()
            allDone = false
            toast = if (mode == 1) "已切到自定义角色：官方剧情已清空" else "已切回 Yocitu：可以重新同步官方剧情"
            persist()
        }
    }

    fun setActiveCharacter(id: String) = updateSettings { it.copy(activeCharacterId = id) }

    fun saveCharacter(def: CharacterDef) {
        updateSettings { s ->
            val list = s.characters.toMutableList()
            val idx = list.indexOfFirst { it.key == def.key }
            if (idx >= 0) list[idx] = def else list.add(def)
            s.copy(characters = list)
        }
        toast = "角色已保存"
    }

    fun addCharacter(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) {
            toast = "先给角色起个名字"
            return
        }
        val def = CharacterDef(
            id = "c" + System.currentTimeMillis().toString(36),
            name = clean,
            light = "#4DD0B1",
            dark = "#123A33",
            persona = "",
        )
        updateSettings { s -> s.copy(characters = s.characters + def) }
        toast = "已添加角色：$clean"
    }

    fun removeCharacter(id: String) {
        val target = settings.characters.firstOrNull { it.key == id } ?: return
        if (target.official) {
            toast = "官方角色不能删"
            return
        }
        if (settings.characters.size <= 1) {
            toast = "至少留一个角色"
            return
        }
        updateSettings { s ->
            val left = s.characters.filterNot { it.key == id }
            s.copy(
                characters = left,
                activeCharacterId = if (s.activeCharacterId == id) left.first().key else s.activeCharacterId,
            )
        }
        toast = "已删除角色：" + target.name
    }

    fun setManifestUrl(url: String) = updateSettings { it.copy(manifestUrl = url.trim()) }

    fun setShakeHelp(on: Boolean) = updateSettings { it.copy(shakeHelp = on) }

    fun setThemeMode(mode: Int) = updateSettings { it.copy(themeMode = mode) }

    fun setThemeSeed(hex: String, fromWallpaper: Boolean = false) {
        updateSettings {
            it.copy(themeSeed = hex.uppercase(), themeSeedSource = if (fromWallpaper) 1 else 0)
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
            if (stories.isEmpty()) stories = withContext(Dispatchers.IO) { storyRepository.loadAll() }
            if (messages.isEmpty()) {
                addMessage(ChatRole.SYSTEM, "YokituOS 启动完成")
                val first = openStories.firstOrNull()
                if (first == null) {
                    addMessage(ChatRole.NARRATION, "这里还没有剧情文件。去「设置 → 剧情同步」填 manifest 地址拉一份回来吧。")
                    persist()
                } else {
                    startStory(first)
                }
            }
        }
    }

    // ---------- 剧情 ----------

    /** 读过的章节不再开放，避免反复刷奖励；想重来就清空记录 / 重置进度 */
    fun startStory(story: Story) {
        if (isFinished(story)) {
            toast = "《" + story.title + "》已经读完了；想重来一次，先在「设置 → 数据」里清空记录或重置进度"
            return
        }
        storyId = story.id
        allDone = false
        addMessage(ChatRole.SYSTEM, "章节开始 · " + story.title)
        enterNode(story, story.startNodeId())
    }

    fun advanceStory() {
        val story = activeStory ?: return
        val node = activeNode ?: return
        val lines = node.linesFor(affinity, mood)

        if (revealed < lines.size) {
            addLine(lines[revealed])
            revealed += 1
            if (revealed >= lines.size && node.choicesFor(affinity, mood).isNotEmpty()) awaitingChoice = true
            persist()
            return
        }

        if (node.choicesFor(affinity, mood).isNotEmpty()) {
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
        val fromNode = nodeId
        awaitingChoice = false
        addMessage(ChatRole.USER, choice.text)

        // 选项奖励也去重：同一个节点的同一个选项只发一次
        val key = story.id + "/" + (fromNode ?: "-") + "/choice/" + choice.next + "/" + choice.text
        if (choice.affinity != 0 || choice.candy != 0 || choice.flower != 0 || choice.mood != 0) {
            if (!claimed.contains(key)) {
                claimed = claimed + key
                applyRewards(choice.affinity, choice.candy, choice.flower, choice.mood)
            }
        }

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
        val lines = node.linesFor(affinity, mood)
        val choices = node.choicesFor(affinity, mood)
        awaitingChoice = lines.isEmpty() && choices.isNotEmpty()

        if (node.affinity != 0 || node.candy != 0 || node.flower != 0 || node.mood != 0) {
            val key = story.id + "/" + node.id + "/" + node.rewardKey()
            if (!claimed.contains(key)) {
                claimed = claimed + key
                applyRewards(node.affinity, node.candy, node.flower, node.mood)
            }
        }

        if (node.narration.isNotBlank()) addMessage(ChatRole.NARRATION, node.narration)

        if (lines.isEmpty() && choices.isEmpty() && node.next.isNullOrBlank()) {
            finishChapter()
            return
        }
        persist()
    }

    /** 下一章：链接剧本 > 条件替换剧本 > 顺序下一章；都跳过已读完的 */
    private fun pickNext(current: Story?, endedNode: String?): Story? {
        val all = playableStories
        if (current == null) return all.firstOrNull { !finished.contains(it.id) }

        val chained = all
            .filter { it.id != current.id && !finished.contains(it.id) && it.afterStoryId == current.id }
            .filter { it.afterNodeId.isNullOrBlank() || it.afterNodeId == endedNode }
            .maxByOrNull { it.priority }
        if (chained != null) return chained

        val index = all.indexOfFirst { it.id == current.id }
        val ordered = if (index >= 0) {
            (index + 1 until all.size).asSequence().map { all[it] }.firstOrNull { !finished.contains(it.id) }
        } else null

        val replacing = all
            .filter { it.id != current.id && !finished.contains(it.id) }
            .filter { it.requires != null && it.requires.met(affinity, mood) }
            .maxByOrNull { it.priority }
        return replacing ?: ordered
    }

    private fun finishChapter() {
        val current = activeStory
        val endedNode = nodeId
        val index = playableStories.indexOfFirst { it.id == current?.id }

        if (current != null && !finished.contains(current.id)) {
            finished = finished + current.id
        }

        nodeId = null
        revealed = 0
        awaitingChoice = false
        typingId = null

        val next = pickNext(current, endedNode)
        if (next != null) {
            addMessage(ChatRole.SYSTEM, "——《" + (current?.title ?: "本章") + "》完 · 接着读《" + next.title + "》——")
            storyId = next.id
            allDone = false
            enterNode(next, next.startNodeId())
            return
        }

        addMessage(ChatRole.SYSTEM, "——《" + (current?.title ?: "本章") + "》完——")
        addMessage(ChatRole.NARRATION, "后面的章节还在写，敬请期待。")
        storyId = null
        allDone = true

        // 官方十章读完：象征性重启整个系统
        if (!isCustomPersona && playableStories.size >= 10 && index == 9) reboot = true
        persist()
    }

    fun dismissReboot() {
        if (!reboot) return
        reboot = false
        addMessage(ChatRole.SYSTEM, "系统重启完成 · YokituOS " + BuildConfig.VERSION_NAME)
        persist()
    }

    private fun applyRewards(affinityDelta: Int, candyDelta: Int, flowerDelta: Int, moodDelta: Int) {
        val parts = mutableListOf<String>()

        if (affinityDelta != 0) {
            val next = (affinity + affinityDelta).coerceIn(AFFINITY_MIN, AFFINITY_MAX)
            val real = next - affinity
            affinity = next
            if (real != 0) parts.add(if (real > 0) "好感度 +$real" else "好感度 $real")
        }
        if (candyDelta != 0) {
            val next = (candy + candyDelta).coerceAtLeast(0)
            val real = next - candy
            candy = next
            if (real != 0) parts.add(if (real > 0) "糖果 +$real" else "糖果 $real")
        }
        if (flowerDelta != 0) {
            val next = (flower + flowerDelta).coerceAtLeast(0)
            val real = next - flower
            flower = next
            if (real != 0) parts.add(if (real > 0) "小花 +$real" else "小花 $real")
        }
        if (moodDelta != 0) {
            val d = moodDelta.coerceIn(-MOOD_STEP, MOOD_STEP)
            val next = (mood + d).coerceIn(MOOD_MIN, MOOD_MAX)
            val real = next - mood
            mood = next
            if (real != 0) parts.add(if (real > 0) "心情 +$real" else "心情 $real")
        }

        if (parts.isNotEmpty()) {
            affinityPing = parts.joinToString(" · ")
            pingStamp += 1
        }
    }

    fun eatCandy() {
        if (candy <= 0) {
            toast = "还没有糖果，剧情里会掉"
            return
        }
        candy -= 1
        val phrases = activeCharacter.eatPhrases.ifEmpty { listOf("嗯，甜的。") }
        phrasePing = phrases.random().fillUserName(userAddress)
        phraseStamp += 1
        persist()
    }

    fun giveBackCandy() {
        if (candy <= 0) {
            toast = "还没有糖果可以还"
            return
        }
        candy -= 1
        val phrases = activeCharacter.giveBackPhrases.ifEmpty { listOf("……谢谢。") }
        phrasePing = phrases.random().fillUserName(userAddress)
        phraseStamp += 1
        persist()
    }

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
            mood = snap.mood.coerceIn(MOOD_MIN, MOOD_MAX)
            candy = snap.candy.coerceAtLeast(0)
            flower = snap.flower.coerceAtLeast(0)
            storyId = snap.storyId
            nodeId = snap.nodeId
            revealed = snap.revealed
            awaitingChoice = snap.awaitingChoice
            claimed = snap.claimed
            finished = snap.finished
            allDone = snap.allDone
        }
        messages = messages.take(index)
        typingId = null
        affinityPing = null
        toast = "已撤回，进度和奖励一起退回"
        persist()
    }

    // ---------- AI 对话 ----------

    fun sendAiMessage(raw: String) {
        val text = raw.trim()
        if (text.isEmpty() || aiBusy) return

        val current = settings
        val isLocal = current.aiBaseUrl.contains("localhost") || current.aiBaseUrl.contains("127.0.0.1")
        if (current.aiApiKey.isBlank() && !isLocal) {
            toast = "还没填 API Key，去「任务管理器 → AI 供应商」补上"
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
        val person = s.activeCharacter

        if (s.isCustomPersona) {
            val name = s.customName.ifBlank { "自定义角色" }
            builder.appendLine("你现在扮演「" + name + "」，这是用户自己定义的角色，你不是 Yocitu。")
            builder.appendLine("角色设定（用户提供，优先遵守）：")
            builder.appendLine(s.customPersona.ifBlank { "（用户还没写设定，就演一个普通、友善、会接话的角色。）" })
        } else {
            OfficialPersona.PROMPT_LINES.forEach { builder.appendLine(it) }
            if (person.persona.isNotBlank()) {
                builder.appendLine("当前角色补充设定：")
                builder.appendLine(person.persona)
            }
        }

        builder.appendLine("对话风格：口语化，简短（一般 1-3 句），不要写长篇独白。")
        builder.appendLine("边界：不做恋爱向、暧昧向互动；不提供有害内容；遇到这类话题自然地带开。")

        if (userAddress.isNotBlank()) builder.appendLine("你对用户的称呼是「" + userAddress + "」。")
        builder.appendLine("当前好感度：" + affinity + "（" + AFFINITY_MIN + "-" + AFFINITY_MAX + "，可能为负）。")
        builder.appendLine("当前心情：" + mood + "（" + MOOD_MIN + "-" + MOOD_MAX + "）。")
        builder.appendLine("用户糖果：" + candy + "，小花：" + flower + "。")
        if (!s.isCustomPersona && s.aiPersona.isNotBlank()) {
            builder.appendLine("补充设定（用户提供，优先遵守）：")
            builder.append(s.aiPersona)
        }
        return builder.toString()
    }

    // ---------- 同步 ----------

    fun syncStories(manifestInput: String) {
        if (syncBusy) return
        val url = if (isCustomPersona) {
            manifestInput.trim().ifBlank { settings.manifestUrl.trim() }
        } else {
            OFFICIAL_MANIFEST
        }
        if (url.isBlank()) {
            toast = "先填 manifest 地址"
            return
        }
        syncBusy = true
        viewModelScope.launch {
            runCatching { storySyncer.syncManifest(url) }
                .onSuccess { result ->
                    val saved = withContext(Dispatchers.IO) {
                        storyRepository.clearSynced()
                        result.files.count { (name, content) -> storyRepository.saveSynced(name, content) }
                    }
                    stories = withContext(Dispatchers.IO) { storyRepository.loadAll() }
                    if (result.characters.isNotEmpty()) {
                        updateSettings { s -> s.copy(characters = mergeCharacters(s.characters, result.characters)) }
                    }
                    updateSettings { it.copy(manifestUrl = url, lastSyncAt = System.currentTimeMillis()) }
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

    private fun mergeCharacters(local: List<CharacterDef>, remote: List<CharacterDef>): List<CharacterDef> {
        val merged = local.toMutableList()
        remote.forEach { r ->
            val idx = merged.indexOfFirst { it.key == r.key }
            if (idx >= 0) merged[idx] = r.copy(official = true) else merged.add(r.copy(official = true))
        }
        return merged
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
            finished = emptyList()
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

    fun exportBackup(): String {
        val file = BackupFile(
            exportedAt = System.currentTimeMillis(),
            settings = settings,
            chat = ChatSave(
                messages = messages,
                affinity = affinity,
                mood = mood,
                candy = candy,
                flower = flower,
                storyId = storyId,
                nodeId = nodeId,
                revealed = revealed,
                awaitingChoice = awaitingChoice,
                claimedNodes = claimed,
                allDone = allDone,
                finished = finished,
            ),
        )
        return backupJson.encodeToString(BackupFile.serializer(), file)
    }

    fun importBackup(text: String): Boolean {
        val data = runCatching {
            backupJson.decodeFromString(BackupFile.serializer(), text)
        }.getOrNull() ?: return false

        settings = data.settings
        messages = data.chat.messages
        affinity = data.chat.affinity.coerceIn(AFFINITY_MIN, AFFINITY_MAX)
        mood = data.chat.mood.coerceIn(MOOD_MIN, MOOD_MAX)
        candy = data.chat.candy.coerceAtLeast(0)
        flower = data.chat.flower.coerceAtLeast(0)
        storyId = data.chat.storyId
        nodeId = data.chat.nodeId
        revealed = data.chat.revealed
        awaitingChoice = data.chat.awaitingChoice
        claimed = data.chat.claimedNodes
        finished = data.chat.finished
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
        mood = 0
        candy = 0
        flower = 0
        messages = emptyList()
        storyId = null
        nodeId = null
        revealed = 0
        awaitingChoice = false
        claimed = emptyList()
        finished = emptyList()
        typingId = null
        allDone = false
        affinityPing = null
        toast = "进度已重置"
        persist()
    }

    // ---------- 内部 ----------

    private fun currentSavePoint(): SavePoint = SavePoint(
        affinity = affinity,
        mood = mood,
        candy = candy,
        flower = flower,
        storyId = storyId,
        nodeId = nodeId,
        revealed = revealed,
        awaitingChoice = awaitingChoice,
        claimed = claimed,
        allDone = allDone,
        finished = finished,
    )

    private fun addMessage(
        role: ChatRole,
        text: String,
        speaker: String? = null,
        light: String? = null,
        dark: String? = null,
        ghost: Boolean = false,
        outline: Boolean = false,
        kind: String? = null,
    ) {
        val message = ChatMessage(
            id = UUID.randomUUID().toString(),
            role = role.name,
            text = text.fillUserName(userAddress),
            at = System.currentTimeMillis(),
            snap = if (role == ChatRole.USER) currentSavePoint() else null,
            speaker = speaker,
            light = light,
            dark = dark,
            ghost = ghost,
            outline = outline,
            kind = kind,
        )
        messages = messages + message
        if (role == ChatRole.YOCITU) typingId = message.id
    }

    private fun addLine(line: StoryLine) {
        val name = line.speaker?.takeIf { it.isNotBlank() }
        val ghost = name != null && name == personaName
        addMessage(
            role = ChatRole.YOCITU,
            text = line.text,
            speaker = name ?: personaName,
            light = line.light,
            dark = line.dark,
            ghost = ghost,
            outline = name != null && !ghost,
        )
    }

    private fun persist() {
        val snapshot = ChatSave(
            messages = messages,
            affinity = affinity,
            mood = mood,
            candy = candy,
            flower = flower,
            storyId = storyId,
            nodeId = nodeId,
            revealed = revealed,
            awaitingChoice = awaitingChoice,
            claimedNodes = claimed,
            allDone = allDone,
            finished = finished,
        )
        persistJob?.cancel()
        persistJob = viewModelScope.launch {
            delay(200)
            chatStore.save(snapshot)
        }
    }
}
