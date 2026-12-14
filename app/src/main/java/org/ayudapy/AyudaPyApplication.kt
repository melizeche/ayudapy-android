package org.ayudapy

import android.content.Context
import org.ayudapy.db.AppDatabase
import org.osmdroid.config.Configuration
import java.io.File

class AyudaPyApplication : android.app.Application() {

    companion object {
        private lateinit var context: Context

        fun getApplicationContext(): Context {
            return context
        }
    }

    override fun onCreate() {
        super.onCreate()
        AppDatabase.init(this)
        context = this
        Configuration.getInstance().apply {
            userAgentValue = packageName
            osmdroidBasePath = File(cacheDir, "osmdroid")
            osmdroidTileCache = File(osmdroidBasePath, "tiles")
        }
    }
}
