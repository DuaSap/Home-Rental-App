package com.example.fyp

import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class TenantForms : AppCompatActivity() {

    private lateinit var recycler: RecyclerView
    private lateinit var adapter: TenantFormAdapter
    private val list = ArrayList<TenantForm>()

    private val db = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_tenant_forms)

        recycler = findViewById(R.id.recycler)
        val btnBack = findViewById<Button>(R.id.btnBack)

        adapter = TenantFormAdapter(
            list,
            onSave = { saveForm(it) },
            onDelete = { deleteForm(it) }
        )

        recycler.layoutManager = LinearLayoutManager(this)
        recycler.adapter = adapter

        btnBack.setOnClickListener { finish() }

        loadForms()
    }

    private fun loadForms() {

        val ownerId = FirebaseAuth.getInstance().currentUser?.uid ?: return

        db.collection("rooms")
            .whereEqualTo("ownerId", ownerId)
            .get()
            .addOnSuccessListener { roomSnapshot ->

                val roomIds = roomSnapshot.map { it.id }

                if (roomIds.isEmpty()) return@addOnSuccessListener

                db.collection("tenant_forms")
                    .whereIn("roomId", roomIds)
                    .addSnapshotListener { snapshot, error ->

                        if (error != null) {
                            Toast.makeText(this, error.message, Toast.LENGTH_SHORT).show()
                            return@addSnapshotListener
                        }

                        list.clear()

                        snapshot?.forEach { doc ->
                            list.add(
                                TenantForm(
                                    id = doc.id,
                                    name = doc.getString("name") ?: "",
                                    roomName = doc.getString("roomName") ?: "",
                                    cccd = doc.getString("cccd") ?: "",
                                    rawData = doc.data
                                )
                            )
                        }

                        adapter.notifyDataSetChanged()
                    }
            }
    }

    private fun saveForm(form: TenantForm) {

        val content = """
        CỘNG HÒA XÃ HỘI CHỦ NGHĨA VIỆT NAM
        Độc lập - Tự do - Hạnh phúc
        
        ----------------------------------------
        
        PHIẾU ĐĂNG KÝ TẠM TRÚ
        
        Họ tên: ${form.rawData["name"]}
        Ngày sinh: ${form.rawData["dob"]}
        Giới tính: ${form.rawData["gender"]}
        
        CCCD: ${form.rawData["cccd"]}
        SĐT: ${form.rawData["phone"]}
        Email: ${form.rawData["email"]}
        
        Địa chỉ thường trú: ${form.rawData["permanentAddress"]}
        Địa chỉ tạm trú: ${form.rawData["temporaryAddress"]}
        Địa chỉ hiện tại: ${form.rawData["currentAddress"]}
        
        Nghề nghiệp: ${form.rawData["occupation"]}
        
        Phòng: ${form.roomName}
        
        ----------------------------------------
        Xác nhận của chủ trọ
    """.trimIndent()

        createDocFile("${form.name}_form.doc", content)
    }

    private fun deleteForm(form: TenantForm) {
        db.collection("tenant_forms")
            .document(form.id)
            .delete()
            .addOnSuccessListener {
                toast("Deleted")
            }
    }

    private fun toast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }
    private fun createDocFile(fileName: String, content: String) {

        try {
            val resolver = contentResolver

            val contentValues = android.content.ContentValues().apply {
                put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(android.provider.MediaStore.MediaColumns.MIME_TYPE, "application/msword")
                put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH, android.os.Environment.DIRECTORY_DOWNLOADS)
            }

            val uri = resolver.insert(
                android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                contentValues
            )

            uri?.let {
                val outputStream = resolver.openOutputStream(it)
                outputStream?.write(content.toByteArray())
                outputStream?.close()

                Toast.makeText(this, "Saved to Download", Toast.LENGTH_SHORT).show()
            }

        } catch (e: Exception) {
            Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

}