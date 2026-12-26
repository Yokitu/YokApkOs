package com.yokitu.yokapkos.data

import android.content.Context
import android.content.pm.PackageManager
import rikka.shizuku.Shizuku

/**
 * Shizuku 桥：检测在不在、申请授权、以 shell 身份执行 reboot recovery。
 * 用户没装、没运行、没授权时全部安静返回 false，绝不崩。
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

    /** 请求授权；返回 false 表示 Shizuku 没在跑，谈授权没意义 */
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

    /** 反射调 Shizuku.newProcess：它标了库内可见，直接写编译不过（run 58 的错），运行期仍是 public */
    fun rebootRecovery(): Boolean {
        if (!granted()) return false
        return try {
            val method = Shizuku::class.java.getMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java,
            )
            val process = method.invoke(null, arrayOf("reboot", "recovery"), null, null) as? Process
            if (process == null) {
                false
            } else {
                process.waitFor()
                true
            }
        } catch (e: Throwable) {
            false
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
