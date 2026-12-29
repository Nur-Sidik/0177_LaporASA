package com.example.laporasa

import android.app.Application
import com.example.laporasa.repositori.ContainerApp
import com.example.laporasa.repositori.ContainerAppDefault

class LaporAsaApp : Application() {
    lateinit var container: ContainerApp

    override fun onCreate() {
        super.onCreate()
        container = ContainerAppDefault(this)
    }
}
