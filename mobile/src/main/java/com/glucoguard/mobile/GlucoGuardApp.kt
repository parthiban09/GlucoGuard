package com.glucoguard.mobile

import android.app.Application
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.osmdroid.config.Configuration
import java.io.File

class GlucoGuardApp : Application() {

    lateinit var repository: GlucoseRepository
        private set

    override fun onCreate() {
        super.onCreate()
        // Map tiles are cached in the app's private folder, not shared storage.
        Configuration.getInstance().apply {
            userAgentValue = packageName
            osmdroidBasePath = File(cacheDir, "osmdroid")
            osmdroidTileCache = File(cacheDir, "osmdroid/tiles")
        }
        repository = GlucoseRepository(
            context = this,
            scope = CoroutineScope(SupervisorJob() + Dispatchers.Main),
        )
        repository.start()
    }
}
