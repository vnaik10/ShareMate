package com.example.sharemate.data.entity

data class ExpenseEntity(
    val id: Long = 0,
    val description: String = "",
    val amount: Double = 0.0,
    val paidById: Long = 0,
    val paidForId: Long = 0,
    val spaceId: Long = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val isSettled: Boolean = false
)
