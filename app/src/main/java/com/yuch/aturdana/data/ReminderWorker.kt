package com.yuch.aturdana.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.google.android.gms.tasks.Tasks
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.yuch.aturdana.R
import com.yuch.aturdana.data.pref.ReminderModel
import com.yuch.aturdana.view.DetailReminderActivity
import java.util.concurrent.TimeUnit

class ReminderWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        val enabled = applicationContext.getSharedPreferences("MyPrefs", Context.MODE_PRIVATE)
            .getBoolean("notification_preference", true)
        val tag = "reminder:$uid"
        manager.activeNotifications.filter { it.tag?.startsWith("reminder:") == true && (it.tag != tag || !enabled) }
            .forEach { manager.cancel(it.tag, it.id) }
        if (uid == null || !enabled || !manager.areNotificationsEnabled()) return Result.success()
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(applicationContext,
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return Result.success()
        return try {
            val snapshot = Tasks.await(FirebaseDatabase.getInstance().reference.child("reminders")
                .orderByChild("user_id").equalTo(uid).get(), 20, TimeUnit.SECONDS)
            if (FirebaseAuth.getInstance().currentUser?.uid != uid || isStopped) return Result.success()
            if (Build.VERSION.SDK_INT >= 26) manager.createNotificationChannel(NotificationChannel(
                "PAYMENT_REMINDERS", "Tagihan dan pemasukan rutin", NotificationManager.IMPORTANCE_HIGH))
            val today = RecurringSchedule.today()
            val due = snapshot.children.mapNotNull { data ->
                val reminder = data.getValue(ReminderModel::class.java) ?: return@mapNotNull null
                data.key?.let { it to reminder }
            }.filter { RecurringSchedule.isDue(it.second, today) }
            val activeIds = due.map { it.first.hashCode() }.toSet()
            manager.activeNotifications.filter { it.tag == tag && it.id !in activeIds }.forEach { manager.cancel(tag, it.id) }
            val sent = applicationContext.getSharedPreferences("reminder_notifications", Context.MODE_PRIVATE)
            due.forEach { (id, reminder) ->
                val occurrence = "$uid:$id:${reminder.reminderDate}"
                if (sent.getString(occurrence, null) != today) {
                    val intent = Intent(applicationContext, DetailReminderActivity::class.java)
                        .setData(Uri.parse("aturdana://reminder/$uid/$id")).putExtra("reminderId", id)
                    val pendingIntent = PendingIntent.getActivity(applicationContext, id.hashCode(), intent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                    val income = reminder.type == "Pendapatan"
                    val notification = NotificationCompat.Builder(applicationContext, "PAYMENT_REMINDERS")
                        .setSmallIcon(R.drawable.baseline_notifications_24)
                        .setContentTitle(if (income) "Pengingat pemasukan rutin" else "Pengingat pembayaran")
                        .setContentText("${reminder.reminderDesc} • ${reminder.reminderDate}. Ketuk untuk konfirmasi pencatatan.")
                        .setContentIntent(pendingIntent).setAutoCancel(true).setOnlyAlertOnce(true)
                        .setPriority(NotificationCompat.PRIORITY_HIGH).build()
                    manager.notify(tag, id.hashCode(), notification)
                    sent.edit().putString(occurrence, today).apply()
                }
            }
            Result.success()
        } catch (exception: Exception) {
            Result.retry()
        }
    }
}
