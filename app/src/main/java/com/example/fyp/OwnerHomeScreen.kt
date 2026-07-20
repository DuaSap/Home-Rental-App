package com.example.fyp

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class OwnerHomeScreen : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: RoomAdapter

    private val roomList = ArrayList<Room>()

    private lateinit var db: FirebaseFirestore
    private lateinit var auth: FirebaseAuth

    private lateinit var totalRooms: TextView
    private lateinit var availableRooms: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_owner_home_screen)
        val bottomNav = findViewById<com.google.android.material.bottomnavigation.BottomNavigationView>(R.id.bottomNavigation)

        bottomNav.setOnItemSelectedListener { item ->

            when (item.itemId) {

                R.id.nav_chat -> {
                    startActivity(Intent(this, OwnerChat::class.java))
                    true
                }
                R.id.nav_utilities -> {
                    startActivity(Intent(this, OwnerElectricWater::class.java))
                    true
                }
                R.id.nav_payments -> {
                    startActivity(Intent(this, OwnerBilling::class.java))
                    true
                }
                R.id.nav_profile -> {
                    startActivity(Intent(this, OwnerProfile::class.java))
                    true
                }

                else -> false
            }
        }
        val btnReports = findViewById<Button>(R.id.btnReports)
        btnReports.setOnClickListener {
            startActivity(Intent(this, ReportedIssue::class.java))
        }

        db = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()

        recyclerView = findViewById(R.id.roomRecyclerView)
        totalRooms = findViewById(R.id.totalRooms)
        availableRooms = findViewById(R.id.availableRooms)

        val addBtn = findViewById<FloatingActionButton>(R.id.addRoomBtn)

        adapter = RoomAdapter(roomList)
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        addBtn.setOnClickListener {
            startActivity(Intent(this, CreateRoom::class.java))
        }

        loadRooms()
    }

    private fun loadRooms() {

        val user = auth.currentUser ?: return

        db.collection("rooms")
            .whereEqualTo("ownerId", user.uid)
            .addSnapshotListener { snapshot, error ->

                if (error != null) return@addSnapshotListener

                roomList.clear()

                var availableCount = 0

                for (doc in snapshot!!) {

                    val room = doc.toObject(Room::class.java)

                    val roomWithId = room.copy(roomId = doc.id)

                    roomList.add(roomWithId)

                    val isAvailable = roomWithId.currentPeople < roomWithId.maxPeople
                    if (isAvailable) availableCount++
                }

                adapter.notifyDataSetChanged()

                totalRooms.text = roomList.size.toString()
                availableRooms.text = availableCount.toString()
            }
    }
}