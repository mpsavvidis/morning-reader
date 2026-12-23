package gr.morningreader.work

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import gr.morningreader.App
import java.time.Instant
import java.util.concurrent.TimeUnit

/**
 * AlarmManager για την ώρα, WorkManager για τη λήψη (περιμένει δίκτυο, ξαναδοκιμάζει).
 * Χρησιμοποιείται inexact alarm: δεν χρειάζεται ειδική άδεια, αλλά το Android
 * μπορεί να το καθυστερήσει λίγο όταν η συσκευή είναι σε βαθύ ύπνο.
 */
object Scheduler {
    fun scheduleNext(context: Context) {
        val pending = PendingIntent.getBroadcast(
            context, 0, Intent(context, AlarmReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        context.getSystemService(AlarmManager::class.java).setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP, Schedule.next(Instant.now()).toEpochMilli(), pending,
        )
    }

    fun enqueueRefresh(context: Context) {
        val request = OneTimeWorkRequestBuilder<RefreshWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1, TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork("refresh", ExistingWorkPolicy.REPLACE, request)
    }
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Scheduler.enqueueRefresh(context)
        Scheduler.scheduleNext(context)
    }
}

/** Τα alarms χάνονται σε επανεκκίνηση, αναβάθμιση ή αλλαγή ώρας. */
class RescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = Scheduler.scheduleNext(context)
}

class RefreshWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val repository = (applicationContext as App).repository
        return when {
            repository.refresh().isSuccess -> Result.success()
            runAttemptCount < 4 -> Result.retry()
            else -> Result.failure()
        }
    }
}
