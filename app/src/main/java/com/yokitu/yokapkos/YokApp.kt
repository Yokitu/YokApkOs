package com.yokitu.yokapkos

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.yokitu.yokapkos.data.AiClient
import com.yokitu.yokapkos.data.ChatStore
import com.yokitu.yokapkos.data.CrashHandler
import com.yokitu.yokapkos.data.SettingsStore
import com.yokitu.yokapkos.data.StatPoint
import com.yokitu.yokapkos.data.StatsStore
import com.yokitu.yokapkos.data.StoryRepository
import com.yokitu.yokapkos.data.StorySyncer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class YokApp : Application() {

    lateinit var container: AppContainer
        private set

    /** 整个进程共用一份状态：多 Activity 切来切去不会把好感、心情、聊天重新加载一遍 */
    lateinit var vm: AppViewModel
        private set

    /** 角色提过 Shizuku 没有：全局去重，别每个页面都弹一次 */
    var shizukuAsked by mutableStateOf(false)

    override fun onCreate() {
        super.onCreate()
        CrashHandler.install(this)
        container = AppContainer(this)
        vm = AppViewModel(this)
        startStatsRecorder()
    }

    /** 每 2 秒看一眼前四项数值，变了就追加一行快照。统计从装上新包这一刻开始攒 */
    private fun startStatsRecorder() {
        val app = this
        CoroutineScope(Dispatchers.Main.immediate).launch {
            var last: StatPoint? = null
            while (true) {
                delay(2000)
                if (vm.loading) continue
                val point = StatPoint(
                    t = System.currentTimeMillis(),
                    a = vm.affinity,
                    m = vm.mood,
                    c = vm.candy,
                    f = vm.flower,
                )
                val prev = last
                if (prev == null) {
                    last = point
                    withContext(Dispatchers.IO) { StatsStore.append(app, point) }
                } else if (prev.a != point.a || prev.m != point.m || prev.c != point.c || prev.f != point.f) {
                    last = point
                    withContext(Dispatchers.IO) { StatsStore.append(app, point) }
                }
            }
        }
    }
}

/** 手写依赖容器，不引 Hilt，少一点构建风险。 */
class AppContainer(context: Context) {
    val settingsStore = SettingsStore(context)
    val chatStore = ChatStore(context)
    val storyRepository = StoryRepository(context)
    val aiClient = AiClient()
    val storySyncer = StorySyncer()
}
