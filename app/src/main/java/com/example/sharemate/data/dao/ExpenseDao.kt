package com.example.sharemate.data.dao

import androidx.room.*
import com.example.sharemate.data.entity.ExpenseEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpenseDao {
    @Query("SELECT * FROM expenses ORDER BY createdAt DESC")
    fun getAllExpenses(): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses WHERE paidById = :memberId ORDER BY createdAt DESC")
    fun getExpensesPaidByMember(memberId: Long): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses WHERE paidForId = :memberId ORDER BY createdAt DESC")
    fun getExpensesReceivedByMember(memberId: Long): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses WHERE (paidById = :member1Id AND paidForId = :member2Id) OR (paidById = :member2Id AND paidForId = :member1Id) ORDER BY createdAt DESC")
    fun getExpensesBetweenMembers(member1Id: Long, member2Id: Long): Flow<List<ExpenseEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: ExpenseEntity): Long

    @Delete
    suspend fun deleteExpense(expense: ExpenseEntity)

    @Query("DELETE FROM expenses WHERE id = :expenseId")
    suspend fun deleteExpenseById(expenseId: Long)

    @Query("DELETE FROM expenses")
    suspend fun deleteAllExpenses()

    @Query("UPDATE expenses SET description = :description, amount = :amount WHERE id = :expenseId")
    suspend fun updateExpenseDetails(expenseId: Long, description: String, amount: Double)
    @Update
    suspend fun updateExpense(expense: ExpenseEntity)
}
