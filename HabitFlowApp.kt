// app/src/main/java/com/habitflow/app/HabitFlowApp.kt
package com.habitflow.app

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.habitflow.app.worker.DailyReminderWorker
import com.habitflow.app.worker.MissedHabitAlertWorker
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class HabitFlowApp : Application(), Configuration.Provider {

    @Inject lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .setMinimumLoggingLevel(android.util.Log.INFO)
            .build()

    override fun onCreate() {
        super.onCreate()
        DailyReminderWorker.schedule(this, hourOfDay = 8, minute = 0)
        MissedHabitAlertWorker.schedule(this)
    }
}
