package com.example.data.repository

import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

object FirebaseConfig {
    @Volatile
    private var isInitialized = false
    private var appContext: Context? = null

    fun initialize(context: Context) {
        if (!isInitialized) {
            synchronized(this) {
                if (!isInitialized) {
                    appContext = context.applicationContext
                    try {
                        val ctx = appContext!!
                        if (FirebaseApp.getApps(ctx).isEmpty()) {
                            FirebaseApp.initializeApp(ctx)
                        }
                    } catch (e: Exception) {
                        Log.w("FirebaseConfig", "FirebaseApp initialization error: ${e.message}")
                    }
                    isInitialized = true
                }
            }
        }
    }

    val app: FirebaseApp?
        get() {
            return try {
                val ctx = appContext
                if (ctx != null && FirebaseApp.getApps(ctx).isNotEmpty()) {
                    FirebaseApp.getInstance()
                } else if (FirebaseApp.getApps(ctx ?: return null).isNotEmpty()) {
                    FirebaseApp.getInstance()
                } else {
                    null
                }
            } catch (e: Exception) {
                null
            }
        }

    val auth: FirebaseAuth?
        get() {
            return try {
                val a = app
                if (a != null) FirebaseAuth.getInstance(a) else FirebaseAuth.getInstance()
            } catch (e: Exception) {
                Log.w("FirebaseConfig", "FirebaseAuth is unavailable: ${e.message}")
                null
            }
        }

    val db: FirebaseFirestore?
        get() {
            return try {
                val a = app
                if (a != null) FirebaseFirestore.getInstance(a) else FirebaseFirestore.getInstance()
            } catch (e: Exception) {
                Log.w("FirebaseConfig", "FirebaseFirestore is unavailable: ${e.message}")
                null
            }
        }
}
