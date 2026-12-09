package com.merchantspeaker.universal

import android.app.Application
import com.merchantspeaker.universal.audio.SpeechEngine
import com.merchantspeaker.universal.data.LogLevel
import com.merchantspeaker.universal.data.ServiceHealthMonitor
import com.merchantspeaker.universal.data.SettingsRepository
import com.merchantspeaker.universal.data.TransactionRepository
import com.merchantspeaker.universal.service.UniversalNotificationListener
import com.merchantspeaker.universal.service.WatchdogWorker

class SoundboxApp : Application() {
    override fun onCreate() {
        super.onCreate()
        SettingsRepository.init(this)
        TransactionRepository.init(this)
        SpeechEngine.init(this)
        UniversalNotificationListener.initDeduplication()
        WatchdogWorker.schedule(this)
        ServiceHealthMonitor.log(LogLevel.INFO, "SoundboxApp", "Merchant Speaker Universal siap.")
    }
}
