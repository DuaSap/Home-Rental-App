package com.example.fyp

import android.content.Intent
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class TenantProfile : AppCompatActivity() {

    private lateinit var imgAvatar: ImageView
    private lateinit var tvName: TextView
    private lateinit var tvEmail: TextView
    private lateinit var btnLogout: LinearLayout
    private lateinit var btnBack: LinearLayout

    private lateinit var btnProfile: LinearLayout
    private lateinit var btnDelete: LinearLayout

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_tenant_profile)

        // Bind views
        imgAvatar = findViewById(R.id.imgLogo)
        tvName = findViewById(R.id.tvName)
        tvEmail = findViewById(R.id.tvEmail)
        btnLogout = findViewById(R.id.btnLogout)
        btnBack = findViewById(R.id.btnBack)

        btnProfile = findViewById(R.id.btnProfile)
        btnDelete = findViewById(R.id.btnDelete)

        loadUserInfo()

        btnLogout.setOnClickListener {
            auth.signOut()
            startActivity(Intent(this, Login::class.java))
            finishAffinity()
        }
        btnBack.setOnClickListener {
            finish()
        }

        btnProfile.setOnClickListener {
            val intent = Intent(this, AccountDetail::class.java)
            startActivity(intent)
        }

        btnDelete.setOnClickListener {
            val user = auth.currentUser
            if (user != null) {
                AlertDialog.Builder(this)
                    .setTitle("Delete Account")
                    .setMessage("Are you sure you want to delete your account? This action cannot be undone.")
                    .setPositiveButton("Yes") { _, _ ->
                        user.delete()
                            .addOnSuccessListener {
                                Toast.makeText(this, "Account deleted", Toast.LENGTH_SHORT).show()
                                startActivity(Intent(this, Login::class.java))
                                finishAffinity()
                            }
                            .addOnFailureListener { e ->
                                Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                            }
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
            }
        }
    }

    private fun loadUserInfo() {
        val user = auth.currentUser
        if (user != null) {
            tvEmail.text = user.email ?: "No email"

            db.collection("users").document(user.uid)
                .get()
                .addOnSuccessListener { doc ->
                    if (doc.exists()) {
                        val name = doc.getString("name") ?: "Tenant"
                        tvName.text = name
                    } else {
                        tvName.text = "Tenant"
                    }
                }
                .addOnFailureListener {
                    tvName.text = "Tenant"
                }
        } else {
            tvName.text = "Guest"
            tvEmail.text = "Not logged in"
        }
    }
}