package com.pacelog.fitness

import android.app.Application
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import dagger.hilt.android.HiltAndroidApp

/**
 * Application entry point for StridePulse v6.00.
 * Initializes Hilt DI and programmatically configures FirebaseApp (project high-purpose-4lhpf)
 * so APK builds succeed and launch safely even without a bundled google-services.json file.
 */
@HiltAndroidApp
class StridePulseApp : Application() {
    override fun onCreate() {
        super.onCreate()
        initFirebaseSafely()
    }

    private fun initFirebaseSafely() {
        runCatching {
            if (FirebaseApp.getApps(this).isEmpty()) {
                val options = FirebaseOptions.Builder()
                    .setProjectId(FIREBASE_PROJECT_ID)
                    .setApplicationId(FIREBASE_APP_ID)
                    .setApiKey(FIREBASE_API_KEY)
                    .setStorageBucket(FIREBASE_STORAGE_BUCKET)
                    .setGcmSenderId(FIREBASE_SENDER_ID)
                    .build()
                FirebaseApp.initializeApp(this, options)
            }
        }
        runCatching {
            FirebaseCrashlytics.getInstance().setCrashlyticsCollectionEnabled(true)
        }
        runCatching {
            FirebaseRemoteConfig.getInstance()
        }
    }

    companion object {
        const val FIREBASE_PROJECT_ID = "high-purpose-4lhpf"
        const val FIREBASE_APP_ID = "1:933471661610:web:94f70062b53da4f4829d53"
        const val FIREBASE_API_KEY = "AIzaSyDvqiW-XPW7wfO_Ht5hioq7IriL5eZ6iuI"
        const val FIREBASE_STORAGE_BUCKET = "high-purpose-4lhpf.firebasestorage.app"
        const val FIREBASE_SENDER_ID = "933471661610"
        const val FIRESTORE_DATABASE_ID = "ai-studio-zenfittracker-7654ac93-88c0-4bdb-a1b9-ab6a2d557d41"
        const val GOOGLE_WEB_CLIENT_ID =
            "933471661610-46qgndfp85lbpagd30p8j3bleuj8rt6m.apps.googleusercontent.com"
    }
}
