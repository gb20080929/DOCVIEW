package com.example

import android.app.Application
import com.example.data.local.DocVaultDatabase
import com.example.data.repository.PreferencesRepository
import com.example.data.repository.RecentDocsRepository
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import java.io.File

class DocVaultApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        PDFBoxResourceLoader.init(applicationContext)
        container = AppContainer(this)
        container.clearTempCache()
    }
}

class AppContainer(private val app: Application) {
    private val database by lazy { DocVaultDatabase.getInstance(app) }
    val recentDocsRepository by lazy { RecentDocsRepository(database.recentDocumentDao()) }
    val preferencesRepository by lazy { PreferencesRepository(app) }
    val tempCacheDir: File
        get() = File(app.cacheDir, "docvault_temp").apply { if (!exists()) mkdirs() }

    fun clearTempCache(): Long {
        val dir = tempCacheDir
        var freed = 0L
        dir.listFiles()?.forEach { file ->
            freed += file.length()
            file.deleteRecursively()
        }
        return freed
    }
}
