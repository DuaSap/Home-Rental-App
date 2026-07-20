package com.example.fyp

import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class OwnerNotify : AppCompatActivity() {

    private lateinit var recycler: RecyclerView
    private lateinit var adapter: NotifyAdapter
    private val list = ArrayList<NotifyItem>()

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_owner_notify)

        val backBtn = findViewById<Button>(R.id.backBtn)
        recycler = findViewById(R.id.notifyRecycler)

        adapter = NotifyAdapter(
            list,
            onAccept = { acceptRequest(it) },
            onReject = { rejectRequest(it) }
        )

        recycler.layoutManager = LinearLayoutManager(this)
        recycler.adapter = adapter

        backBtn.setOnClickListener {
            finish()
        }

        val roomId = intent.getStringExtra("roomId") ?: ""
        findViewById<TextView>(R.id.titleText).text = "Room: $roomId"


        loadNotifications()
    }


    private fun loadNotifications() {

        val roomId = intent.getStringExtra("roomId") ?: return

        db.collection("room_requests")
            .whereEqualTo("roomId", roomId)
            .whereEqualTo("status", "pending")
            .addSnapshotListener { snapshot, error ->

                if (error != null) {
                    toast(error.message ?: "Error")
                    return@addSnapshotListener
                }

                if (snapshot == null) return@addSnapshotListener

                list.clear()

                for (doc in snapshot) {

                    val item = NotifyItem(
                        id = doc.id,
                        type = "request",
                        roomId = doc.getString("roomId") ?: "",
                        tenantId = doc.getString("tenantId") ?: "",
                        status = "pending"
                    )

                    list.add(item)
                }

                adapter.notifyDataSetChanged()
            }
    }

    private fun acceptRequest(item: NotifyItem) {

        val roomRef = db.collection("rooms").document(item.roomId)
        val requestRef = db.collection("room_requests").document(item.id)
        val userRef = db.collection("users").document(item.tenantId)

        db.runTransaction { transaction ->

            val roomSnap = transaction.get(roomRef)

            val current = roomSnap.getLong("currentPeople") ?: 0
            val max = roomSnap.getLong("maxPeople") ?: 0

            if (current >= max) {
                throw Exception("Room full")
            }

            transaction.set(
                userRef,
                mapOf("roomId" to item.roomId),
                com.google.firebase.firestore.SetOptions.merge()
            )

            transaction.update(roomRef, "currentPeople", current + 1)

            transaction.update(
                roomRef,
                "tenants",
                com.google.firebase.firestore.FieldValue.arrayUnion(item.tenantId)
            )

            transaction.update(requestRef, "status", "accepted")

        }.addOnSuccessListener {
            Log.d("TEST", "TRANSACTION SUCCESS")
            toast("Accepted")

        }.addOnFailureListener {
            Log.e("TEST", "TRANSACTION FAIL: ${it.message}")
            toast(it.message ?: "Error")
        }
    }

    private fun rejectRequest(item: NotifyItem) {

        db.collection("room_requests")
            .document(item.id)
            .update("status", "rejected")
            .addOnSuccessListener {
                toast("Rejected")
            }
    }

    private fun toast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }
}