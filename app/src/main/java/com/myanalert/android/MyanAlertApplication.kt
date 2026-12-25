package com.myanalert.android

import android.app.Application
import com.myanalert.android.di.MyanAlertContainer
import com.myanalert.android.locale.AppPreferences
import com.myanalert.android.notifications.NotificationChannelManager

class MyanAlertApplication : Application() {

    lateinit var container: MyanAlertContainer
        private set

    override fun onCreate() {
        super.onCreate()
        AppPreferences(this).ensureDefaultLocaleApplied()
        NotificationChannelManager.ensureChannelsCreated(this)
        container = MyanAlertContainer(this)
    }
}
