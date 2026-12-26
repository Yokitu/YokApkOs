package com.yokitu.yokapkos.data

import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Process
import android.util.Log
import com.yokitu.yokapkos.CrashActivity
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.system.exitProcess

/** 崩了就走 Recovery 那一屏，同时把栈落到 logs/ */
object CrashHandler {

    fun install(app: Application) {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            val stack = Log.getStackTraceString(error)
            runCatching { write(app, stack) }
            runCatching {
                val intent = Intent(app, CrashActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                    .putExtra(CrashActivity.EXTRA_STACK, stack)
                app.startActivity(intent)
            }
            runCatching { Thread.sleep(500) }
            Process.killProcess(Process.myPid())
            exitProcess(10)
            previous?.uncaughtException(thread, error)
        }
    }

    /** Caso：把崩因存成 logs/crash_日期时间.txt，返回路径 */
    fun saveReport(context: Context, stack: String): String = write(context, stack)

    private fun write(context: Context, stack: String): String {
        val dir = File(context.filesDir, "logs")
        if (!dir.exists()) dir.mkdirs()
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val file = File(dir, "crash_" + stamp + ".txt")
        runCatching {
            file.writeText("# " + stamp + "\n\n" + stack.ifBlank { "（没有栈）" } + "\n")
        }
        return file.absolutePath
    }
}
