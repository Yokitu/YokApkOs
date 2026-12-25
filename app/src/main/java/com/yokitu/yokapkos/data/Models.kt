package com.yokitu.yokapkos.data

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildClassSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.time.LocalDate
import java.time.MonthDay
import java.time.temporal.ChronoUnit
import kotlin.math.abs

/** 好感度允许负数（可以欠好感），上下限对称。 */
const val AFFINITY_MIN = -1000
const val AFFINITY_MAX = 1000

/** 心情范围，单次变化不超过 ±15。 */
const val MOOD_MIN = -100
const val MOOD_MAX = 100
const val MOOD_STEP = 15

const val OFFICIAL_MANIFEST = "https://tiry.itlaozai.top/Tirvod/YokituAPK_OS/manifest.json"
const val OFFICIAL_CHARACTER_ID = "yocitu"

/** 题目用的角色：名字 + 亮/暗两种主题色 + 人设 + 吃糖/还糖时弹的短语。 */
@Serializable
data class CharacterDef(
    val id: String = "",
    val name: String = "",
    val light: String = "#4DD0B1",
    val dark: String = "#123A33",
    val persona: String = "",
    val official: Boolean = false,
    val eatPhrases: List<String> = emptyList(),
    val giveBackPhrases: List<String> = emptyList(),
) {
    val key: String get() = if (id.isNotBlank()) id else name
}

fun defaultCharacters(): List<CharacterDef> = listOf(
    CharacterDef(
        id = OFFICIAL_CHARACTER_ID,
        name = "Yocitu",
        light = "#4DD0B1",
        dark = "#123A33",
        persona = OfficialPersona.SUMMARY,
        official = true,
        eatPhrases = listOf("……糖你吃了。甜不甜？", "{user_name}，吃糖的样子比平时松一点。", "小心牙齿。"),
        giveBackPhrases = listOf("给我的？那我收着。", "我不太吃甜的，你留着吧。", "下次别全给我，自己留一颗。"),
    ),
    CharacterDef(
        id = "xicetie",
        name = "西策铁",
        light = "#3D7BF7",
        dark = "#12244A",
        persona = "话少，句子短，先动手再解释；对系统比对人有耐心。",
        eatPhrases = listOf("嗯。", "还有吗。"),
        giveBackPhrases = listOf("我用不上。", "收下了。"),
    ),
)

/** 全部本地设置，整体以一个 JSON 存在 DataStore 里。 */
@Serializable
data class AppSettings(
    val userName: String = "",
    val onboarded: Boolean = false,
    val themeMode: Int = 0,
    val themeSeed: String = "#4DD0B1",
    val themeSeedSource: Int = 0,
    val aiBaseUrl: String = "https://api.openai.com/v1",
    val aiApiKey: String = "",
    val aiModel: String = "gpt-4o-mini",
    val aiPersona: String = "",
    val useAiMode: Boolean = false,
    val personaMode: Int = 0,
    val customName: String = "自定义角色",
    val customPersona: String = "",
    val storyOwner: String = "Yokitu",
    val storyRepo: String = "TiryWebsite",
    val storyPath: String = "Tirvod/YokituAPK_OS",
    val storySite: String = "tiry.itlaozai.top",
    val lastSyncAt: Long = 0L,
    /** 剧情同步只收 manifest 地址 */
    val manifestUrl: String = OFFICIAL_MANIFEST,
    /** 多角色：不限于两个 */
    val characters: List<CharacterDef> = defaultCharacters(),
    val activeCharacterId: String = OFFICIAL_CHARACTER_ID,
    /** 有意晃手机时弹当前页面说明 */
    val shakeHelp: Boolean = true,
) {
    val isCustomPersona: Boolean get() = personaMode == 1

    val activeCharacter: CharacterDef
        get() = characters.firstOrNull { it.key == activeCharacterId }
            ?: characters.firstOrNull()
            ?: defaultCharacters().first()

    val displayName: String
        get() = if (isCustomPersona) customName.ifBlank { "自定义角色" } else activeCharacter.name
}

