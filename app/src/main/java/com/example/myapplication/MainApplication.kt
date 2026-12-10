package com.example.myapplication

import android.app.Application

class MainApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}
