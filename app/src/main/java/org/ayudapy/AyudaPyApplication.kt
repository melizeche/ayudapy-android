package org.ayudapy

import org.ayudapy.db.AppDatabase

class AyudaPyApplication : android.app.Application() {

    override fun onCreate() {
        super.onCreate()
        AppDatabase.init(this)
    }
}