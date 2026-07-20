package com.example.fyp

data class NotifyItem(
    var id: String = "",
    val type: String = "",
    val roomId: String = "",
    val tenantId: String = "",
    val status: String = "",
    val imageBase64: String = "",
    val message: String = ""
)