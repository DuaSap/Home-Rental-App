package com.example.fyp

import android.content.Intent
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class OwnerProfile : AppCompatActivity() {

    private lateinit var imgAvatar: ImageView
    private lateinit var tvName: TextView
    private lateinit var tvEmail: TextView
    private lateinit var tvRoom: TextView
    private lateinit var tvTenants: TextView
    private lateinit var btnLogout: LinearLayout
    private lateinit var btnProfile: LinearLayout
    private lateinit var btnBack: LinearLayout
    private lateinit var btnForms: LinearLayout
    private lateinit var btnDelete: LinearLayout


    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_owner_profile)

        tvName = findViewById(R.id.tvName)
        tvEmail = findViewById(R.id.tvEmail)
        tvRoom = findViewById(R.id.tvRoom)
        tvTenants = findViewById(R.id.tvTenants)
        btnLogout = findViewById(R.id.btnLogout)
        btnBack = findViewById(R.id.btnBack)
        btnProfile = findViewById(R.id.btnProfile)
        btnDelete = findViewById(R.id.btnDelete)
        btnForms = findViewById(R.id.btnTenantForms)

        loadUserInfo()
        loadOwnerStats()

        btnLogout.setOnClickListener {
            auth.signOut()
            startActivity(Intent(this, Login::class.java))
            finishAffinity()
        }
        btnBack.setOnClickListener {
            finish()
        }
        btnForms.setOnClickListener { startActivity(Intent(this, TenantForms::class.java)) }

        btnDelete.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Delete Account")
                .setMessage("Are you sure you want to delete your account? All rooms will be removed.")
                .setPositiveButton("Delete") { _, _ ->
                    deleteAccount()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }


        btnProfile.setOnClickListener {
            val intent = Intent(this, AccountDetail::class.java)
            startActivity(intent)
        }

    }

    private fun loadUserInfo() {
        val user = auth.currentUser
        if (user != null) {
            tvName.text = user.displayName ?: "Owner"
            tvEmail.text = user.email ?: "No email"
        } else {
            tvName.text = "Guest"
            tvEmail.text = "Not logged in"
        }
    }

    private fun loadOwnerStats() {
        val ownerId = auth.currentUser?.uid ?: return

        db.collection("rooms")
            .whereEqualTo("ownerId", ownerId)
            .get()
            .addOnSuccessListener { roomsSnapshot ->
                val totalRooms = roomsSnapshot.size()
                tvRoom.text = "Total Rooms: $totalRooms"

                var totalTenants = 0L

                for (doc in roomsSnapshot.documents) {
                    val currentPeople = doc.getLong("currentPeople") ?: 0L
                    totalTenants += currentPeople
                }

                tvTenants.text = "Total Tenants: $totalTenants"
            }
            .addOnFailureListener {
                tvRoom.text = "Total Rooms: Error"
                tvTenants.text = "Total Tenants: Error"
            }
    }
    private fun deleteAccount() {
        val user = auth.currentUser ?: return
        val ownerId = user.uid

        val db = FirebaseFirestore.getInstance()

        db.collection("rooms")
            .whereEqualTo("ownerId", ownerId)
            .get()
            .addOnSuccessListener { snapshot ->

                val batch = db.batch()

                for (doc in snapshot.documents) {
                    batch.delete(doc.reference)
                }


                val userRef = db.collection("users").document(ownerId)
                batch.delete(userRef)

                batch.commit()
                    .addOnSuccessListener {

                        user.delete()
                            .addOnSuccessListener {
                                Toast.makeText(this, "Account deleted", Toast.LENGTH_SHORT).show()

                                val intent = Intent(this, Login::class.java)
                                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                                startActivity(intent)
                                finish()
                            }
                            .addOnFailureListener {
                                Toast.makeText(this, "Auth delete failed: ${it.message}", Toast.LENGTH_SHORT).show()
                            }
                    }
                    .addOnFailureListener {
                        Toast.makeText(this, "Delete failed: ${it.message}", Toast.LENGTH_SHORT).show()
                    }
            }
    }


    override fun onResume() {
        super.onResume()
        loadOwnerStats()
    }
}