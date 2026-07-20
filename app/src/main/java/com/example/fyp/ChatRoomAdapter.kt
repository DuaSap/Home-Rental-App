package com.example.fyp

import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.fyp.R
import com.example.fyp.Room

class ChatRoomAdapter(
    private val list: List<Room>,
    private val onChatClick: (Room) -> Unit
) : RecyclerView.Adapter<ChatRoomAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val roomName: TextView = view.findViewById(R.id.roomName)
        val roomId: TextView = view.findViewById(R.id.roomId)
        val chatBtn: Button = view.findViewById(R.id.chatBtn)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_chat_room, parent, false)
        return ViewHolder(view)
    }

    override fun getItemCount() = list.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val room = list[position]

        holder.roomName.text = room.roomNumber
        holder.roomId.text = "ID: ${room.roomId}"

        holder.chatBtn.setOnClickListener {
            val intent = Intent(holder.itemView.context, ChatScreen::class.java)
            intent.putExtra("roomId", room.roomId)
            holder.itemView.context.startActivity(intent)
        }
    }
}