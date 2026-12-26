package com.yokitu.yokapkos.data

import android.content.Context
import android.content.pm.PackageManager
import rikka.shizuku.Shizuku
import java.io.BufferedReader

/**
 * Shizuku 桥：检测在不在、申请授权、以 shell 身份跑命令（reboot recovery / dumpsys）。
 * 没装、没运行、没授权时全部安静返回失败，绝不崩。
 */
object ShizukuHelper {

    private const val REQ_CODE = 4210
    private const val SHIZUKU_PKG = "moe.shizuku.privileged.api"

    fun installed(context: Context): Boolean {
        return try {
            context.packageManager.getPackageInfo(SHIZUKU_PKG, 0)
            true
        } catch (e: Exception) {
            false
        }
    }

    fun running(): Boolean {
        return try {
            Shizuku.pingBinder()
        } catch (e: Throwable) {
            false
        }
    }

    fun granted(): Boolean {
        return try {
            running() && (Shizuku.isPreV11() || Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED)
        } catch (e: Throwable) {
            false
        }
    }

    fun request(): Boolean {
        if (!running()) return false
        if (granted()) return true
        return try {
            Shizuku.requestPermission(REQ_CODE)
            true
        } catch (e: Throwable) {
            false
        }
    }

    /** 反射调 Shizuku.newProcess：它标了库内可见，直接写编译不过，运行期仍是 public */
    private fun newProcess(command: Array<String>): Process? {
        return try {
            val method = Shizuku::class.java.getMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java,
            )
            method.invoke(null, command, null, null) as? Process
        } catch (e: Throwable) {
            null
        }
    }

    fun rebootRecovery(): Boolean {
        if (!granted()) return false
        val process = newProcess(arrayOf("reboot", "recovery")) ?: return false
        return try {
            process.waitFor()
            true
        } catch (e: Throwable) {
            false
        }
    }

    /** 跑一条 shell 命令并返回输出（dumpsys 这类）；未授权返回 null */
    fun exec(shell: String): String? {
        if (!granted()) return null
        val process = newProcess(arrayOf("sh", "-c", shell)) ?: return null
        return try {
            val out = StringBuilder()
            BufferedReader(process.inputStream.reader()).useLines { lines ->
                lines.forEach { out.appendLine(it) }
                // 拿不到时至少等进程结束
            }
            process.waitFor()
            out.toString()
        } catch (e: Throwable) {
            null
        }
    }

    fun statusText(context: Context): String {
        return when {
            !installed(context) -> "没装 Shizuku"
            !running() -> "Shizuku 已装但没在运行"
            granted() -> "已授权"
            else -> "等授权"
        }
    }
}
