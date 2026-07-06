package com.example.sharemate.data.entity

data class SpaceEntity(
    val id: Long = 0,
    val name: String = "",
    val numberOfPeople: Int = 0,
    val currencyCode: String = "INR",
    val currencySymbol: String = "₹",
    val createdAt: Long = System.currentTimeMillis(),
    val userId: String = "",                          // legacy — kept for compat
    val ownerUserId: String = "",                     // creator of this space
    val memberUserIds: List<String> = emptyList(),    // all participant UIDs
    val adminUserIds: List<String> = emptyList()      // UIDs with admin privileges
)
