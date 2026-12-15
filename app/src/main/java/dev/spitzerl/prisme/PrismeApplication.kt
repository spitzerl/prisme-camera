package dev.spitzerl.prisme

import android.app.Application
import dev.spitzerl.prisme.core.AppContainer

class PrismeApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}
