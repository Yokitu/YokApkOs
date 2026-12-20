package com.yokitu.yokapkos

import android.app.Application
import android.content.Context
import com.yokitu.yokapkos.data.AiClient
import com.yokitu.yokapkos.data.ChatStore
import com.yokitu.yokapkos.data.SettingsStore
import com.yokitu.yokapkos.data.StoryRepository
import com.yokitu.yokapkos.data.StorySyncer

class YokApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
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
