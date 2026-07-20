package com.example.fyp

data class Room(
    val roomId: String = "",
    val roomNumber: String = "",
    val ownerId: String = "",
    val price: Long = 0,
    val address: String = "",
    var maxPeople: Int = 0,
    var currentPeople: Int = 0,
    val tenants: List<String> = emptyList()
)