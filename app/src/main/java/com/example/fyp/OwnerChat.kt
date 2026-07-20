package com.example.fyp

import android.content.Intent
import android.os.Bundle
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.example.fyp.ChatRoomAdapter

class OwnerChat: AppCompatActivity() {

    private lateinit var recycler: RecyclerView
    private lateinit var adapter: ChatRoomAdapter
    private val list = ArrayList<Room>()

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_owner_chat)

        recycler = findViewById(R.id.chatRoomRecycler)
        val backBtn = findViewById<ImageView>(R.id.backBtn)

        adapter = ChatRoomAdapter(list) { room ->
            Toast.makeText(this, "Open chat ${room.roomNumber}", Toast.LENGTH_SHORT).show()

            startActivity(Intent(this, ChatScreen::class.java))
        }

        recycler.layoutManager = LinearLayoutManager(this)
        recycler.adapter = adapter

        backBtn.setOnClickListener {
            finish()
        }

        loadRooms()
    }

    private fun loadRooms() {

        val user = auth.currentUser ?: return

        db.collection("rooms")
            .whereEqualTo("ownerId", user.uid)
            .addSnapshotListener { snapshot, _ ->

                list.clear()

                if (snapshot != null) {
                    for (doc in snapshot) {
                        val room = doc.toObject(Room::class.java)
                        val roomWithId = room.copy(roomId = doc.id)
                        list.add(roomWithId)
                    }
                }

                adapter.notifyDataSetChanged()
            }
    }
}