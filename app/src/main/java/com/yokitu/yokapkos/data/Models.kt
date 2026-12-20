package com.yokitu.yokapkos.data

import kotlinx.serialization.Serializable

/** 好感度上下限，与 docs/STORY_FORMAT.md 保持一致。 */
const val AFFINITY_MIN = 0
const val AFFINITY_MAX = 1000

/** 官方剧情目录：Yocitu 人设下锁定，用户改不了；自定义角色才能换成自己的仓库。 */
const val OFFICIAL_STORY_OWNER = "Yokitu"
const val OFFICIAL_STORY_REPO = "TiryWebsite"
const val OFFICIAL_STORY_PATH = "Tirvod/YokituAPK_OS"
const val OFFICIAL_STORY_SITE = "tiry.itlaozai.top"

/** 全部本地设置，整体以一个 JSON 存在 DataStore 里。 */
@Serializable
data class AppSettings(
    val userName: String = "",
    val onboarded: Boolean = false,
    /** 0 = 跟随系统，1 = 浅色，2 = 深色 */
    val themeMode: Int = 0,
    /** 主题色种子，形如 #4DD0B1；不再锁死绿色 */
    val themeSeed: String = "#4DD0B1",
    /** 0 = 预设/手选色值，1 = 从壁纸取色 */
    val themeSeedSource: Int = 0,
    val aiBaseUrl: String = "https://api.openai.com/v1",
    val aiApiKey: String = "",
    val aiModel: String = "gpt-4o-mini",
    val aiPersona: String = "",
    val useAiMode: Boolean = false,
    /** 0 = Yocitu（官方，人设不可改），1 = 自定义角色 */
    val personaMode: Int = 0,
    val customName: String = "自定义角色",
    val customPersona: String = "",
    val storyOwner: String = OFFICIAL_STORY_OWNER,
    val storyRepo: String = OFFICIAL_STORY_REPO,
    val storyPath: String = OFFICIAL_STORY_PATH,
    /** 剧情同步的加速域名（Pages 自定义域名），留空则只走 GitHub 官方线路 */
    val storySite: String = OFFICIAL_STORY_SITE,
    val lastSyncAt: Long = 0L,
) {
    val isCustomPersona: Boolean get() = personaMode == 1
    val displayName: String get() = if (isCustomPersona) customName.ifBlank { "自定义角色" } else "Yocitu"
}

enum class ChatRole {
    NARRATION,
    YOCITU,
    USER,
    SYSTEM,
}

/** 一条消息产生之前的存档点，用来做撤回。 */
@Serializable
data class SavePoint(
    val affinity: Int = 0,
    val storyId: String? = null,
    val nodeId: String? = null,
    val revealed: Int = 0,
    val awaitingChoice: Boolean = false,
    val claimed: List<String> = emptyList(),
    /** 是否已经把所有章节读完（读完就停在「敬请期待」，不再从头重来） */
    val allDone: Boolean = false,
)

@Serializable
data class ChatMessage(
    val id: String,
    val role: String,
    val text: String,
    val at: Long,
    val snap: SavePoint? = null,
)

fun String.toChatRole(): ChatRole = runCatching { ChatRole.valueOf(this) }.getOrDefault(ChatRole.SYSTEM)

@Serializable
data class ChatSave(
    val messages: List<ChatMessage> = emptyList(),
    val affinity: Int = 0,
    val storyId: String? = null,
    val nodeId: String? = null,
    val revealed: Int = 0,
    val awaitingChoice: Boolean = false,
    /** 已经领过进门好感度的节点，格式 "storyId/nodeId"，防止重复领取 */
    val claimedNodes: List<String> = emptyList(),
    /** 全部章节读完后为 true，首页只显示「敬请期待」 */
    val allDone: Boolean = false,
)

/** 备份文件（*.ykos）：设置 + 聊天存档一起打包，换机/重装前导出一份。 */
@Serializable
data class BackupFile(
    val app: String = "YokituOS",
    val version: Int = 1,
    val exportedAt: Long = 0L,
    val settings: AppSettings = AppSettings(),
    val chat: ChatSave = ChatSave(),
)

@Serializable
data class Story(
    val id: String = "",
    val title: String = "",
    val start: String = "",
    val nodes: List<StoryNode> = emptyList(),
) {
    fun node(nodeId: String?): StoryNode? {
        if (nodeId == null) return null
        return nodes.firstOrNull { it.id == nodeId }
    }
}

/**
 * 按好感度条件出场的台词组：命中的第一条（且 lines 不为空）会取代节点的 lines，
 * 没写 variants 或一条都不命中时，还是用节点的 lines。旧剧情 JSON 不用改。
 */
@Serializable
data class StoryVariant(
    /** 好感度不低于这个值才命中，默认 0 */
    val minAffinity: Int = AFFINITY_MIN,
    /** 好感度不高于这个值才命中，默认 1000 */
    val maxAffinity: Int = AFFINITY_MAX,
    val lines: List<String> = emptyList(),
)

@Serializable
data class StoryNode(
    val id: String = "",
    val narration: String = "",
    val lines: List<String> = emptyList(),
    val affinity: Int = 0,
    val next: String? = null,
    val choices: List<StoryChoice> = emptyList(),
    /** 按好感度分支的台词组，可选；从上到下匹配第一条 */
    val variants: List<StoryVariant> = emptyList(),
)

@Serializable
data class StoryChoice(
    val text: String = "",
    val next: String = "",
    val affinity: Int = 0,
    /** 好感度不低于这个值才显示这个选项，默认 0（旧剧情不写也能正常显示） */
    val minAffinity: Int = AFFINITY_MIN,
    /** 好感度不高于这个值才显示这个选项，默认 1000 */
    val maxAffinity: Int = AFFINITY_MAX,
) {
    fun available(affinity: Int): Boolean = affinity in minAffinity..maxAffinity
}

fun StoryVariant.matches(affinity: Int): Boolean = affinity in minAffinity..maxAffinity

/** 当前好感度下这个节点该说的台词。 */
fun StoryNode.linesFor(affinity: Int): List<String> =
    variants.firstOrNull { it.matches(affinity) && it.lines.isNotEmpty() }?.lines ?: lines

/** 当前好感度下能看到的选项。 */
fun StoryNode.choicesFor(affinity: Int): List<StoryChoice> = choices.filter { it.available(affinity) }

/** 把台词里的 {user_name} 换成用户自己起的名字。 */
fun String.fillUserName(userName: String): String =
    if (contains("{user_name}")) replace("{user_name}", userName.ifBlank { "你" }) else this
