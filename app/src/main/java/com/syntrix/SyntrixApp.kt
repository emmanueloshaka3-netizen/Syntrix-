package com.syntrix

import android.app.Application
import android.content.Context
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import com.syntrix.core.CrashReporter
import com.syntrix.data.ProjectRepository
import com.syntrix.data.SettingsStore
import com.syntrix.data.SyntrixDatabase

/** Hand-rolled dependency container; small enough that a DI framework is not needed yet. */
class AppContainer(context: Context) {
    private val database by lazy { SyntrixDatabase.create(context) }
    val projectRepository by lazy { ProjectRepository(database.projectDao()) }
    val settingsStore by lazy { SettingsStore(context.applicationContext) }
}

class SyntrixApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        CrashReporter.install(this)
        container = AppContainer(this)
    }
}

fun CreationExtras.syntrixContainer(): AppContainer =
    (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as SyntrixApp).container
