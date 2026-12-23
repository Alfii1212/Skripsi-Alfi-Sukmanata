package com.yuch.aturdana.data

import android.content.Context
import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.DiffUtil
import com.yuch.aturdana.ui.AppMotion
import com.yuch.aturdana.R
import com.yuch.aturdana.data.pref.ReminderModel
import com.yuch.aturdana.view.DetailReminderActivity
import com.yuch.aturdana.view.toCurrencyFormat

class ReminderAdapter(reminders: List<ReminderModel>) :
    ListAdapter<ReminderModel, ReminderAdapter.ReminderViewHolder>(DIFF) {

    init { submitList(reminders) }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<ReminderModel>() {
            override fun areItemsTheSame(old: ReminderModel, new: ReminderModel) = !old.reminderId.isNullOrBlank() && old.reminderId == new.reminderId
            override fun areContentsTheSame(old: ReminderModel, new: ReminderModel) = old == new
        }
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): ReminderAdapter.ReminderViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_reminder, parent, false)
        return ReminderViewHolder(view)
    }

    override fun onBindViewHolder(holder: ReminderAdapter.ReminderViewHolder, position: Int) {
        val reminder = getItem(position)
        AppMotion.bindItem(holder.itemView)
        holder.bind(reminder)
    }


    inner class ReminderViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView), View.OnClickListener {
        private val context: Context = itemView.context
        private val tvReminderDesc: TextView = itemView.findViewById(R.id.tv_reminder)
        private val tvReminderAmount: TextView = itemView.findViewById(R.id.tv_jumlah)
        private val tvReminderDate: TextView = itemView.findViewById(R.id.tv_tanggal)
        private val statusIndicator: View = itemView.findViewById(R.id.tv_status)

        init {
            itemView.setOnClickListener(this)
        }

        fun bind(reminder: ReminderModel) {
            tvReminderDesc.text = reminder.reminderDesc
            tvReminderAmount.text = reminder.reminderAmount?.toDoubleOrNull()?.toCurrencyFormat()
            val repeat = RecurringSchedule.repeatLabels.entries.firstOrNull { it.value == reminder.repeat }?.key ?: "Sekali saja"
            tvReminderDate.text = "${reminder.type ?: "Pengeluaran"} • $repeat\nJatuh tempo ${reminder.reminderDate}"
            if (reminder.status == "selesai") {
                statusIndicator.visibility = View.VISIBLE
            } else {
                statusIndicator.visibility = View.GONE
                itemView.alpha = 1.0f
            }
        }

        override fun onClick(view: View) {
            val position = adapterPosition
            if (position != RecyclerView.NO_POSITION) {
                val reminder = getItem(position)
                val intent = Intent(context, DetailReminderActivity::class.java).apply {
                    putExtra("reminderId", reminder.reminderId)
                    // Tambahkan data lainnya yang ingin di kirim ke DetailReminderActivity Untuk sementara hanya mengirim reminderId
                }
                context.startActivity(intent)
            }
        }
    }
}