    package com.example.fyp

    import android.os.Bundle
    import android.widget.*
    import androidx.appcompat.app.AppCompatActivity
    import com.google.firebase.auth.FirebaseAuth
    import com.google.firebase.firestore.FirebaseFirestore

    class CreateRoom : AppCompatActivity() {

        private lateinit var db: FirebaseFirestore
        private lateinit var auth: FirebaseAuth

        override fun onCreate(savedInstanceState: Bundle?) {
            super.onCreate(savedInstanceState)
            setContentView(R.layout.activity_create_room)

            db = FirebaseFirestore.getInstance()
            auth = FirebaseAuth.getInstance()

            val roomNumberInput = findViewById<EditText>(R.id.roomNumberInput)
            val priceInput = findViewById<EditText>(R.id.priceInput)
            val addressInput = findViewById<EditText>(R.id.addressInput)
            val saveBtn = findViewById<Button>(R.id.saveRoomBtn)
            val maxPeopleInput = findViewById<EditText>(R.id.maxPeopleInput)



            saveBtn.setOnClickListener {

                val roomNumber = roomNumberInput.text.toString().trim()
                val priceText = priceInput.text.toString().trim()
                val address = addressInput.text.toString().trim()

                if (roomNumber.isEmpty() || priceText.isEmpty() || address.isEmpty()) {
                    toast("Please fill all fields")
                    return@setOnClickListener
                }

                val price = priceText.toLongOrNull()
                if (price == null) {
                    toast("Invalid price")
                    return@setOnClickListener
                }

                val user = auth.currentUser
                if (user == null) {
                    toast("User not logged in")
                    return@setOnClickListener
                }
                val maxPeople = maxPeopleInput.text.toString().toIntOrNull() ?: 0
                if (maxPeople <= 0) {
                    toast("Max people must be > 0")
                    return@setOnClickListener
                }

                saveBtn.isEnabled = false
                saveBtn.text = "Creating..."

                db.collection("rooms")
                    val roomRef = db.collection("rooms").document()

                    val room = hashMapOf("address" to address,
                    "roomId" to roomRef.id,
                    "roomNumber" to roomNumber,
                    "price" to price,
                    "ownerId" to user.uid,
                    "maxPeople" to maxPeople,
                    "currentPeople" to 0
                    )

                    roomRef.set(room)
                    .addOnSuccessListener {
                        toast("Room created!")
                        finish()
                        }
                    .addOnFailureListener {
                        toast("Failed: ${it.message}")
                        saveBtn.isEnabled = true
                        saveBtn.text = "Create Room"
                    }

            }
        }

        private fun toast(msg: String) {
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
        }
    }