enum class ChatRole { NARRATION, YOCITU, USER, SYSTEM }

@Serializable
data class SavePoint(
    val affinity: Int = 0,
    val mood: Int = 0,
    val candy: Int = 0,
    val flower: Int = 0,
    val storyId: String? = null,
    val nodeId: String? = null,
    val revealed: Int = 0,
    val awaitingChoice: Boolean = false,
    val claimed: List<String> = emptyList(),
    val allDone: Boolean = false,
)

/** speaker 不为空就是别的角色在说话；ghost 表示不是对用户说的，半透明展示 */
@Serializable
data class ChatMessage(
    val id: String,
    val role: String,
    val text: String,
    val at: Long,
    val snap: SavePoint? = null,
    val speaker: String? = null,
    val light: String? = null,
    val dark: String? = null,
    val ghost: Boolean = false,
    val outline: Boolean = false,
    val kind: String? = null,
)

fun String.toChatRole(): ChatRole = runCatching { ChatRole.valueOf(this) }.getOrDefault(ChatRole.SYSTEM)

@Serializable
data class ChatSave(
    val messages: List<ChatMessage> = emptyList(),
    val affinity: Int = 0,
    val mood: Int = 0,
    val candy: Int = 0,
    val flower: Int = 0,
    val storyId: String? = null,
    val nodeId: String? = null,
    val revealed: Int = 0,
    val awaitingChoice: Boolean = false,
    val claimedNodes: List<String> = emptyList(),
    val allDone: Boolean = false,
)

@Serializable
data class BackupFile(
    val app: String = "YokituOS",
    val version: Int = 2,
    val exportedAt: Long = 0L,
    val settings: AppSettings = AppSettings(),
    val chat: ChatSave = ChatSave(),
)

/** 一句台词：可以带说话人和其他角色的配色（数组写法 [名字,亮色,暗色,文本]） */
@Serializable(with = StoryLineSerializer::class)
data class StoryLine(
    val text: String = "",
    val speaker: String? = null,
    val light: String? = null,
    val dark: String? = null,
)

object StoryLineSerializer : KSerializer<StoryLine> {
    override val descriptor: SerialDescriptor = buildClassSerialDescriptor("StoryLine")

