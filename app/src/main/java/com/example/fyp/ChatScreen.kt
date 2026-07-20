package com.example.fyp

import android.os.Bundle
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class ChatScreen : AppCompatActivity() {

    private lateinit var rv: RecyclerView
    private lateinit var adapter: MessageAdapter
    private val list = ArrayList<Messages>()

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private lateinit var edtMessage: EditText
    private lateinit var btnSend: ImageView

    private var roomId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_chat_screen)

        roomId = intent.getStringExtra("roomId")

        if (roomId.isNullOrEmpty()) {
            Toast.makeText(this, "Invalid roomID", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        val tvRoomName = findViewById<TextView>(R.id.tvRoomName)
        val tvRoomId = findViewById<TextView>(R.id.tvRoomId)

        tvRoomName.text = "Room Chat"
        tvRoomId.text = "ID: $roomId"

        rv = findViewById(R.id.rvMessages)
        edtMessage = findViewById(R.id.edtMessage)
        btnSend = findViewById(R.id.btnSend)

        adapter = MessageAdapter(list, auth.currentUser!!.uid)
        rv.layoutManager = LinearLayoutManager(this)
        rv.adapter = adapter

        loadMessages(roomId!!)

        btnSend.setOnClickListener {
            sendMessage(roomId!!)
        }
    }

    private fun loadMessages(roomId: String) {
        db.collection("messages")
            .document(roomId)
            .collection("chat")
            .orderBy("timestamp")
            .addSnapshotListener { snapshot, _ ->
                if (snapshot == null) return@addSnapshotListener
                list.clear()
                for (doc in snapshot) {
                    val msg = doc.toObject(Messages::class.java)
                    list.add(msg)
                }
                adapter.notifyDataSetChanged()
                rv.scrollToPosition(list.size - 1)
            }
    }

    private fun sendMessage(roomId: String) {
        val text = edtMessage.text.toString().trim()
        val user = auth.currentUser ?: return
        if (text.isEmpty()) return

        val msg = hashMapOf(
            "senderId" to user.uid,
            "content" to text,
            "timestamp" to System.currentTimeMillis()
        )

        db.collection("messages")
            .document(roomId)
            .collection("chat")
            .add(msg)

        edtMessage.setText("")
    }
}