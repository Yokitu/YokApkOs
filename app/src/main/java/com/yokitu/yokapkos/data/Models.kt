package com.yokitu.yokapkos.data

import kotlinx.serialization.Serializable

/** 全部本地设置，整体以一个 JSON 存在 DataStore 里。 */
@Serializable
data class AppSettings(
    val userName: String = "",
    val onboarded: Boolean = false,
    /** 0 = 跟随系统，1 = 浅色，2 = 深色 */
    val themeMode: Int = 0,
    val aiBaseUrl: String = "https://api.openai.com/v1",
    val aiApiKey: String = "",
    val aiModel: String = "gpt-4o-mini",
    val aiPersona: String = "",
    val useAiMode: Boolean = false,
    val storyOwner: String = "Yokitu",
    val storyRepo: String = "TiryWebsite",
    val storyPath: String = "Tirvod/YokituAPK_OS",
    /** 剧情同步的加速域名（Pages 自定义域名），留空则只走 GitHub 官方线路 */
    val storySite: String = "tiry.itlaozai.top",
    val lastSyncAt: Long = 0L,
)

enum class ChatRole {
    NARRATION,
    YOCITU,
    USER,
    SYSTEM,
}

@Serializable
data class ChatMessage(
    val id: String,
    val role: String,
    val text: String,
    val at: Long,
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

@Serializable
data class StoryNode(
    val id: String = "",
    val narration: String = "",
    val lines: List<String> = emptyList(),
    val affinity: Int = 0,
    val next: String? = null,
    val choices: List<StoryChoice> = emptyList(),
)

@Serializable
data class StoryChoice(
    val text: String = "",
    val next: String = "",
    val affinity: Int = 0,
)
