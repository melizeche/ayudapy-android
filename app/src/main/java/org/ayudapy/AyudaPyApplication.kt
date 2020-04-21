package org.ayudapy

class AyudaPyApplication : android.app.Application() {

    override fun onCreate() {
        super.onCreate()
        AppDatabase.init(this)
    }
}