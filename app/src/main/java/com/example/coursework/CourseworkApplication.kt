package com.example.coursework

import android.app.Application
import org.maplibre.android.MapLibre

class CourseworkApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        MapLibre.getInstance(this)
    }
}
