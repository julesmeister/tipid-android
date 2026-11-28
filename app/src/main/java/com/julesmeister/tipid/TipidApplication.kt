package com.julesmeister.tipid
import com.julesmeister.tipid.feature.profile.TipidPreferencesStore
import com.julesmeister.tipid.feature.notifications.TipidReminderScheduler

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class TipidApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        TipidReminderScheduler.sync(this, TipidPreferencesStore.load(this))
    }
}