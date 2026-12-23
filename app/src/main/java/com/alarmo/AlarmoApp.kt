package com.alarmo

import android.app.Application
import com.alarmo.alarm.AlarmScheduler
import com.alarmo.alarm.Notifications
import com.alarmo.data.AlarmRepository
import com.alarmo.data.AppSettings

class AlarmoApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AlarmRepository.init(this)
        AppSettings.init(this)
        Notifications.createChannels(this)
        AlarmScheduler.rescheduleAll(this)
    }
}
