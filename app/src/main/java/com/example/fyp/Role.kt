package com.example.fyp

import android.content.Intent
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions

class Role : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_role)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        val tenantBtn = findViewById<LinearLayout>(R.id.tenantButton)
        val ownerBtn = findViewById<LinearLayout>(R.id.ownerButton)

        tenantBtn.setOnClickListener {
            saveRole("tenant")
        }

        ownerBtn.setOnClickListener {
            saveRole("owner")
        }
    }

    private fun saveRole(role: String) {

        val user = auth.currentUser
        if (user == null) {
            toast("User not logged in")
            return
        }

        val name = intent.getStringExtra("name")?.trim() ?: "User"
        val password = intent.getStringExtra("password")?.trim() ?: ""
        val phoneNumber = intent.getStringExtra("phoneNumber")?.trim() ?: ""


        val data = hashMapOf(
            "id" to user.uid,
            "name" to name,
            "password" to password,
            "email" to (user.email ?: ""),
            "role" to role,
            "phone" to phoneNumber,
            "roomId" to "",
            "createdAt" to System.currentTimeMillis()
        )


        findViewById<LinearLayout>(R.id.tenantButton).isEnabled = false
        findViewById<LinearLayout>(R.id.ownerButton).isEnabled = false

        db.collection("users")
            .document(user.uid)
            .set(data, SetOptions.merge())
            .addOnSuccessListener {
                toast("Account created successfully!")

                val intent = Intent(this, Login::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
                finish()
            }
            .addOnFailureListener { e ->
                toast("Failed to save: ${e.message}")
                enableButtons()
            }
    }

    private fun enableButtons() {
        findViewById<LinearLayout>(R.id.tenantButton).isEnabled = true
        findViewById<LinearLayout>(R.id.ownerButton).isEnabled = true
    }

    private fun toast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }
}