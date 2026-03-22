package com.example.sharemate.data.entity

data class SpaceEntity(
    val id: Long = 0,
    val name: String = "",
    val numberOfPeople: Int = 0,
    val currencyCode: String = "INR",
    val currencySymbol: String = "₹",
    val createdAt: Long = System.currentTimeMillis(),
    val userId: String = ""
)
