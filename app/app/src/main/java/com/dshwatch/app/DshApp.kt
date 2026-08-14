package com.dshwatch.app

import android.app.Application
import com.dshwatch.app.data.MonitorRepository
import com.dshwatch.app.data.Prefs

class DshApp : Application() {
    override fun onCreate() {
        super.onCreate()
        MonitorRepository.init(this)
        L10n.setLanguage(Prefs(this).lang)
    }
}
