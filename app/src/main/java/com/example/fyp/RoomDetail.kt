package com.example.fyp

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.firestore.FirebaseFirestore

class RoomDetail : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore

    private lateinit var roomIdText: TextView
    private lateinit var roomNameInput: EditText
    private lateinit var maxPeopleInput: EditText
    private lateinit var priceInput: EditText
    private lateinit var addressInput: EditText
    private lateinit var statusText: TextView

    private lateinit var updateBtn: Button
    private lateinit var deleteBtn: Button

    private lateinit var tenantsRecyclerView: RecyclerView
    private lateinit var tvEmptyTenants: TextView
    private lateinit var tenantAdapter: TenantAdapter

    private var roomId: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_room_detail)

        db = FirebaseFirestore.getInstance()

        roomIdText = findViewById(R.id.roomIdText)
        roomNameInput = findViewById(R.id.roomNameInput)
        maxPeopleInput = findViewById(R.id.maxPeopleInput)
        priceInput = findViewById(R.id.priceInput)
        addressInput = findViewById(R.id.addressInput)
        statusText = findViewById(R.id.statusText)

        updateBtn = findViewById(R.id.updateBtn)
        deleteBtn = findViewById(R.id.deleteBtn)

        tenantsRecyclerView = findViewById(R.id.tenantsRecyclerView)
        tvEmptyTenants = findViewById(R.id.tvEmptyTenants)

        tenantsRecyclerView.layoutManager = LinearLayoutManager(this)
        tenantAdapter = TenantAdapter(
            tenantList = emptyList(),
            onKickClick = { tenant ->
                showKickConfirmationDialog(tenant)
            }
        )
        tenantsRecyclerView.adapter = tenantAdapter

        roomId = intent.getStringExtra("roomId") ?: ""

        if (roomId.isEmpty()) {
            toast("Room not found")
            finish()
            return
        }

        loadRoom()
        loadTenants()

        updateBtn.setOnClickListener { updateRoom() }
        deleteBtn.setOnClickListener { deleteRoom() }
    }

    private fun loadRoom() {
        db.collection("rooms").document(roomId)
            .get()
            .addOnSuccessListener { doc ->
                if (!doc.exists()) {
                    toast("Room not found")
                    finish()
                    return@addOnSuccessListener
                }

                val roomNumber = doc.getString("roomNumber") ?: ""
                val price = doc.getLong("price") ?: 0
                val address = doc.getString("address") ?: ""
                val maxPeople = doc.getLong("maxPeople") ?: 0
                val currentPeople = doc.getLong("currentPeople") ?: 0

                roomIdText.text = "Room ID: $roomId"
                roomNameInput.setText(roomNumber)
                priceInput.setText(price.toString())
                addressInput.setText(address)
                maxPeopleInput.setText(maxPeople.toString())

                val isFull = currentPeople >= maxPeople
                if (isFull) {
                    statusText.text = "Full"
                    statusText.setBackgroundResource(R.drawable.status_bg_full)
                } else {
                    statusText.text = "Available"
                    statusText.setBackgroundResource(R.drawable.status_bg_available)
                }
            }
            .addOnFailureListener {
                toast("Failed to load room")
            }
    }

    private fun loadTenants() {
        db.collection("rooms").document(roomId)
            .get()
            .addOnSuccessListener { roomDoc ->
                val tenantsIds = roomDoc.get("tenants") as? List<String> ?: emptyList()

                if (tenantsIds.isEmpty()) {
                    showEmptyTenants()
                    return@addOnSuccessListener
                }

                val tenantsList = mutableListOf<Tenant>()

                tenantsIds.forEach { tenantId ->
                    db.collection("users").document(tenantId)
                        .get()
                        .addOnSuccessListener { userDoc ->
                            if (userDoc.exists()) {
                                val tenant = Tenant(
                                    userId = tenantId,
                                    name = userDoc.getString("name") ?: "Unknown Tenant",
                                    email = userDoc.getString("email") ?: "No email"
                                )
                                tenantsList.add(tenant)

                                if (tenantsList.size == tenantsIds.size) {
                                    tenantAdapter.updateList(tenantsList)
                                    tvEmptyTenants.visibility = View.GONE
                                    tenantsRecyclerView.visibility = View.VISIBLE
                                }
                            }
                        }
                }
            }
            .addOnFailureListener {
                toast("Failed to load tenants")
                showEmptyTenants()
            }
    }

    private fun showEmptyTenants() {
        tvEmptyTenants.visibility = View.VISIBLE
        tenantsRecyclerView.visibility = View.GONE
    }

    private fun showKickConfirmationDialog(tenant: Tenant) {
        android.app.AlertDialog.Builder(this)
            .setTitle("Kick Tenant")
            .setMessage("Do you sure to kick ${tenant.name} out of room?")
            .setPositiveButton("Kick") { _, _ ->
                kickTenant(tenant)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun kickTenant(tenant: Tenant) {
        val roomRef = db.collection("rooms").document(roomId)
        val userRef = db.collection("users").document(tenant.userId)
        val requestsRef = db.collection("room_requests")

        db.runTransaction { transaction ->
            val roomSnap = transaction.get(roomRef)
            val currentTenants = roomSnap.get("tenants") as? MutableList<String> ?: mutableListOf()
            val currentPeople = roomSnap.getLong("currentPeople") ?: 0
            
            currentTenants.remove(tenant.userId)

            transaction.update(roomRef, "tenants", currentTenants)
            transaction.update(roomRef, "currentPeople", currentPeople - 1)

            transaction.set(userRef, mapOf("roomId" to null), com.google.firebase.firestore.SetOptions.merge())
        }.addOnSuccessListener {
            requestsRef
                .whereEqualTo("tenantId", tenant.userId)
                .whereEqualTo("roomId", roomId)
                .get()
                .addOnSuccessListener { snapshot ->
                    for (doc in snapshot.documents) {
                        doc.reference.delete()
                    }
                }

            toast("${tenant.name} kicked")
            loadTenants()
            loadRoom()
        }.addOnFailureListener { e ->
            toast("Kick failed: ${e.message}")
        }
    }

    private fun updateRoom() {
        val roomNumber = roomNameInput.text.toString().trim()
        val priceText = priceInput.text.toString().trim()
        val address = addressInput.text.toString().trim()
        val maxPeopleText = maxPeopleInput.text.toString().trim()

        if (roomNumber.isEmpty() || priceText.isEmpty() || address.isEmpty() || maxPeopleText.isEmpty()) {
            toast("Please fill all fields")
            return
        }

        val price = priceText.toLongOrNull()
        val maxPeople = maxPeopleText.toLongOrNull()

        if (price == null || maxPeople == null) {
            toast("Invalid number")
            return
        }

        val updateData = mapOf(
            "roomNumber" to roomNumber,
            "price" to price,
            "address" to address,
            "maxPeople" to maxPeople
        )

        db.collection("rooms").document(roomId)
            .update(updateData)
            .addOnSuccessListener {
                toast("Updated successfully")
                finish()
            }
            .addOnFailureListener {
                toast("Update failed")
            }
    }


    private fun deleteRoom() {
        android.app.AlertDialog.Builder(this)
            .setTitle("Delete Room")
            .setMessage("Are you sure to delete this room?")
            .setPositiveButton("Delete") { _, _ ->
                db.collection("rooms").document(roomId)
                    .delete()
                    .addOnSuccessListener {
                        toast("Room deleted")
                        finish()
                    }
                    .addOnFailureListener {
                        toast("Delete failed")
                    }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun toast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }
}