package com.gis.app

import android.app.Application
import android.os.Handler
import android.os.Looper
import com.gis.app.platform.initPreferenceStore
import com.gis.app.platform.setupCrashCapture
import com.gis.app.update.GisUpdateHost
import com.taotao.music.update.HotUpdate
import com.taotao.music.update.HotUpdateSession

class GisApplication : Application() {
    lateinit var hotUpdateSession: HotUpdateSession
        private set
    var activePatchVersion: Int = 0
        private set

    override fun onCreate() {
        super.onCreate()
        // 持久化与崩溃捕获最先就位
        initPreferenceStore(filesDir)
        setupCrashCapture(filesDir)

        // 热更新：① 尽早加载已安装补丁（晚于第一次业务调用就白打了）
        activePatchVersion = HotUpdate.installPatches(this)
        // ② 创建更新管理器（整包更新 + 远程配置 + 补丁下发）
        hotUpdateSession = HotUpdate.create(this, GisUpdateHost(this), initialPatchVersion = activePatchVersion)
        // ③ 启动后静默检查一次（失败不打扰用户）
        hotUpdateSession.launchCheck()
        // ④ 启动 5 秒后确认补丁可用（自愈机制的另一半，不要在 onCreate 里立刻调）
        Handler(Looper.getMainLooper()).postDelayed({
            runCatching { hotUpdateSession.updateManager.confirmPatch(activePatchVersion) }
        }, 5000)
    }
}
