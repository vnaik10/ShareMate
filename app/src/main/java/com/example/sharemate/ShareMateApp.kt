package com.example.sharemate

import android.app.Application
import com.example.sharemate.ads.AdPreferencesManager
import com.google.android.gms.ads.MobileAds
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class ShareMateApp : Application() {
    override fun onCreate() {
        super.onCreate()

        // Initialize Google AdMob SDK
        MobileAds.initialize(this) {}

        // Record first install time (for 48-hour ad-free grace period)
        AdPreferencesManager.recordFirstInstallIfNeeded(this)
    }
}
