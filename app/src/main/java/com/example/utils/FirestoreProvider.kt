package com.example.utils

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore

object FirestoreProvider {
    const val DATABASE_ID = "ai-studio-android-devbhash-c2b59e88-80f5-4209-81ce-859c3cb917d9"

    fun get(context: Context? = null): FirebaseFirestore {
        val appCtx = context?.applicationContext ?: context
        val app = if (appCtx != null && FirebaseApp.getApps(appCtx).isEmpty()) {
            FirebaseApp.initializeApp(appCtx) ?: FirebaseApp.getInstance()
        } else {
            FirebaseApp.getInstance()
        }
        return FirebaseFirestore.getInstance(app, DATABASE_ID)
    }
}
