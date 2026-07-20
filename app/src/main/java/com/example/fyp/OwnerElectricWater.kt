package com.example.fyp

import android.app.DatePickerDialog
import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.util.*

class OwnerElectricWater : AppCompatActivity() {

    private lateinit var spRoom: Spinner
    private lateinit var tvDate: TextView
    private lateinit var edtElectric: EditText
    private lateinit var edtWater: EditText
    private lateinit var btnSend: Button
    private lateinit var backBtn: Button

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private val roomList = ArrayList<String>()
    private val roomIdList = ArrayList<String>()

    private var selectedRoomId = ""
    private var selectedDate = ""

    private lateinit var imgElectric: ImageView
    private lateinit var imgWater: ImageView
    private lateinit var btnCaptureElectric: Button
    private lateinit var btnCaptureWater: Button
    private var electricBitmap: Bitmap? = null
    private var waterBitmap: Bitmap? = null

    private val REQUEST_ELECTRIC = 1
    private val REQUEST_WATER = 2

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_owner_electric_water)


        spRoom = findViewById(R.id.spRoom)
        tvDate = findViewById(R.id.tvDate)
        edtElectric = findViewById(R.id.edtElectric)
        edtWater = findViewById(R.id.edtWater)
        btnSend = findViewById(R.id.btnSend)
        backBtn = findViewById(R.id.backBtn)

        loadRooms()
        setupDatePicker()

        backBtn.setOnClickListener {
            finish()
        }

        btnSend.setOnClickListener {
            saveBill()
        }
        imgElectric = findViewById(R.id.imgElectric)
        imgWater = findViewById(R.id.imgWater)
        btnCaptureElectric = findViewById(R.id.btnCaptureElectric)
        btnCaptureWater = findViewById(R.id.btnCaptureWater)

        btnCaptureElectric.setOnClickListener {
            openCamera(REQUEST_ELECTRIC)
        }

        btnCaptureWater.setOnClickListener {
            openCamera(REQUEST_WATER)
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
                    val roomName = doc.getString("roomNumber") ?: "Room"
                    val roomId = doc.id

                    roomList.add(roomName)
                    roomIdList.add(roomId)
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
                    }

                    override fun onNothingSelected(parent: AdapterView<*>) {}
                }
            }
    }

    private fun setupDatePicker() {
        tvDate.setOnClickListener {

            val calendar = Calendar.getInstance()

            val dialog = DatePickerDialog(
                this,
                { _, year, month, day ->

                    val monthStr = String.format("%02d", month + 1)
                    val dayStr = String.format("%02d", day)

                    selectedDate = "$year-$monthStr-$dayStr"
                    tvDate.text = selectedDate
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            )

            dialog.show()
        }
    }
    private fun bitmapToBase64(bitmap: Bitmap): String {
        val baos = java.io.ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 40, baos)
        val bytes = baos.toByteArray()
        return android.util.Base64.encodeToString(bytes, android.util.Base64.DEFAULT)
    }

    private fun saveBill() {

        val electric = edtElectric.text.toString().trim()
        val water = edtWater.text.toString().trim()

        if (selectedRoomId.isEmpty()) {
            toast("{Please select room}")
            return
        }

        if (selectedDate.isEmpty()) {
            toast("Please select date")
            return
        }

        if (electric.isEmpty() || water.isEmpty()) {
            toast("Please input all fields")
            return
        }

        if (electricBitmap == null || waterBitmap == null) {
            toast("Please take pictures")
            return
        }

        val electricBase64 = bitmapToBase64(electricBitmap!!)
        val waterBase64 = bitmapToBase64(waterBitmap!!)
        val monthStr = selectedDate.substring(0, 7)

        val data = hashMapOf(
            "roomId" to selectedRoomId,
            "electric" to electric.toLong(),
            "water" to water.toLong(),
            "electricImage" to electricBase64,
            "waterImage" to waterBase64,
            "month" to monthStr,
            "timestamp" to System.currentTimeMillis()
        )

        db.collection("bills")
            .add(data)
            .addOnSuccessListener {
                toast("Sent to tenant")

                // reset
                edtElectric.setText("")
                edtWater.setText("")
                tvDate.text = "Choose Date"
                selectedDate = ""
                electricBitmap = null
                waterBitmap = null
            }
            .addOnFailureListener {
                toast("Error: ${it.message}")
            }
    }
    private fun openCamera(requestCode: Int) {
        val intent = Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE)
        startActivityForResult(intent, requestCode)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (resultCode == RESULT_OK) {
            val image = data?.extras?.get("data") as? Bitmap

            if (image != null) {
                when (requestCode) {
                    REQUEST_ELECTRIC -> {
                        imgElectric.setImageBitmap(image)
                        electricBitmap = image
                    }

                    REQUEST_WATER -> {
                        imgWater.setImageBitmap(image)
                        waterBitmap = image
                    }
                }
            }
        }
    }

    private fun toast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }
}