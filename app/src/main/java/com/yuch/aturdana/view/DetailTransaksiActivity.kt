package com.yuch.aturdana.view

import com.yuch.aturdana.ui.MotionDialogBuilder
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import com.yuch.aturdana.ui.MotionActivity
import androidx.core.content.ContextCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.yuch.aturdana.R
import com.yuch.aturdana.data.pref.BudgetStatusModel
import com.yuch.aturdana.data.pref.TransactionModel
import com.yuch.aturdana.databinding.ActivityDetailTransaksiBinding

class DetailTransaksiActivity : MotionActivity() {
    private lateinit var binding: ActivityDetailTransaksiBinding
    private lateinit var transactionId: String

    private lateinit var auth: FirebaseAuth
    private lateinit var database: DatabaseReference
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDetailTransaksiBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener {
            finish()
        }

        transactionId = intent.getStringExtra("key") ?: return

        auth = FirebaseAuth.getInstance()
        database = FirebaseDatabase.getInstance().reference

        binding.btnEdit.setOnClickListener {
            startActivity(Intent(this, AddActivity::class.java).putExtra("EDIT_TRANSACTION_ID", transactionId))
        }
        binding.btnHapus.setOnClickListener {
            showDeleteConfirmationDialog()
        }
    }
    override fun onResume() {
        super.onResume()
        if (::transactionId.isInitialized) fetchTransactionDetails(transactionId)
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
    private fun showDeleteConfirmationDialog() {
        // Menampilkan dialog konfirmasi penghapusan
        MotionDialogBuilder(this)
            .setTitle("Konfirmasi Penghapusan")
            .setMessage("Apakah Anda yakin ingin menghapus transaksi ini?")
            .setPositiveButton("Ya") { dialog, _ ->
                deleteTransaction()
                dialog.dismiss()
            }
            .setNegativeButton("Tidak") { dialog, _ ->
                dialog.dismiss()
            }
            .create()
            .show()
    }

    private fun deleteTransaction() {
        database.child("transaction").child(transactionId).removeValue()
            .addOnSuccessListener {
                Toast.makeText(this, "Berhasil menghapus transaksi", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener {
                Toast.makeText(this, "Gagal menghapus transaksi", Toast.LENGTH_SHORT).show()
            }
    }

    private fun fetchTransactionDetails(transactionId: String) {
        database.child("transaction").child(transactionId).addListenerForSingleValueEvent( object :
            ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (isDestroyed) return
                    if (!snapshot.exists() || snapshot.child("user_id").getValue(String::class.java) != auth.currentUser?.uid) {
                        Toast.makeText(this@DetailTransaksiActivity, "Transaksi tidak ditemukan", Toast.LENGTH_SHORT).show()
                        finish()
                        return
                    }
                    val transaction = snapshot.getValue(TransactionModel::class.java)
                    transaction?.let {
                        binding.apply {
                            tvTanggal.text = it.date
                            tvWaktu.text = it.time
                            tvCatatan.text = it.description
                            tvJumlah.text = it.amount?.toDoubleOrNull()?.toCurrencyFormat()
                            tvType.text = it.type
                            tvKategori.text = it.category_id
                        }

                        if (it.type == "Pendapatan") {
                            binding.tvJumlah.setTextColor(ContextCompat.getColor(this@DetailTransaksiActivity, R.color.green))
                            binding.tvType.setTextColor(ContextCompat.getColor(this@DetailTransaksiActivity, R.color.green))
                        } else {
                            binding.tvJumlah.setTextColor(ContextCompat.getColor(this@DetailTransaksiActivity, R.color.red))
                            binding.tvType.setTextColor(ContextCompat.getColor(this@DetailTransaksiActivity, R.color.red))
                        }
                    }
                }

                override fun onCancelled(error: DatabaseError) {
                    Toast.makeText(this@DetailTransaksiActivity, "Gagal memuat transaksi", Toast.LENGTH_SHORT).show()
                }
            })
    }
}