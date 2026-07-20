package com.example.fyp

import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class RegForm : AppCompatActivity() {

    private lateinit var nameInput: EditText
    private lateinit var dobInput: TextView
    private lateinit var genderSpinner: Spinner
    private lateinit var idInput: EditText
    private lateinit var phoneInput: EditText
    private lateinit var emailInput: EditText
    private lateinit var permanentAddressInput: EditText
    private lateinit var tempAddressInput: EditText
    private lateinit var currentAddressInput: EditText
    private lateinit var occupationInput: EditText
    private lateinit var submitButton: MaterialButton
    private lateinit var btnBack: MaterialButton
    private var roomId: String = ""
    private var roomName: String = ""

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_reg_form)
        loadUserRoom()

        // Bind views
        nameInput = findViewById(R.id.nameInput)
        dobInput = findViewById(R.id.dobInput)
        genderSpinner = findViewById(R.id.genderSpinner)
        idInput = findViewById(R.id.idInput)
        phoneInput = findViewById(R.id.phoneInput)
        emailInput = findViewById(R.id.emailInput)
        permanentAddressInput = findViewById(R.id.permanentAddressInput)
        tempAddressInput = findViewById(R.id.tempAddressInput)
        currentAddressInput = findViewById(R.id.currentAddressInput)
        occupationInput = findViewById(R.id.occupationInput)
        submitButton = findViewById(R.id.submitButton)
        btnBack = findViewById(R.id.btnBack)
        dobInput.setOnClickListener {
            val c = java.util.Calendar.getInstance()
            val year = c.get(java.util.Calendar.YEAR)
            val month = c.get(java.util.Calendar.MONTH)
            val day = c.get(java.util.Calendar.DAY_OF_MONTH)

            val dpd = android.app.DatePickerDialog(this, { _, y, m, d ->
                val selectedDate = String.format("%02d/%02d/%04d", d, m + 1, y)
                dobInput.text = selectedDate
            }, year, month, day)

            dpd.show()

        }


        val genders = listOf("Male", "Female")
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, genders)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        genderSpinner.adapter = adapter


        btnBack.setOnClickListener {
            finish()
        }

        submitButton.setOnClickListener {
            submitForm()
        }
    }

    private fun submitForm() {
        val user = auth.currentUser ?: run {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show()
            return
        }

        val name = nameInput.text.toString().trim()
        val dob = dobInput.text.toString().trim()
        val gender = genderSpinner.selectedItem.toString()
        val cccd = idInput.text.toString().trim()
        val phone = phoneInput.text.toString().trim()
        val email = emailInput.text.toString().trim()
        val permanentAddress = permanentAddressInput.text.toString().trim()
        val tempAddress = tempAddressInput.text.toString().trim()
        val currentAddress = currentAddressInput.text.toString().trim()
        val occupation = occupationInput.text.toString().trim()


        if (name.isEmpty() || dob.isEmpty() || cccd.isEmpty() || phone.isEmpty() || email.isEmpty()) {
            Toast.makeText(this, "Please fill all required fields", Toast.LENGTH_SHORT).show()
            return
        }

        val tenantData = hashMapOf(
            "uid" to user.uid,
            "name" to name,
            "dob" to dob,
            "gender" to gender,
            "cccd" to cccd,
            "phone" to phone,
            "email" to email,
            "permanentAddress" to permanentAddress,
            "temporaryAddress" to tempAddress,
            "currentAddress" to currentAddress,
            "occupation" to occupation,
            "roomId" to roomId,
            "roomName" to roomName,
            "timestamp" to System.currentTimeMillis()
        )

        db.collection("tenant_forms").document(user.uid)
            .set(tenantData)
            .addOnSuccessListener {
                Toast.makeText(this, "Form submitted successfully", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Failed to submit: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }
    private fun loadUserRoom() {

        val user = auth.currentUser ?: return

        db.collection("users")
            .document(user.uid)
            .get()
            .addOnSuccessListener { doc ->

                roomId = doc.getString("roomId") ?: ""

                if (roomId.isNotEmpty()) {

                    db.collection("rooms")
                        .document(roomId)
                        .get()
                        .addOnSuccessListener { roomDoc ->
                            roomName = roomDoc.getString("roomNumber") ?: ""
                        }
                }
            }
    }
}