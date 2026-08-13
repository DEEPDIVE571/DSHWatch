package com.dshwatch.app

import android.app.Application
import com.dshwatch.app.data.MonitorRepository

class DshApp : Application() {
    override fun onCreate() {
        super.onCreate()
        MonitorRepository.init(this)
    }
}
