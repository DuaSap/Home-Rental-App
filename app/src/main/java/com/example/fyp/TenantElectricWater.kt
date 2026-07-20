package com.example.fyp

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class TenantElectricWater : AppCompatActivity() {

    private lateinit var tvRoomId: TextView
    private lateinit var tvDate: TextView
    private lateinit var tvElectric: TextView
    private lateinit var tvWater: TextView
    private lateinit var imgElectric: ImageView
    private lateinit var imgWater: ImageView
    private lateinit var backBtn: Button
    private lateinit var tvRoom: TextView

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_tenant_electric_water)

        tvRoomId = findViewById(R.id.tvRoomId)
        tvDate = findViewById(R.id.tvDate)
        tvElectric = findViewById(R.id.tvElectric)
        tvWater = findViewById(R.id.tvWater)
        imgElectric = findViewById(R.id.imgElectric)
        imgWater = findViewById(R.id.imgWater)
        backBtn = findViewById(R.id.backBtn)
        tvRoom = findViewById(R.id.tvRoom)

        backBtn.setOnClickListener { finish() }

        loadUserRoom()
    }

    private fun loadUserRoom() {

        val user = auth.currentUser ?: return

        db.collection("users")
            .document(user.uid)
            .get()
            .addOnSuccessListener {

                val roomId = it.getString("roomId") ?: ""

                if (roomId.isEmpty()) {
                    toast("Don't have a room")
                    return@addOnSuccessListener
                }

                tvRoomId.text = "ID: $roomId"


                loadBill(roomId)
                db.collection("rooms")
                    .document(roomId)
                    .get()
                    .addOnSuccessListener { roomDoc ->

                        val roomName = roomDoc.getString("roomNumber") ?: "Room"
                        tvRoom.text = "Room: $roomName"
                    }
            }

    }

    private fun loadBill(roomId: String) {

        db.collection("bills")
            .whereEqualTo("roomId", roomId)
            .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .limit(1)
            .addSnapshotListener { snapshot, _ ->

                if (snapshot == null || snapshot.isEmpty) {
                    toast("Don't have data")
                    return@addSnapshotListener
                }

                val doc = snapshot.documents[0]

                val electric = doc.getLong("electric") ?: 0
                val water = doc.getLong("water") ?: 0
                val date = doc.getString("month") ?: ""

                val electricBase64 = doc.getString("electricImage") ?: ""
                val waterBase64 = doc.getString("waterImage") ?: ""

                tvElectric.text = "$electric kWh"
                tvWater.text = "$water m³"
                tvDate.text = date

                if (electricBase64.isNotEmpty()) {
                    val bmpElectric = base64ToBitmap(electricBase64)
                    if (bmpElectric != null) {
                        imgElectric.setImageBitmap(bmpElectric)
                    }
                }

                if (waterBase64.isNotEmpty()) {
                    val bmpWater = base64ToBitmap(waterBase64)
                    if (bmpWater != null) {
                        imgWater.setImageBitmap(bmpWater)
                    }
                }
            }
    }

    private fun base64ToBitmap(base64: String): Bitmap? {
        return try {
            val clean = if (base64.contains(",")) base64.substringAfter(",") else base64
            val bytes = android.util.Base64.decode(clean, android.util.Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (e: Exception) {
            null
        }
    }

    private fun toast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }
}