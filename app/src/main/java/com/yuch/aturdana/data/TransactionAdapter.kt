package com.yuch.aturdana.data

import android.content.Context
import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.cardview.widget.CardView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.DiffUtil
import com.yuch.aturdana.ui.AppMotion
import com.yuch.aturdana.R
import com.yuch.aturdana.data.pref.TransactionModel
import com.yuch.aturdana.view.DetailTransaksiActivity
import com.yuch.aturdana.view.setFormattedCurrency

class TransactionAdapter(transactions: List<TransactionModel>) :
    ListAdapter<TransactionModel, TransactionAdapter.TransactionViewHolder>(DIFF) {

    init { submitList(transactions) }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<TransactionModel>() {
            override fun areItemsTheSame(old: TransactionModel, new: TransactionModel) = !old.transactionId.isNullOrBlank() && old.transactionId == new.transactionId
            override fun areContentsTheSame(old: TransactionModel, new: TransactionModel) = old == new
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TransactionViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_transaksi, parent, false)
        return TransactionViewHolder(view)
    }

    override fun onBindViewHolder(holder: TransactionViewHolder, position: Int) {
        val transaction = getItem(position)
        AppMotion.bindItem(holder.itemView)
        holder.bind(transaction)
    }


    inner class TransactionViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView), View.OnClickListener {
        private val context: Context = itemView.context
        init {
            itemView.setOnClickListener(this)
        }
        fun bind(transaction: TransactionModel) {
            itemView.findViewById<TextView>(R.id.tv_tanggal).text = transaction.date
            itemView.findViewById<TextView>(R.id.tv_keterangan).text = transaction.description
            itemView.findViewById<TextView>(R.id.tv_waktu).text = transaction.time
            itemView.findViewById<TextView>(R.id.tv_kategori).text = transaction.category_id

            val amountTextView = itemView.findViewById<TextView>(R.id.tv_jumlah)
            val amount = transaction.amount?.toDoubleOrNull() ?: 0.0
            amountTextView.setFormattedCurrency(amount)
            val income = transaction.type == "Pendapatan"
            amountTextView.text = itemView.context.getString(
                R.string.transaction_amount_signed, if (income) "+" else "−", amountTextView.text
            )
            amountTextView.setTextColor(ContextCompat.getColor(
                itemView.context, if (income) R.color.positive else R.color.negative_text
            ))

            itemView.findViewById<android.widget.ImageView>(R.id.transactionIcon).apply {
                setImageResource(if (income) R.drawable.ic_arrow_income else R.drawable.ic_arrow_expense)
                imageTintList = ContextCompat.getColorStateList(context, if (income) R.color.positive else R.color.negative_text)
                backgroundTintList = ContextCompat.getColorStateList(context, if (income) R.color.positive_surface else R.color.negative_surface)
            }
            val cardView = itemView.findViewById<CardView>(R.id.card_view_transaksi)
            cardView.setCardBackgroundColor(ContextCompat.getColor(itemView.context, R.color.surface))
            itemView.findViewById<TextView>(R.id.tv_keterangan).visibility =
                if (transaction.description.isNullOrBlank()) View.GONE else View.VISIBLE

        }

        override fun onClick(v: View?) {
            val position = adapterPosition
            if (position != RecyclerView.NO_POSITION){
                val transaction = getItem(position)
                val intent = Intent(context, DetailTransaksiActivity::class.java).apply {
                    putExtra("key", transaction.transactionId)
                }
                context.startActivity(intent)
            }
        }
    }
}
