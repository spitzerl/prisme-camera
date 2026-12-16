package dev.spitzerl.prisme

import android.app.Application
import dev.spitzerl.prisme.camera.CameraBinder
import dev.spitzerl.prisme.core.AppContainer

class PrismeApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }

    override fun onCreate() {
        super.onCreate()
        CameraBinder.warmUp(this)
    }
}
