package com.example.utils

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore

object FirestoreProvider {
    const val DATABASE_ID = "ai-studio-android-devbhash-c2b59e88-80f5-4209-81ce-859c3cb917d9"

    @Volatile
    private var instance: FirebaseFirestore? = null

    fun get(context: Context? = null): FirebaseFirestore {
        instance?.let { return it }
        return synchronized(this) {
            instance ?: run {
                val app = if (context != null && FirebaseApp.getApps(context.applicationContext ?: context).isEmpty()) {
                    FirebaseApp.initializeApp(context.applicationContext ?: context) ?: FirebaseApp.getInstance()
                } else {
                    FirebaseApp.getInstance()
                }
                FirebaseFirestore.getInstance(app, DATABASE_ID).also { instance = it }
            }
        }
    }
}
