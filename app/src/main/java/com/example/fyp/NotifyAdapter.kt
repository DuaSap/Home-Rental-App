package com.example.fyp

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide

class NotifyAdapter(
    private val list: ArrayList<NotifyItem>,
    private val onAccept: (NotifyItem) -> Unit,
    private val onReject: (NotifyItem) -> Unit
) : RecyclerView.Adapter<NotifyAdapter.ViewHolder>() {

    inner class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val title: TextView = view.findViewById(R.id.title)
        val image: ImageView = view.findViewById(R.id.image)
        val acceptBtn: Button = view.findViewById(R.id.acceptBtn)
        val rejectBtn: Button = view.findViewById(R.id.rejectBtn)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val v = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_notify, parent, false)
        return ViewHolder(v)
    }

    override fun getItemCount() = list.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = list[position]

        if (item.type == "request") {
            holder.title.text = "Request to join room ${item.roomId}"
            holder.image.visibility = View.GONE

            holder.acceptBtn.visibility = View.VISIBLE
            holder.rejectBtn.visibility = View.VISIBLE

            holder.acceptBtn.setOnClickListener { onAccept(item) }
            holder.rejectBtn.setOnClickListener { onReject(item) }

        } else {
            holder.title.text = "Issue reported: ${item.message}"

            holder.acceptBtn.visibility = View.GONE
            holder.rejectBtn.visibility = View.GONE

            holder.image.visibility = View.VISIBLE

        }
    }
}