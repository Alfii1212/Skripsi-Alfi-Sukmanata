package com.yuch.aturdana.view

import android.app.NotificationManager
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import com.yuch.aturdana.data.RecurringSchedule
import com.yuch.aturdana.data.ReminderScheduler
import com.yuch.aturdana.data.pref.ReminderModel
import com.yuch.aturdana.databinding.ActivityDetailReminderBinding
import com.yuch.aturdana.ui.MotionActivity
import com.yuch.aturdana.ui.MotionDialogBuilder
import com.yuch.aturdana.view.main.MainActivity
import java.text.SimpleDateFormat
import java.util.*

class DetailReminderActivity : MotionActivity() {
    private lateinit var binding: ActivityDetailReminderBinding
    private lateinit var reminderId: String
    private var reminder: ReminderModel? = null
    private var busy = false
    private val database get() = FirebaseDatabase.getInstance().reference
    private val userId get() = FirebaseAuth.getInstance().currentUser?.uid

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDetailReminderBinding.inflate(layoutInflater)
        setContentView(binding.root)
        reminderId = intent.getStringExtra("reminderId") ?: run { finish(); return }
        binding.btnBack.setOnClickListener { leave() }
        binding.btnEdit.setOnClickListener {
            startActivity(Intent(this, AddReminderActivity::class.java).putExtra("reminderId", reminderId))
        }
        binding.btnHapus.setOnClickListener {
            MotionDialogBuilder(this).setTitle("Hapus pengingat?")
                .setMessage("Jadwal berikutnya akan dihentikan. Transaksi yang sudah dicatat tetap tersimpan.")
                .setPositiveButton("Hapus") { _, _ -> delete() }.setNegativeButton("Batal", null).show()
        }
        binding.btnSelesai.setOnClickListener { confirm() }
        setBusy(true)
    }

    override fun onResume() {
        super.onResume()
        if (::reminderId.isInitialized) load()
    }

    private fun load() {
        setBusy(true)
        database.child("reminders").child(reminderId).get().addOnSuccessListener { snapshot ->
            if (isDestroyed) return@addOnSuccessListener
            if (!snapshot.exists() || snapshot.child("user_id").getValue(String::class.java) != userId) {
                toast("Pengingat tidak ditemukan"); finish(); return@addOnSuccessListener
            }
            reminder = snapshot.getValue(ReminderModel::class.java)
            showDetails()
            setBusy(false)
        }.addOnFailureListener { failed("Gagal memuat pengingat. Buka kembali untuk mencoba lagi.") }
    }

    private fun showDetails() {
        val item = reminder ?: return
        binding.tvDesc.text = item.reminderDesc
        binding.tvJumlah.text = item.reminderAmount?.toDoubleOrNull()?.toCurrencyFormat()
        val repeat = RecurringSchedule.repeatLabels.entries.firstOrNull { it.value == item.repeat }?.key ?: "Sekali saja"
        binding.tvDate.text = "${item.type ?: "Pengeluaran"} • ${item.category_id ?: "Tagihan"}\n$repeat • Jatuh tempo ${item.reminderDate}\n" +
            if (item.status == "selesai") "Sudah dicatat" else "Menunggu konfirmasi pencatatan"
    }

    private fun confirm() {
        if (busy) return
        val item = reminder ?: return
        val next = RecurringSchedule.nextDate(item.reminderDate.orEmpty(), item.repeat,
            item.anchorDay ?: item.reminderDate.orEmpty().take(2).toIntOrNull() ?: 1)
        MotionDialogBuilder(this).setTitle("Catat transaksi ini?")
            .setMessage("${item.type ?: "Pengeluaran"}: ${binding.tvJumlah.text}\n${item.reminderDesc}\nKategori: ${item.category_id ?: "Tagihan"}\nTanggal: ${item.reminderDate}" +
                if (next != null) "\n\nJadwal berikutnya: $next. Setiap periode tetap memerlukan konfirmasi." else "")
            .setPositiveButton("Konfirmasi & catat") { _, _ -> record(item) }
            .setNegativeButton("Batal", null).show()
    }

    private fun record(shown: ReminderModel) {
        if (busy) return
        val uid = userId ?: return
        setBusy(true)
        database.child("reminders").child(reminderId).get().addOnSuccessListener { snapshot ->
            if (isDestroyed) return@addOnSuccessListener
            val current = snapshot.getValue(ReminderModel::class.java)
            if (snapshot.child("user_id").getValue(String::class.java) != uid || current == null || current.status == "selesai") {
                failed("Pengingat sudah selesai atau tidak tersedia."); load(); return@addOnSuccessListener
            }
            if (current != shown) {
                reminder = current; showDetails(); setBusy(false)
                toast("Jadwal telah berubah. Periksa kembali sebelum mengonfirmasi.")
                return@addOnSuccessListener
            }
            val updates = runCatching { RecurringSchedule.confirmationUpdates(reminderId, uid, current,
                SimpleDateFormat("HH:mm", Locale.ROOT).format(Date())) }.getOrElse {
                failed("Data pengingat tidak valid. Edit pengingat terlebih dahulu."); return@addOnSuccessListener
            }
            // One atomic write records this occurrence and advances (or completes) its reminder.
            database.updateChildren(updates).addOnSuccessListener {
                cancelNotification(uid)
                ReminderScheduler.schedule(this)
                if (!isDestroyed) { toast("Transaksi berhasil dicatat"); finish() }
            }.addOnFailureListener { failed("Gagal mencatat transaksi. Coba lagi.") }
        }.addOnFailureListener { failed("Gagal memeriksa jadwal. Coba lagi.") }
    }

    private fun delete() {
        if (busy) return
        val uid = userId ?: return
        setBusy(true)
        database.child("reminders").child(reminderId).runTransaction(object : Transaction.Handler {
            override fun doTransaction(current: MutableData): Transaction.Result {
                if (current.value == null) return Transaction.success(current)
                if (current.child("user_id").getValue(String::class.java) != uid) return Transaction.abort()
                current.value = null
                return Transaction.success(current)
            }
            override fun onComplete(error: DatabaseError?, committed: Boolean, snapshot: DataSnapshot?) {
                if (error != null || !committed) failed("Gagal menghapus pengingat")
                else { cancelNotification(uid); if (!isDestroyed) finish() }
            }
        }, false)
    }

    private fun cancelNotification(uid: String) {
        (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).cancel("reminder:$uid", reminderId.hashCode())
    }

    private fun setBusy(value: Boolean) {
        busy = value
        val pending = reminder?.status != "selesai" && reminder != null
        binding.btnSelesai.isEnabled = !value && pending && RecurringSchedule.isDue(reminder!!, RecurringSchedule.today())
        binding.btnSelesai.text = when {
            !pending -> "Sudah dicatat"
            !RecurringSchedule.isDue(reminder!!, RecurringSchedule.today()) -> "Belum jatuh tempo"
            else -> "Konfirmasi & catat transaksi"
        }
        binding.btnEdit.isEnabled = !value && pending
        binding.btnHapus.isEnabled = !value && reminder != null
    }

    private fun failed(message: String) {
        if (!isDestroyed) { setBusy(false); toast(message) }
    }

    private fun leave() {
        if (isTaskRoot) startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_LONG).show()
}
