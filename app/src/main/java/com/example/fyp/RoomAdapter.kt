package com.example.fyp

import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.recyclerview.widget.RecyclerView

class RoomAdapter(private val list: List<Room>) :
    RecyclerView.Adapter<RoomAdapter.RoomViewHolder>() {

    class RoomViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val name: TextView = view.findViewById(R.id.roomName)
        val id: TextView = view.findViewById(R.id.roomId)
        val fee: TextView = view.findViewById(R.id.roomFee)
        val viewBtn: Button = view.findViewById(R.id.viewBtn)
        val notifyBtn: Button = view.findViewById(R.id.notifyBtn)
        val roomPeople: TextView = view.findViewById(R.id.roomPeople)
        val roomStatus: TextView = view.findViewById(R.id.roomStatus)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RoomViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.room_card, parent, false)
        return RoomViewHolder(view)
    }

    override fun getItemCount(): Int = list.size

    override fun onBindViewHolder(holder: RoomViewHolder, position: Int) {

        val room = list[position]

        holder.name.text = "Room ${room.roomNumber}"
        holder.id.text = "Room ID: ${room.roomId}"
        holder.fee.text = "${room.price}đ"
        holder.roomPeople.text = "${room.currentPeople}/${room.maxPeople} people"

        val isFull = room.currentPeople >= room.maxPeople

        if (isFull) {
            holder.roomStatus.text = "Full"
            holder.roomStatus.setBackgroundResource(R.drawable.status_bg_full)
        } else {
            holder.roomStatus.text = "Available"
            holder.roomStatus.setBackgroundResource(R.drawable.status_bg_available)
        }

        holder.viewBtn.setOnClickListener {
            val context = holder.itemView.context
            val intent = Intent(context, RoomDetail::class.java)

            intent.putExtra("roomId", room.roomId)

            context.startActivity(intent)
        }

        holder.notifyBtn.setOnClickListener {
            val context = holder.itemView.context
            val intent = Intent(context, OwnerNotify::class.java)
            intent.putExtra("roomId", room.roomId)
            context.startActivity(intent)
        }
    }
}