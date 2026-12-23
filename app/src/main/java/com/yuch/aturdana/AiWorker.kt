package com.yuch.aturdana.worker

import android.app.*
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

class AiWorker(context: Context, params: WorkerParameters) : Worker(context, params) {

    override fun doWork(): Result {

        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return Result.success()

        val db = FirebaseDatabase.getInstance().reference.child("transaction")

        db.orderByChild("user_id").equalTo(userId)
            .addListenerForSingleValueEvent(object : ValueEventListener {

                override fun onDataChange(snapshot: DataSnapshot) {

                    var totalPendapatan = 0f
                    var totalPengeluaran = 0f

                    for (data in snapshot.children) {
                        val amount = data.child("amount").value.toString().toFloatOrNull() ?: 0f
                        val type = data.child("type").value.toString()

                        if (type == "Pendapatan") totalPendapatan += amount
                        if (type == "Pengeluaran") totalPengeluaran += amount
                    }

                    val rasio =
                        if (totalPendapatan > 0) totalPengeluaran / totalPendapatan else 1f

                    if (rasio >= 1) {
                        showNotif("🚨 Keuangan Bahaya", "Pengeluaran melebihi pendapatan!")
                    } else if (rasio >= 0.8) {
                        showNotif("⚠️ Peringatan", "Pengeluaran hampir melewati batas aman")
                    }
                }

                override fun onCancelled(error: DatabaseError) {}
            })

        return Result.success()
    }

    private fun showNotif(title: String, message: String) {

        val channelId = "ai_finance"

        val manager =
            applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "AI Finance",
                NotificationManager.IMPORTANCE_HIGH
            )
            manager.createNotificationChannel(channel)
        }

        val notif = NotificationCompat.Builder(applicationContext, channelId)
            .setContentTitle(title)
            .setContentText(message)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .build()

        manager.notify(1, notif)
    }
}