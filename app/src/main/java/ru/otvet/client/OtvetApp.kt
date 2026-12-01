package ru.otvet.client

import android.app.Application
import ru.otvet.client.data.network.SessionManager

class OtvetApp : Application() {
    override fun onCreate() {
        super.onCreate()
        SessionManager.init(this)
    }
}
