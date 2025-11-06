package com.example.sharemate.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "spaces")
data class SpaceEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val numberOfPeople: Int,
    val currencyCode: String = "INR",
    val currencySymbol: String = "₹",
    val createdAt: Long = System.currentTimeMillis()
)
