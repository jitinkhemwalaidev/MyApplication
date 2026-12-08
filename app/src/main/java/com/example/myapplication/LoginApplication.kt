package com.example.myapplication

import android.app.Application
import com.example.myapplication.di.AppContainer

class LoginApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}
