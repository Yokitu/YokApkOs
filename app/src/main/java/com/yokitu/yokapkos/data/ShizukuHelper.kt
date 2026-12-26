package com.yokitu.yokapkos.data

import android.content.Context
import android.content.pm.PackageManager
import rikka.shizuku.Shizuku

/**
 * Shizuku 桥：只做三件事——检测在不在、申请授权、以 shell 身份执行 reboot recovery。
 * 用户没装 Shizuku 或没授权时，一切都安静地返回 false，绝不崩。
 */
object ShizukuHelper {

    private const val REQ_CODE = 4210
    private const val SHIZUKU_PKG = "moe.shizuku.privileged.api"

    fun installed(context: Context): Boolean = try {
        context.packageManager.getPackageInfo(SHIZUKU_PKG, 0)
        true
    } catch (e: Exception) {
        false
    }

    fun running(): Boolean = try {
        Shizuku.pingBinder()
    } catch (e: Throwable) {
        false
    }

    fun granted(): Boolean = try {
        running() && (Shizuku.isPreV11() || Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED)
    } catch (e: Throwable) {
        false
    }

    /** 请求授权；返回 false 表示 Shizuku 没在跑，谈授权没意义 */
    fun request(): Boolean = try {
        when {
            !running() -> false
            granted() -> true
            else -> {
                Shizuku.requestPermission(REQ_CODE)
                true
            }
        }
    } catch (e: Throwable) {
        false
    }

    /** 真·重启到 recovery。需要已授权，否则返回 false 由界面兜底说明 */
    fun rebootRecovery(): Boolean = try {
        if (!granted()) return false
        Shizuku.newProcess(arrayOf("reboot", "recovery"), null, null).waitFor()
        true
    } catch (e: Throwable) {
        false
    }

    fun statusText(context: Context): String = when {
        !installed(context) -> "没装 Shizuku"
        !running() -> "Shizuku 已装但没在运行"
        granted() -> "已授权"
        else -> "等授权"
    }
}
