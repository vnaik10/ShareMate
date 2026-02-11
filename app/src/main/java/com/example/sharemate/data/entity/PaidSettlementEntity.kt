package com.example.sharemate.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "paid_settlements")
data class Settlement(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val spaceId: Long,
    val fromMemberId: Long,
    val toMemberId: Long,
    val amount: Double,
    val paidAt: Long = System.currentTimeMillis()
)
