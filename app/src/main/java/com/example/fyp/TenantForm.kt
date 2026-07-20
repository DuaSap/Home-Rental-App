package com.example.fyp

data class TenantForm(
    val id: String = "",
    val name: String = "",
    val roomName: String = "",
    val cccd: String = "",
    val rawData: Map<String, Any> = hashMapOf()
)