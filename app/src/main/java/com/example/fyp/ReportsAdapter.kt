package com.example.fyp

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class ReportsAdapter(
    private val list: List<NotifyItem>,
    private val onAccept: (NotifyItem) -> Unit,
    private val onReject: (NotifyItem) -> Unit
) : RecyclerView.Adapter<ReportsAdapter.VH>() {

    inner class VH(v: View) : RecyclerView.ViewHolder(v) {
        val title: TextView = v.findViewById(R.id.title)
        val image: ImageView = v.findViewById(R.id.image)
        val acceptBtn: Button = v.findViewById(R.id.acceptBtn)
        val rejectBtn: Button = v.findViewById(R.id.rejectBtn)
    }


    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_notify, parent, false)
        return VH(v)
    }

    override fun getItemCount() = list.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.acceptBtn.visibility = View.VISIBLE
        holder.rejectBtn.visibility = View.VISIBLE
        val item = list[position]

        holder.acceptBtn.setOnClickListener {
            onAccept(item)
        }

        holder.rejectBtn.setOnClickListener {
            onReject(item)
        }



        holder.title.text = item.message

        if (item.imageBase64.isNotEmpty()) {
            holder.image.visibility = View.VISIBLE

            val bytes = Base64.decode(item.imageBase64, Base64.DEFAULT)
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)

            holder.image.setImageBitmap(bitmap)

        } else {
            holder.image.visibility = View.GONE
        }
    }

    private fun decode(base64: String): Bitmap {
        val bytes = android.util.Base64.decode(base64, android.util.Base64.DEFAULT)
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }
}