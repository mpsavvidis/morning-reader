package gr.morningreader

import android.app.Application
import gr.morningreader.data.Repository
import gr.morningreader.work.Scheduler

class App : Application() {
    val repository by lazy { Repository(this) }

    override fun onCreate() {
        super.onCreate()
        Scheduler.scheduleNext(this)
    }
}
