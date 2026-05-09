package cyou.lucky.routinify.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import cyou.lucky.routinify.MainActivity
import cyou.lucky.routinify.R
import cyou.lucky.routinify.data.RoutinifyRepository
import cyou.lucky.routinify.domain.ItemStatus
import cyou.lucky.routinify.domain.NotificationPolicy
import cyou.lucky.routinify.domain.RoutineOccurrence
import cyou.lucky.routinify.domain.RoutinifyEngine
import cyou.lucky.routinify.domain.TaskDefinition
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

object RoutinifyNotificationScheduler {
    private const val CHANNEL_ID = "routinify_reminders"
    private const val EXTRA_TITLE = "title"
    private const val EXTRA_BODY = "body"
    private const val EXTRA_NOTIFICATION_ID = "notification_id"

    fun scheduleTask(context: Context, task: TaskDefinition) {
        if (task.status != ItemStatus.PENDING) return
        schedule(
            context = context,
            stableId = task.id,
            title = task.name,
            body = context.getString(
                R.string.notification_task_scheduled_body,
                RoutinifyEngine.formatDateTime(task.scheduledAtEpochMillis),
            ),
            scheduledAtEpochMillis = task.scheduledAtEpochMillis,
            policy = task.notificationPolicy,
        )
    }

    fun scheduleOccurrence(
        context: Context,
        occurrence: RoutineOccurrence,
        routineName: String,
        policy: NotificationPolicy
    ) {
        if (occurrence.status != ItemStatus.PENDING) return
        schedule(
            context = context,
            stableId = occurrence.id,
            title = routineName,
            body = context.getString(
                R.string.notification_occurrence_scheduled_body,
                RoutinifyEngine.formatDateTime(occurrence.scheduledAtEpochMillis),
            ),
            scheduledAtEpochMillis = occurrence.scheduledAtEpochMillis,
            policy = policy,
        )
    }

    fun rescheduleAll(context: Context) {
        val database = runBlocking { RoutinifyRepository(context).load() }
        database.tasks.forEach { scheduleTask(context, it) }
        database.occurrences.forEach { occurrence ->
            val routine =
                database.routines.firstOrNull { it.id == occurrence.routineId } ?: return@forEach
            scheduleOccurrence(context, occurrence, routine.name, routine.notificationPolicy)
        }
    }

    private fun schedule(
        context: Context,
        stableId: String,
        title: String,
        body: String,
        scheduledAtEpochMillis: Long,
        policy: NotificationPolicy,
    ) {
        if (!policy.enabled || RoutinifyEngine.isQuietNow(policy)) return
        val triggerAt =
            scheduledAtEpochMillis - policy.remindBeforeMinutes.coerceAtLeast(0L) * 60_000L
        if (triggerAt <= System.currentTimeMillis()) return
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_BODY, body)
            putExtra(EXTRA_NOTIFICATION_ID, stableId.hashCode())
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            stableId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        alarmManager.setWindow(
            AlarmManager.RTC_WAKEUP,
            triggerAt,
            10 * 60 * 1000L,
            pendingIntent,
        )
    }

    fun showNotification(context: Context, title: String, body: String, notificationId: Int) {
        createChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val launchIntent = Intent(context, MainActivity::class.java)
        val contentIntent = PendingIntent.getActivity(
            context,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_home)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        NotificationManagerCompat.from(context).notify(notificationId, notification)
    }

    private fun createChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_channel_reminders),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = context.getString(R.string.notification_channel_reminders_desc)
        }
        manager.createNotificationChannel(channel)
    }

    class ReminderReceiver : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            showNotification(
                context = context,
                title = intent.getStringExtra(EXTRA_TITLE).orEmpty()
                    .ifBlank { context.getString(R.string.app_name) },
                body = intent.getStringExtra(EXTRA_BODY).orEmpty(),
                notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 1001),
            )
        }
    }

    class BootReceiver : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_BOOT_COMPLETED || intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    runCatching { rescheduleAll(context) }
                    pendingResult.finish()
                }
            }
        }
    }
}
