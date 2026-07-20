package com.example.fyp

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class OwnerBilling : AppCompatActivity() {

    private lateinit var spRoom: Spinner
    private lateinit var spDate: Spinner
    private lateinit var edtElectricPrice: EditText
    private lateinit var edtWaterPrice: EditText
    private lateinit var edtHouseFee: EditText
    private lateinit var tvElectricValue: TextView
    private lateinit var tvWaterValue: TextView
    private lateinit var tvTotal: TextView
    private lateinit var btnSend: Button
    private lateinit var btnBack: Button

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private val roomList = ArrayList<String>()
    private val roomIdList = ArrayList<String>()

    private val monthList = ArrayList<String>()
    private val billMap = HashMap<String, Pair<Double, Double>>() // month -> (electric, water)

    private var selectedRoomId = ""
    private var selectedMonth = ""

    private var electricValue = 0.0
    private var waterValue = 0.0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_owner_billing)

        // bind view
        spRoom = findViewById(R.id.spRoom)
        spDate = findViewById(R.id.spDate)
        edtElectricPrice = findViewById(R.id.edtElectricPrice)
        edtWaterPrice = findViewById(R.id.edtWaterPrice)
        edtHouseFee = findViewById(R.id.edtHouseFee)
        tvElectricValue = findViewById(R.id.tvElectricValue)
        tvWaterValue = findViewById(R.id.tvWaterValue)
        tvTotal = findViewById(R.id.tvTotal)
        btnSend = findViewById(R.id.btnSend)
        btnBack = findViewById(R.id.btnBack)

        loadRooms()
        setupRealtimeCalculation()

        btnSend.setOnClickListener {
            sendBill()
        }
        btnBack.setOnClickListener {
            finish()
        }
    }


    private fun loadRooms() {
        val ownerId = auth.currentUser!!.uid

        db.collection("rooms")
            .whereEqualTo("ownerId", ownerId)
            .get()
            .addOnSuccessListener { snapshot ->

                roomList.clear()
                roomIdList.clear()

                for (doc in snapshot) {
                    roomList.add(doc.getString("roomNumber") ?: "Room")
                    roomIdList.add(doc.id)
                }

                val adapter = ArrayAdapter(
                    this,
                    android.R.layout.simple_spinner_dropdown_item,
                    roomList
                )

                spRoom.adapter = adapter

                spRoom.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                    override fun onItemSelected(parent: AdapterView<*>, view: android.view.View?, position: Int, id: Long) {
                        selectedRoomId = roomIdList[position]
                        loadMonths(selectedRoomId)
                    }

                    override fun onNothingSelected(parent: AdapterView<*>) {}
                }
            }
    }

    private fun loadMonths(roomId: String) {

        db.collection("bills")
            .whereEqualTo("roomId", roomId)
            .get()
            .addOnSuccessListener { snapshot ->

                monthList.clear()
                billMap.clear()

                for (doc in snapshot) {
                    val month = doc.getString("month") ?: continue

                    val electric = doc.getLong("electric")?.toDouble() ?: 0.0
                    val water = doc.getLong("water")?.toDouble() ?: 0.0

                    monthList.add(month)
                    billMap[month] = Pair(electric, water)
                }

                val adapter = ArrayAdapter(
                    this,
                    android.R.layout.simple_spinner_dropdown_item,
                    monthList
                )

                spDate.adapter = adapter

                spDate.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                    override fun onItemSelected(parent: AdapterView<*>, view: android.view.View?, position: Int, id: Long) {

                        val month = monthList[position]
                        selectedMonth = month

                        val data = billMap[month]

                        if (data != null) {
                            electricValue = data.first
                            waterValue = data.second

                            tvElectricValue.text = "$electricValue kWh"
                            tvWaterValue.text = "$waterValue m³"

                            calculateTotal()
                        }
                    }

                    override fun onNothingSelected(parent: AdapterView<*>) {}
                }
            }
    }

    private fun setupRealtimeCalculation() {

        val watcher = object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                calculateTotal()
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        }

        edtElectricPrice.addTextChangedListener(watcher)
        edtWaterPrice.addTextChangedListener(watcher)
        edtHouseFee.addTextChangedListener(watcher)
    }


    private fun calculateTotal() {

        val electricPrice = edtElectricPrice.text.toString().toDoubleOrNull() ?: 0.0
        val waterPrice = edtWaterPrice.text.toString().toDoubleOrNull() ?: 0.0
        val houseFee = edtHouseFee.text.toString().toDoubleOrNull() ?: 0.0

        val total =
            (electricPrice * electricValue) +
                    (waterPrice * waterValue) +
                    houseFee

        tvTotal.text = String.format("%,.0f VND", total)
    }

    private fun sendBill() {
        val electricPrice = edtElectricPrice.text.toString().toDoubleOrNull()
        val waterPrice = edtWaterPrice.text.toString().toDoubleOrNull()
        val houseFee = edtHouseFee.text.toString().toDoubleOrNull() ?: 0.0
        if (electricPrice == null || electricPrice <= 0) {
            toast("Please fill in all fields")
            return
        }

        if (waterPrice == null || waterPrice <= 0) {
            toast("Please fill in all fields")
            return
        }


        if (selectedRoomId.isEmpty()) {
            toast("Please select room")
            return
        }

        if (selectedMonth.isEmpty()) {
            toast("Please select month")
            return
        }


        val total =
            (electricPrice * electricValue) +
                    (waterPrice * waterValue) +
                    houseFee

        val data = hashMapOf(
            "roomId" to selectedRoomId,
            "month" to selectedMonth,

            "electric" to electricValue,
            "water" to waterValue,

            "electricPrice" to electricPrice,
            "waterPrice" to waterPrice,

            "houseFee" to houseFee,
            "total" to total,

            "timestamp" to System.currentTimeMillis()
        )

        db.collection("bills_final")
            .add(data)
            .addOnSuccessListener {
                toast("Bill has sent to tenant")
            }
            .addOnFailureListener {
                toast("Error: ${it.message}")
            }
    }

    private fun toast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }
}