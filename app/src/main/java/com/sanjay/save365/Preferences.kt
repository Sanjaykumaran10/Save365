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
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.time.Duration
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

class AppPreferences(context: Context) {
    private val prefs=context.getSharedPreferences("save365-ui",Context.MODE_PRIVATE)
    var darkTheme: Boolean
        get()=prefs.getBoolean("darkTheme",false)
        set(value){prefs.edit().putBoolean("darkTheme",value).apply()}
    var allowScreenCapture:Boolean
        get()=prefs.getBoolean("allowScreenCapture",false)
        set(value){prefs.edit().putBoolean("allowScreenCapture",value).apply()}
    var reminderEnabled:Boolean
        get()=prefs.getBoolean("reminderEnabled",false)
        set(value){prefs.edit().putBoolean("reminderEnabled",value).apply()}
    val reminderHour:Int get()=prefs.getInt("reminderHour",20)
    val reminderMinute:Int get()=prefs.getInt("reminderMinute",0)
    fun setTime(h:Int,m:Int){require(h in 0..23 && m in 0..59);prefs.edit().putInt("reminderHour",h).putInt("reminderMinute",m).apply()}
}
object ReminderSchedule {
    private const val workName="save365.daily-reminder"
    fun canNotify(context:Context):Boolean =
        (Build.VERSION.SDK_INT<33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED) &&
            NotificationManagerCompat.from(context).areNotificationsEnabled()

    fun schedule(context:Context) {
        val p=AppPreferences(context)
        val work=WorkManager.getInstance(context)
        if(!p.reminderEnabled) { work.cancelUniqueWork(workName);return }
        val now=ZonedDateTime.now()
        var next=now.withHour(p.reminderHour).withMinute(p.reminderMinute).withSecond(0).withNano(0)
        if(!next.isAfter(now))next=next.plusDays(1)
        val delay=Duration.between(now,next).toMillis().coerceAtLeast(0)
        val request=PeriodicWorkRequestBuilder<ReminderWorker>(24,TimeUnit.HOURS)
            .setInitialDelay(delay,TimeUnit.MILLISECONDS).build()
        work.enqueueUniquePeriodicWork(workName,ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE,request)
    }
}
class ReminderWorker(context:Context,parameters:WorkerParameters):Worker(context,parameters) {
    override fun doWork():Result {
        if(!AppPreferences(applicationContext).reminderEnabled || !ReminderSchedule.canNotify(applicationContext))return Result.success()
        val manager=applicationContext.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel("save365_reminder","Savings reminders",NotificationManager.IMPORTANCE_DEFAULT))
        val open=PendingIntent.getActivity(applicationContext,101,Intent(applicationContext,MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification=NotificationCompat.Builder(applicationContext,"save365_reminder")
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Time to save")
            .setContentText("Open Save365 and roll your next amount.")
            .setContentIntent(open).setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .build()
        return try {
            manager.notify(101,notification); Result.success()
        }catch(_:SecurityException){Result.success()}
    }
}
