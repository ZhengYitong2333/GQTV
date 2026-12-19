package com.lizongying.mytv

import androidx.multidex.MultiDexApplication

class MyTVApplication : MultiDexApplication() {
    override fun onCreate() {
        super.onCreate()
        SourceCatalog.load(this)
        UpdateManager.scheduleChecks(this)
    }
}
