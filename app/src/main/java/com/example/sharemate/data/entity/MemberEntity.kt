package com.example.sharemate.data.entity

data class MemberEntity(
    val id: Long = 0,
    val name: String = "",
    val spaceId: Long = 0,
    val userId: String? = null,
    val avatarUrl: String = "",
    val createdAt: Long = System.currentTimeMillis()
)