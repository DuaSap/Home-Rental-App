package com.example.fyp

import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class AccountDetail : AppCompatActivity() {

    private lateinit var etName: EditText
    private lateinit var etEmail: EditText
    private lateinit var etPassword: EditText
    private lateinit var etPhoneNumber: EditText
    private lateinit var btnSave: Button
    private lateinit var btnBack: Button

    private lateinit var tvName: TextView
    private lateinit var tvEmail: TextView

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_account_detail)

        etName = findViewById(R.id.etName)
        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        etPhoneNumber = findViewById(R.id.etPhoneNo)

        btnSave = findViewById(R.id.btnSave)
        btnBack = findViewById(R.id.btnBack)

        tvName = findViewById(R.id.tvName)
        tvEmail = findViewById(R.id.tvEmail)

        loadUserInfo()

        btnBack.setOnClickListener {
            finish()
        }

        btnSave.setOnClickListener {
            saveAccountDetails()
        }
    }

    private fun loadUserInfo() {
        val user = auth.currentUser ?: return

        etEmail.setText(user.email)
        tvEmail.text = user.email

        db.collection("users").document(user.uid)
            .get()
            .addOnSuccessListener { doc ->
                etName.setText(doc.getString("name") ?: "")
                etPhoneNumber.setText(doc.getString("phone") ?: "")
                tvName.text = doc.getString("name") ?: "User"
            }
            .addOnFailureListener {
                etName.setText("")
                etPhoneNumber.setText("")
                tvName.text = "User"
            }
    }

    private fun saveAccountDetails() {
        val user = auth.currentUser ?: return

        val newName = etName.text.toString().trim()
        val newEmail = etEmail.text.toString().trim()
        val newPhone = etPhoneNumber.text.toString().trim()
        val newPassword = etPassword.text.toString().trim()

        if (newName.isEmpty() || newEmail.isEmpty()) {
            Toast.makeText(this, "Name and Email cannot be empty", Toast.LENGTH_SHORT).show()
            return
        }
        db.collection("users").document(user.uid)
            .update(
                mapOf(
                    "name" to newName,
                    "phone" to newPhone
                )
            )
        if (newEmail != user.email) {
            user.updateEmail(newEmail)
                .addOnSuccessListener {
                    Toast.makeText(this, "Email updated", Toast.LENGTH_SHORT).show()
                }
                .addOnFailureListener { e ->
                    Toast.makeText(this, "Failed email: ${e.message}", Toast.LENGTH_SHORT).show()
                }
        }
        if (newPassword.isNotEmpty()) {
            val credential = EmailAuthProvider.getCredential(user.email ?: "", newPassword)

            user.reauthenticate(credential).addOnSuccessListener {
                user.updatePassword(newPassword)
                    .addOnSuccessListener {
                        Toast.makeText(this, "Password updated", Toast.LENGTH_SHORT).show()
                    }
                    .addOnFailureListener { e ->
                        Toast.makeText(this, "Password failed: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
            }
        }
        Toast.makeText(this, "Account updated", Toast.LENGTH_SHORT).show()
        finish()
    }
}