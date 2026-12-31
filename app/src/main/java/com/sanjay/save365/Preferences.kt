package com.sanjay.save365

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.workDataOf
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.time.Duration
import java.time.ZonedDateTime
import java.time.DayOfWeek
import java.time.LocalTime
import java.util.concurrent.TimeUnit

class AppPreferences(context: Context) {
    private val prefs=context.getSharedPreferences("save365-ui",Context.MODE_PRIVATE)
    var lastVerifiedExport:Long
        get()=prefs.getLong("lastVerifiedExport",0L)
        set(value){prefs.edit().putLong("lastVerifiedExport",value).apply()}
    var darkTheme: Boolean
        get()=prefs.getBoolean("darkTheme",false)
        set(value){prefs.edit().putBoolean("darkTheme",value).apply()}
    var allowScreenCapture:Boolean
        get()=prefs.getBoolean("allowScreenCapture",false)
        set(value){prefs.edit().putBoolean("allowScreenCapture",value).apply()}
    var notificationPermissionRequested:Boolean
        get()=prefs.getBoolean("notificationPermissionRequested",false)
        set(value){prefs.edit().putBoolean("notificationPermissionRequested",value).apply()}
    var reminderEnabled:Boolean
        get()=prefs.getBoolean("reminderEnabled",false)
        set(value){prefs.edit().putBoolean("reminderEnabled",value).apply()}
    val reminderHour:Int get()=prefs.getInt("reminderHour",20)
    val reminderMinute:Int get()=prefs.getInt("reminderMinute",0)
    var weeklyReminderEnabled:Boolean
        get()=prefs.getBoolean("weeklyReminderEnabled",false)
        set(value){prefs.edit().putBoolean("weeklyReminderEnabled",value).apply()}
    val weeklyReminderHour:Int get()=prefs.getInt("weeklyReminderHour",20)
    val weeklyReminderMinute:Int get()=prefs.getInt("weeklyReminderMinute",0)
    val weeklyReminderDay:DayOfWeek get()=DayOfWeek.of(prefs.getInt("weeklyReminderDay",7).coerceIn(1,7))
    fun setWeeklyDay(day:DayOfWeek){prefs.edit().putInt("weeklyReminderDay",day.value).apply()}
    fun setWeeklyTime(h:Int,m:Int){require(h in 0..23 && m in 0..59);prefs.edit().putInt("weeklyReminderHour",h).putInt("weeklyReminderMinute",m).apply()}
    fun setTime(h:Int,m:Int){require(h in 0..23 && m in 0..59);prefs.edit().putInt("reminderHour",h).putInt("reminderMinute",m).apply()}
}
object ReminderSchedule {
    private const val workName="save365.daily-reminder"
    fun canNotify(context:Context):Boolean =
        (Build.VERSION.SDK_INT<33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED) &&
            NotificationManagerCompat.from(context).areNotificationsEnabled()

    private const val weeklyWorkName="save365.weekly-reminder"
    const val MODE_KEY="reminder_mode"

    fun schedule(context:Context, mode:ChallengeMode=ChallengeMode.DAILY) {
        val p=AppPreferences(context)
        val work=WorkManager.getInstance(context)
        val weekly=mode==ChallengeMode.WEEKLY
        val name=if(weekly)weeklyWorkName else workName
        if(!(if(weekly)p.weeklyReminderEnabled else p.reminderEnabled)) { work.cancelUniqueWork(name);return }
        val now=ZonedDateTime.now()
        val time=if(weekly)LocalTime.of(p.weeklyReminderHour,p.weeklyReminderMinute) else LocalTime.of(p.reminderHour,p.reminderMinute)
        val next=nextReminder(now,time,if(weekly)p.weeklyReminderDay else null)
        val delay=Duration.between(now,next).toMillis().coerceAtLeast(0)
        val request=PeriodicWorkRequestBuilder<ReminderWorker>(if(weekly)7L else 1L,TimeUnit.DAYS)
            .setInputData(workDataOf(MODE_KEY to mode.name))
            .setInitialDelay(delay,TimeUnit.MILLISECONDS).build()
        work.enqueueUniquePeriodicWork(name,ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE,request)
    }
}

class ReminderWorker(context:Context,parameters:WorkerParameters):Worker(context,parameters) {
    override fun doWork():Result {
        val p=AppPreferences(applicationContext)
        val weekly=inputData.getString(ReminderSchedule.MODE_KEY)==ChallengeMode.WEEKLY.name
        if(!(if(weekly)p.weeklyReminderEnabled else p.reminderEnabled) || !ReminderSchedule.canNotify(applicationContext))return Result.success()
        val manager=applicationContext.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel("save365_reminder","Savings reminders",NotificationManager.IMPORTANCE_DEFAULT))
        val notificationId=if(weekly)102 else 101
        val open=PendingIntent.getActivity(applicationContext,notificationId,Intent(applicationContext,MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification=NotificationCompat.Builder(applicationContext,"save365_reminder")
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(if(weekly)"Time for your weekly savings" else "Time to save")
            .setContentText(if(weekly)"Open Save365 and choose your next weekly amount." else "Open Save365 and roll your next amount.")
            .setContentIntent(open).setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .build()
        return try {
            manager.notify(notificationId,notification); Result.success()
        }catch(_:SecurityException){Result.success()}
    }
}

