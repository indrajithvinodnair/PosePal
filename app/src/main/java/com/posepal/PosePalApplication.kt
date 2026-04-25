package com.posepal

import android.app.Application

/**
 * Application class for PosePal.
 * Currently lightweight — future phases may add global singletons
 * (e.g. MediaPipe initialisation, encouragement engine warmup).
 */
class PosePalApplication : Application() {
    override fun onCreate() {
        super.onCreate()
    }
}
