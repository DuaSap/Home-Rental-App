package com.example.fyp

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import android.widget.EditText
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class TenantRequest : AppCompatActivity() {

    private lateinit var houseIdInput: EditText
    private lateinit var requestBtn: MaterialButton
    private lateinit var db: FirebaseFirestore
    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_tenant_request)

        houseIdInput = findViewById(R.id.houseIdInput)
        requestBtn = findViewById(R.id.requestButton)
        db = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()

        requestBtn.setOnClickListener {
            sendRequest()
        }

        listenRequestStatus()
    }

    private fun listenRequestStatus() {
        val user = FirebaseAuth.getInstance().currentUser ?: return

        db.collection("room_requests")
            .whereEqualTo("tenantId", user.uid)
            .whereEqualTo("status", "accepted")
            .addSnapshotListener { snapshot, _ ->
                if (snapshot != null && !snapshot.isEmpty) {
                    val doc = snapshot.documents[0]
                    val roomId = doc.getString("roomId") ?: return@addSnapshotListener
                    toast("Request accepted!")

                    val intent = Intent(this, TenantHomeScreen::class.java)
                    intent.putExtra("roomId", roomId)
                    startActivity(intent)
                    finish()
                }
            }
    }

    private fun sendRequest() {
        val roomId = houseIdInput.text.toString().trim()
        val user = auth.currentUser ?: return

        if (roomId.isEmpty()) {
            toast("Please enter House ID")
            return
        }

        requestBtn.isEnabled = false
        requestBtn.text = "Sending..."

        db.collection("rooms").document(roomId).get()
            .addOnSuccessListener { doc ->
                if (!doc.exists()) {
                    toast("Room not found")
                    resetBtn()
                    return@addOnSuccessListener
                }
                val maxPeople = doc.getLong("maxPeople") ?: 0
                val currentPeople = doc.getLong("currentPeople") ?: 0
                if (currentPeople >= maxPeople) {
                    toast("Room is full")
                    resetBtn()
                    return@addOnSuccessListener
                }

                db.collection("room_requests")
                    .whereEqualTo("roomId", roomId)
                    .whereEqualTo("tenantId", user.uid)
                    .get()
                    .addOnSuccessListener { query ->
                        if (!query.isEmpty) {
                            toast("You already requested this room")
                            resetBtn()
                            return@addOnSuccessListener
                        }

                        val request = hashMapOf(
                            "roomId" to roomId,
                            "tenantId" to user.uid,
                            "status" to "pending",
                            "timestamp" to System.currentTimeMillis()
                        )

                        db.collection("room_requests")
                            .add(request)
                            .addOnSuccessListener {
                                toast("Request sent successfully")
                                houseIdInput.setText("")
                                resetBtn()
                            }
                            .addOnFailureListener {
                                toast("Error: ${it.message}")
                                resetBtn()
                            }
                    }
            }
            .addOnFailureListener {
                toast("Error: ${it.message}")
                resetBtn()
            }
    }

    private fun resetBtn() {
        requestBtn.isEnabled = true
        requestBtn.text = "Request"
    }

    private fun toast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }
}