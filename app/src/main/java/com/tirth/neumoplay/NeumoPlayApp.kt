package com.tirth.neumoplay

import android.app.Application
import com.tirth.neumoplay.data.RecentFilesRepository
import com.tirth.neumoplay.data.SettingsRepository
import java.io.File

class NeumoPlayApp : Application() {

    lateinit var settingsRepository: SettingsRepository
        private set

    lateinit var recentFilesRepository: RecentFilesRepository
        private set

    override fun onCreate() {
        super.onCreate()
        settingsRepository = SettingsRepository(this)
        recentFilesRepository = RecentFilesRepository(this)
        cleanupOldLottieCache()
    }

    fun lottieCacheRoot(): File {
        return File(cacheDir, "lottie_work").apply { mkdirs() }
    }

    fun clearLottieCache(): Long {
        val root = lottieCacheRoot()
        var freed = 0L
        root.walkBottomUp().forEach { f ->
            if (f != root) {
                if (f.isFile) freed += f.length()
                f.delete()
            }
        }
        return freed
    }

    private fun cleanupOldLottieCache() {
        val root = File(cacheDir, "lottie_work")
        if (!root.exists()) return
        val cutoff = System.currentTimeMillis() - 24L * 60L * 60L * 1000L
        root.listFiles()?.forEach { child ->
            if (child.lastModified() < cutoff) {
                child.deleteRecursively()
            }
        }
    }
}
