package com.example.sharemate.data.models

data class Expense(
    val id: Long,
    val description: String,
    val amount: Double,
    val paidBy: String,
    val paidFor: String,
    val isSettled: Boolean = false
)


data class Balance(
    val name: String,
    val amount: Double
)

data class PairwiseBreakdown(
    val person1: String,
    val person2: String,
    val person1PaidForPerson2: List<Expense>,
    val person2PaidForPerson1: List<Expense>,
    val netBalance: Double
)

data class Settlement(
    val from: String,
    val to: String,
    val amount: Double,
    val fromMemberId: Long? = null,
    val toMemberId: Long? = null
)