    override fun deserialize(decoder: Decoder): StoryLine {
        val input = decoder as? JsonDecoder ?: return StoryLine(text = decoder.decodeString())
        return when (val el = input.decodeJsonElement()) {
            is JsonPrimitive -> StoryLine(text = el.contentOrNull.orEmpty())
            is JsonArray -> {
                val a = el.map { it.jsonPrimitive.contentOrNull.orEmpty() }
                when (a.size) {
                    0 -> StoryLine()
                    1 -> StoryLine(text = a[0])
                    2 -> StoryLine(speaker = a[0], text = a[1])
                    3 -> StoryLine(speaker = a[0], light = a[1], dark = a[2])
                    else -> StoryLine(speaker = a[0], light = a[1], dark = a[2], text = a.drop(3).joinToString(" "))
                }
            }

            is JsonObject -> StoryLine(
                text = el["text"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                speaker = el["name"]?.jsonPrimitive?.contentOrNull
                    ?: el["speaker"]?.jsonPrimitive?.contentOrNull,
                light = el["light"]?.jsonPrimitive?.contentOrNull,
                dark = el["dark"]?.jsonPrimitive?.contentOrNull,
            )

            else -> StoryLine()
        }
    }

    override fun serialize(encoder: Encoder, value: StoryLine) {
        val out = encoder as? JsonEncoder ?: return
        out.encodeJsonElement(buildJsonObject {
            put("text", JsonPrimitive(value.text))
            value.speaker?.let { put("name", JsonPrimitive(it)) }
            value.light?.let { put("light", JsonPrimitive(it)) }
            value.dark?.let { put("dark", JsonPrimitive(it)) }
        })
    }
}

/** 条件剧本的门槛：好感 / 心情 任一项满足即算命中 */
@Serializable
data class StoryRequirement(
    val affinityMin: Int? = null,
    val affinityMax: Int? = null,
    val moodMin: Int? = null,
    val moodMax: Int? = null,
) {
    fun met(affinity: Int, mood: Int): Boolean {
        val a = (affinityMin == null || affinity >= affinityMin) && (affinityMax == null || affinity <= affinityMax)
        val m = (moodMin == null || mood >= moodMin) && (moodMax == null || mood <= moodMax)
        return a && m
    }
}

@Serializable
data class Story(
    val id: String = "",
    val title: String = "",
    val start: String = "",
    val nodes: List<StoryNode> = emptyList(),
    val chars: List<CharacterDef> = emptyList(),
    /** 时令剧本："MM-DD"，前后 seasonWindow 天内能玩 */
    val season: String? = null,
    val seasonWindow: Int = 14,
    /** 条件剧本：条件成立时替换原本的下一章 */
    val requires: StoryRequirement? = null,
    /** 链接剧本：上一章在 afterNodeId 结束时接过来 */
    val afterStoryId: String? = null,
    val afterNodeId: String? = null,
    /** 从哪个节点开始（默认 start） */
    val startAt: String? = null,
    val priority: Int = 0,
) {
    fun node(nodeId: String?): StoryNode? {
        if (nodeId == null) return null
        return nodes.firstOrNull { it.id == nodeId }
    }

    fun startNodeId(): String = startAt?.takeIf { node(it) != null } ?: start

    fun inSeason(today: LocalDate = LocalDate.now()): Boolean {
        val raw = season?.trim().orEmpty()
        if (raw.isEmpty()) return true
        val md = runCatching { MonthDay.parse(raw) }.getOrNull() ?: return true
        val target = runCatching { md.atYear(today.year) }.getOrNull() ?: return true
        val diff = abs(ChronoUnit.DAYS.between(today, target))
        val wrapped = 365L - diff
        return minOf(diff, wrapped) <= seasonWindow.coerceAtLeast(0).toLong()
    }
}

@Serializable
data class StoryVariant(
    val minAffinity: Int = AFFINITY_MIN,
    val maxAffinity: Int = AFFINITY_MAX,
    val minMood: Int = MOOD_MIN,
    val maxMood: Int = MOOD_MAX,
    val lines: List<StoryLine> = emptyList(),
)

@Serializable
data class StoryNode(
    val id: String = "",
    val narration: String = "",
    val lines: List<StoryLine> = emptyList(),
    val affinity: Int = 0,
    val candy: Int = 0,
    val flower: Int = 0,
    val mood: Int = 0,
    val next: String? = null,
    val choices: List<StoryChoice> = emptyList(),
    val variants: List<StoryVariant> = emptyList(),
)

@Serializable
data class StoryChoice(
    val text: String = "",
    val next: String = "",
    val affinity: Int = 0,
    val candy: Int = 0,
    val flower: Int = 0,
    val mood: Int = 0,
    val minAffinity: Int = AFFINITY_MIN,
    val maxAffinity: Int = AFFINITY_MAX,
    val minMood: Int = MOOD_MIN,
    val maxMood: Int = MOOD_MAX,
) {
    fun available(affinity: Int, mood: Int): Boolean =
        affinity in minAffinity..maxAffinity && mood in minMood..maxMood
}

fun StoryVariant.matches(affinity: Int, mood: Int): Boolean =
    affinity in minAffinity..maxAffinity && mood in minMood..maxMood

fun StoryNode.linesFor(affinity: Int, mood: Int): List<StoryLine> =
    variants.firstOrNull { it.matches(affinity, mood) && it.lines.isNotEmpty() }?.lines ?: lines

fun StoryNode.choicesFor(affinity: Int, mood: Int): List<StoryChoice> =
    choices.filter { it.available(affinity, mood) }

fun StoryNode.rewardKey(): String = listOf(id, affinity, candy, flower, mood).joinToString("|")

/** 把台词里的 {user_name} 换成用户自己起的名字 */
fun String.fillUserName(userName: String): String =
    if (contains("{user_name}")) replace("{user_name}", userName.ifBlank { "你" }) else this
