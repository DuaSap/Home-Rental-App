package com.example.fyp

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import android.provider.MediaStore
import android.util.Base64
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.io.ByteArrayOutputStream

class ReportIssue : AppCompatActivity() {

    private lateinit var imageView: ImageView
    private lateinit var edtDescription: EditText
    private lateinit var btnSend: LinearLayout
    private lateinit var btnBack: LinearLayout
    private lateinit var roomNameTv: TextView
    private lateinit var roomIdTv: TextView


    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private var imageBitmap: Bitmap? = null
    private val CAMERA_REQUEST = 100
    private val GALLERY_REQUEST = 101

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_report_issue)

        imageView = findViewById(R.id.imageView)
        edtDescription = findViewById(R.id.edtDescription)
        btnSend = findViewById(R.id.btnSend)
        btnBack = findViewById(R.id.btnBack)
        roomNameTv = findViewById(R.id.roomName)
        roomIdTv = findViewById(R.id.roomId)


        loadRoomInfo()

        // Click image to choose camera/gallery
        imageView.setOnClickListener {
            showImageOptions()
        }

        // Send report
        btnSend.setOnClickListener {
            submitReport()
        }

        // Back
        btnBack.setOnClickListener {
            finish()
        }
    }

    private fun showImageOptions() {
        val options = arrayOf("Camera", "Gallery")
        val builder = android.app.AlertDialog.Builder(this)
        builder.setTitle("Choose Image")
        builder.setItems(options) { _, which ->
            when (which) {
                0 -> openCamera()
                1 -> openGallery()
            }
        }
        builder.show()
    }

    private fun openCamera() {
        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        startActivityForResult(intent, CAMERA_REQUEST)
    }

    private fun openGallery() {
        val intent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
        startActivityForResult(intent, GALLERY_REQUEST)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode == Activity.RESULT_OK) {
            when (requestCode) {
                CAMERA_REQUEST -> {
                    val bitmap = data?.extras?.get("data") as? Bitmap
                    bitmap?.let {
                        imageBitmap = resizeBitmap(it, 800) // resize để giảm dung lượng
                        imageView.setImageBitmap(imageBitmap)
                    }
                }
                GALLERY_REQUEST -> {
                    val uri = data?.data
                    uri?.let {
                        val stream = contentResolver.openInputStream(it)
                        val bitmap = BitmapFactory.decodeStream(stream)
                        imageBitmap = resizeBitmap(bitmap, 800)
                        imageView.setImageBitmap(imageBitmap)
                    }
                }
            }
        }
    }

    private fun resizeBitmap(bitmap: Bitmap, maxSize: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        val ratio = width.toFloat() / height.toFloat()
        val newWidth: Int
        val newHeight: Int
        if (ratio > 1) {
            newWidth = maxSize
            newHeight = (maxSize / ratio).toInt()
        } else {
            newHeight = maxSize
            newWidth = (maxSize * ratio).toInt()
        }
        return Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true)
    }

    private fun submitReport() {
        val user = auth.currentUser ?: run {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show()
            return
        }

        val description = edtDescription.text.toString().trim()
        if (description.isEmpty()) {
            Toast.makeText(this, "Please enter issue description", Toast.LENGTH_SHORT).show()
            return
        }

        // Convert bitmap to Base64 string
        val imageBase64 = imageBitmap?.let {
            val baos = ByteArrayOutputStream()
            it.compress(Bitmap.CompressFormat.JPEG, 70, baos)
            val bytes = baos.toByteArray()
            Base64.encodeToString(bytes, Base64.DEFAULT)
        }

        val reportData = hashMapOf(
            "uid" to user.uid,
            "roomName" to roomNameTv.text.toString(),
            "roomId" to roomIdTv.text.toString(),
            "description" to description,
            "imageBase64" to imageBase64,
            "status" to "pending",
            "timestamp" to System.currentTimeMillis()
        )

        db.collection("tenant_reports").add(reportData)
            .addOnSuccessListener {
                Toast.makeText(this, "Report submitted successfully", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Failed to submit report: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }
    private fun loadRoomInfo() {
        val user = auth.currentUser ?: return

        db.collection("users")
            .document(user.uid)
            .get()
            .addOnSuccessListener { userDoc ->

                val roomId = userDoc.getString("roomId")

                if (roomId.isNullOrEmpty()) {
                    roomIdTv.text = "Room ID: N/A"
                    roomNameTv.text = "Room: Not assigned"
                    return@addOnSuccessListener
                }

                roomIdTv.text = "Room ID: $roomId"

                db.collection("rooms")
                    .document(roomId)
                    .get()
                    .addOnSuccessListener { roomDoc ->

                        val roomName = roomDoc.getString("roomNumber") ?: "Unknown"

                        roomNameTv.text = "Room: $roomName"
                    }
            }
    }
}