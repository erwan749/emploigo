package com.example.emploigo

import android.app.Application

class EmploiGoApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppGraph.init(this)
    }
}
