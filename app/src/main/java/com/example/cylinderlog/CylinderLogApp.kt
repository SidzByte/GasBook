package com.example.cylinderlog

import android.app.Application
import com.example.cylinderlog.utils.AnalyticsHelper
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.ktx.auth
import com.google.firebase.ktx.Firebase

class CylinderLogApp : Application() {

    private val authStateListener = FirebaseAuth.AuthStateListener { auth ->
        AnalyticsHelper.setUserId(auth.currentUser?.uid)
    }

    override fun onCreate() {
        super.onCreate()
        Firebase.auth.addAuthStateListener(authStateListener)
        AnalyticsHelper.setUserId(Firebase.auth.currentUser?.uid)
        AnalyticsHelper.logScreenView("CylinderLogAppStartup")
    }
}
