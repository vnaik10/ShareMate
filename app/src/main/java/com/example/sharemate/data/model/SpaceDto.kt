package com.example.sharemate.data.model

data class SpaceDto(
    val name: String,
    val numberOfPeople: Int,
    val currencyCode: String,
    val currencySymbol: String,
    val members: List<MemberDto>,
    val expenses: List<ExpenseDto>
)

data class MemberDto(
    val originalId: Long, // Used for mapping relationships during import
    val name: String
)

data class ExpenseDto(
    val description: String,
    val amount: Double,
    val originalPaidById: Long,
    val originalPaidForId: Long
)
