package com.yokitu.yokapkos.data

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 剧情里插的 adb 指令：不危险的一次确认就够，危险的每次都问 */
object StoryShell {

    private const val PREFS = "yok_story_shell"
    private const val KEY_ACK = "acked"

    private val DANGER = listOf(
        "reboot",
        "recovery",
        "bootloader",
        "fastboot",
        "rm -rf",
        "pm uninstall",
        "pm clear",
        "pm disable",
        "pm enable",
        "pm grant",
        "pm revoke",
        "wipe",
        "mkfs",
        "dd if=",
        "settings put",
        "settings delete",
        "setprop",
        "am force-stop",
        "am kill",
        "chmod ",
    )

    fun acked(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_ACK, false)

    fun ack(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_ACK, true).apply()
    }

    fun isDangerous(command: String): Boolean {
        val lower = command.lowercase(Locale.ROOT)
        return DANGER.any { lower.contains(it) }
    }

    /** 去掉 adb 前缀，Shizuku 只接 shell 部分 */
    fun normalize(command: String): String {
        var cmd = command.trim()
        if (cmd.startsWith("adb shell ")) cmd = cmd.removePrefix("adb shell ")
        else if (cmd.startsWith("adb ")) cmd = cmd.removePrefix("adb ")
        return cmd.trim()
    }

    /** 把一次执行结果落到 logs/，返回文件路径 */
    fun log(context: Context, command: String, output: String?): String {
        val dir = File(context.filesDir, "logs")
        if (!dir.exists()) dir.mkdirs()
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val file = File(dir, "shell_" + stamp + ".txt")
        runCatching {
            file.writeText(
                "# " + stamp + "\n$ " + command + "\n\n" + (output ?: "（没有输出 / Shizuku 没授权）") + "\n",
            )
        }
        return file.absolutePath
    }
}
