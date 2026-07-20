package com.example.fyp

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.firestore.FirebaseFirestore

class ReportedIssue : AppCompatActivity() {

    private lateinit var recycler: RecyclerView
    private lateinit var adapter: ReportsAdapter
    private val list = ArrayList<NotifyItem>()


    private val db = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_owner_notify) // dùng lại layout cũng được

        recycler = findViewById(R.id.notifyRecycler)
        val backBtn = findViewById<Button>(R.id.backBtn)

        val roomId = intent.getStringExtra("roomId") ?: ""


        adapter = ReportsAdapter(
            list,
            onAccept = { acceptReport(it) },
            onReject = { rejectReport(it) }
        )

        recycler.layoutManager = LinearLayoutManager(this)
        recycler.adapter = adapter

        backBtn.setOnClickListener {
            finish()
        }

        loadReports()
    }

    private fun loadReports() {

        db.collection("tenant_reports")
            .whereEqualTo("status", "pending")
            .addSnapshotListener { snapshot, error ->

                if (error != null) {
                    Toast.makeText(this, error.message, Toast.LENGTH_SHORT).show()
                    return@addSnapshotListener
                }

                list.clear()

                snapshot?.forEach { doc ->

                    list.add(
                        NotifyItem(
                            id = doc.id,
                            type = "report",
                            roomId = doc.getString("roomId") ?: "",
                            tenantId = doc.getString("uid") ?: "",
                            message = doc.getString("description") ?: "",
                            imageBase64 = doc.getString("imageBase64") ?: ""
                        )
                    )
                }

                adapter.notifyDataSetChanged()
            }
    }
    private fun acceptReport(item: NotifyItem) {

        db.collection("tenant_reports")
            .document(item.id)
            .update("status", "accepted")
            .addOnSuccessListener {
                Toast.makeText(this, "Accepted", Toast.LENGTH_SHORT).show()
                val index = list.indexOfFirst { it.id == item.id }
                if (index != -1) {
                    list.removeAt(index)
                    adapter.notifyItemRemoved(index)
                }
            }
    }

    private fun rejectReport(item: NotifyItem) {

        db.collection("tenant_reports")
            .document(item.id)
            .update("status", "rejected")
            .addOnSuccessListener {
                Toast.makeText(this, "Rejected", Toast.LENGTH_SHORT).show()
                val index = list.indexOfFirst { it.id == item.id }
                if (index != -1) {
                    list.removeAt(index)
                    adapter.notifyItemRemoved(index)
                }
            }
    }

    private fun toast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }
}