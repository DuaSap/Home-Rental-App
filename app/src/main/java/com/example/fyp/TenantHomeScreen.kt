package com.example.fyp

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.card.MaterialCardView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class TenantHomeScreen : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_tenant_home_screen)
        val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNavigation)
        bottomNav.menu.setGroupCheckable(0, true, true)
        bottomNav.selectedItemId = 0
        val tvRoomIdText = findViewById<TextView>(R.id.roomIdText)
        val tvRoomName = findViewById<TextView>(R.id.roomName)
        val residenceCard = findViewById<MaterialCardView>(R.id.residenceCard)
        val reportIssueCard = findViewById<MaterialCardView>(R.id.reportIssueCard)
        val btnSOS = findViewById<MaterialCardView>(R.id.sosCard)

        val user = FirebaseAuth.getInstance().currentUser
        val db = FirebaseFirestore.getInstance()

        if (user != null) {
            db.collection("users")
                .document(user.uid)
                .get()
                .addOnSuccessListener { userDoc ->

                    val roomId = userDoc.getString("roomId") ?: ""

                    if (roomId.isEmpty()) {
                        redirectToTenantRequest()
                        return@addOnSuccessListener
                    }

                    db.collection("rooms")
                        .document(roomId)
                        .get()
                        .addOnSuccessListener { roomDoc ->
                            if (!roomDoc.exists()) {
                                redirectToTenantRequest()
                                return@addOnSuccessListener
                            }

                            val roomName = roomDoc.getString("roomNumber") ?: "Room"
                            tvRoomIdText.text = "Room ID: $roomId"
                            tvRoomName.text = "Room: $roomName"
                        }
                }
        }
        residenceCard.setOnClickListener {
            val intent = Intent(this, RegForm::class.java)
            startActivity(intent)
        }
        reportIssueCard.setOnClickListener {
            val intent = Intent(this, ReportIssue::class.java)
            startActivity(intent)
        }
        btnSOS.setOnClickListener {
            openOwnerDial()
        }
//        cameraCard.setOnClickListener {
//            val intent = Intent(this, Camera::class.java)
//            startActivity(intent)
//        }

        bottomNav.setOnItemSelectedListener { item ->

            when (item.itemId) {

                R.id.nav_chat -> {

                    val user = FirebaseAuth.getInstance().currentUser ?: return@setOnItemSelectedListener true

                    FirebaseFirestore.getInstance()
                        .collection("users")
                        .document(user.uid)
                        .get()
                        .addOnSuccessListener {

                            val roomId = it.getString("roomId") ?: ""

                            if (roomId.isEmpty()) {
                                Toast.makeText(this, "Don't have a room", Toast.LENGTH_SHORT).show()
                                return@addOnSuccessListener
                            }
                            val i = Intent(this, ChatScreen::class.java)
                            i.putExtra("roomId", roomId)
                            startActivity(i)
                        }

                    true
                }
                R.id.nav_utilities -> {

                    val i = Intent(this, TenantElectricWater::class.java)
                    startActivity(i)
                    true
                }
                R.id.nav_payments -> {

                    val i = Intent(this, TenantBilling::class.java)
                    startActivity(i)
                    true
                }
                R.id.nav_profile -> {

                    val i = Intent(this, TenantProfile::class.java)
                    startActivity(i)
                    true
                }
                else -> false
            }
        }

    }
    private fun redirectToTenantRequest() {
        Toast.makeText(this, "You got kicked or don't have a room", Toast.LENGTH_SHORT).show()
        val intent = Intent(this, TenantRequest::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
    private fun openOwnerDial() {
        val user = FirebaseAuth.getInstance().currentUser ?: return

        FirebaseFirestore.getInstance()
            .collection("users")
            .document(user.uid)
            .get()
            .addOnSuccessListener { userDoc ->

                val roomId = userDoc.getString("roomId")

                if (roomId.isNullOrEmpty()) {
                    Toast.makeText(this, "You're not in a room", Toast.LENGTH_SHORT).show()
                    return@addOnSuccessListener
                }

                FirebaseFirestore.getInstance()
                    .collection("rooms")
                    .document(roomId)
                    .get()
                    .addOnSuccessListener { roomDoc ->

                        val ownerId = roomDoc.getString("ownerId")

                        if (ownerId.isNullOrEmpty()) {
                            Toast.makeText(this, "Can't find owner", Toast.LENGTH_SHORT).show()
                            return@addOnSuccessListener
                        }

                        FirebaseFirestore.getInstance()
                            .collection("users")
                            .document(ownerId)
                            .get()
                            .addOnSuccessListener { ownerDoc ->

                                val phone = ownerDoc.getString("phone")

                                if (phone.isNullOrEmpty()) {
                                    Toast.makeText(this, "Owner don't have phone number", Toast.LENGTH_SHORT).show()
                                    return@addOnSuccessListener
                                }

                                val intent = Intent(Intent.ACTION_DIAL)
                                intent.data = Uri.parse("tel:$phone")
                                startActivity(intent)
                            }
                    }
            }
            .addOnFailureListener {
                Toast.makeText(this, "Failed to open SOS", Toast.LENGTH_SHORT).show()
            }
    }
}