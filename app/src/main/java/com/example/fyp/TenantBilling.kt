package com.example.fyp

import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import java.text.NumberFormat
import java.util.*

class TenantBilling : AppCompatActivity() {

    private lateinit var roomName: TextView
    private lateinit var roomIdText: TextView
    private lateinit var tvDate: TextView
    private lateinit var tvElectricWater: TextView
    private lateinit var tvHouseFee: TextView
    private lateinit var tvTotal: TextView
    private lateinit var btnBack: Button

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_tenant_billing)

        roomName = findViewById(R.id.roomName)
        roomIdText = findViewById(R.id.roomIdText)
        tvDate = findViewById(R.id.tvDate)
        tvElectricWater = findViewById(R.id.tvElectricWater)
        tvHouseFee = findViewById(R.id.tvHouseFee)
        tvTotal = findViewById(R.id.tvTotal)
        btnBack = findViewById(R.id.btnBack)

        btnBack.setOnClickListener { finish() }

        loadUserInfo()
    }

    private fun loadUserInfo() {

        val user = auth.currentUser ?: return

        db.collection("users")
            .document(user.uid)
            .get()
            .addOnSuccessListener {

                val roomId = it.getString("roomId") ?: ""
                val room = it.getString("roomName") ?: "Room"

                if (roomId.isEmpty()) {
                    toast("Don't have room")
                    return@addOnSuccessListener
                }

                roomName.text = "Room: $room"
                roomIdText.text = "ID: $roomId"

                loadBill(roomId)
            }
    }

    private fun loadBill(roomId: String) {

        db.collection("bills_final")
            .whereEqualTo("roomId", roomId)
            .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .limit(1)
            .get(Source.SERVER)
            .addOnSuccessListener { snapshot ->

                if (snapshot.isEmpty) {
                    toast("Don't have bill")
                    return@addOnSuccessListener
                }

                val doc = snapshot.documents[0]

                val month = doc.getString("month") ?: "--"
                val electric = doc.getDouble("electric") ?: 0.0
                val water = doc.getDouble("water") ?: 0.0

                val electricPrice = doc.getDouble("electricPrice") ?: 0.0
                val waterPrice = doc.getDouble("waterPrice") ?: 0.0

                val houseFee = doc.getDouble("houseFee") ?: 0.0
                val total = doc.getDouble("total") ?: 0.0

                val electricWaterTotal =
                    (electric * electricPrice) + (water * waterPrice)

                tvDate.text = month
                tvElectricWater.text = String.format("%,.0f VND", electricWaterTotal).replace(",", ".")
                tvHouseFee.text = String.format("%,.0f VND", houseFee).replace(",", ".")
                tvTotal.text = String.format("%,.0f VND", total).replace(",", ".")
            }
    }

    private fun toast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }
}