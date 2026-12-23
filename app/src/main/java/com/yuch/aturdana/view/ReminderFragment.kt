package com.yuch.aturdana.view

import android.content.Intent
import android.os.Bundle
import android.view.View
import com.yuch.aturdana.ui.MotionFragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import com.yuch.aturdana.R
import com.yuch.aturdana.data.ReminderAdapter
import com.yuch.aturdana.data.pref.ReminderModel
import com.yuch.aturdana.databinding.FragmentReminderBinding

class ReminderFragment : MotionFragment(R.layout.fragment_reminder) {
    private var _binding: FragmentReminderBinding? = null
    private var query: Query? = null
    private var listener: ValueEventListener? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentReminderBinding.bind(view).apply {
            buttonSetReminder.setOnClickListener {
                startActivity(Intent(requireContext(), AddReminderActivity::class.java))
            }
            reminderList.layoutManager = LinearLayoutManager(requireContext())
            reminderList.adapter = ReminderAdapter(emptyList())
        }
        loadReminders()
    }

    private fun loadReminders() {
        val binding = _binding ?: return
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return
        listener?.let { query?.removeEventListener(it) }
        showState("Memuat pengingat…")
        query = FirebaseDatabase.getInstance().reference.child("reminders")
            .orderByChild("user_id").equalTo(userId)
        listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (_binding == null) return
                val reminders = snapshot.children.mapNotNull { data -> data.getValue(ReminderModel::class.java)?.copy(reminderId = data.key) }
                    .sortedWith(compareBy<ReminderModel> { it.status == "selesai" }.thenBy {
                        val parts = it.reminderDate?.split("/").orEmpty()
                        if (parts.size == 3) (parts[2].toIntOrNull() ?: 0) * 10000 +
                            (parts[1].toIntOrNull() ?: 0) * 100 + (parts[0].toIntOrNull() ?: 0) else 0
                    })
                if (reminders.isEmpty()) {
                    showState(getString(R.string.reminder_empty))
                } else {
                    binding.tvEmptyReminder.visibility = View.GONE
                    binding.reminderList.visibility = View.VISIBLE
                    (binding.reminderList.adapter as ReminderAdapter).submitList(reminders)
                }
            }

            override fun onCancelled(error: DatabaseError) {
                showState("Pengingat belum dapat dimuat. Periksa koneksi, lalu ketuk untuk mencoba lagi.", true)
            }
        }
        query?.addValueEventListener(listener!!)
    }

    private fun showState(message: String, retry: Boolean = false) {
        _binding?.apply {
            reminderList.visibility = View.GONE
            tvEmptyReminder.apply {
                text = message
                visibility = View.VISIBLE
                setOnClickListener(if (retry) View.OnClickListener { loadReminders() } else null)
                isClickable = retry
                isFocusable = retry
            }
        }
    }

    override fun onDestroyView() {
        listener?.let { query?.removeEventListener(it) }
        listener = null
        query = null
        _binding = null
        super.onDestroyView()
    }
}
