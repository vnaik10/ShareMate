package com.example.sharemate.data.dao
import androidx.room.*
import com.example.sharemate.data.entity.PaymentTransactionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PaymentTransactionDao {
    @Query("SELECT * FROM payment_transactions WHERE spaceId = :spaceId ORDER BY paidAt DESC")
    fun getPaymentsForSpace(spaceId: Long): Flow<List<PaymentTransactionEntity>>

    @Query("SELECT * FROM payment_transactions WHERE fromMemberId = :memberId OR toMemberId = :memberId ORDER BY paidAt DESC")
    fun getPaymentsForMember(memberId: Long): Flow<List<PaymentTransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayment(payment: PaymentTransactionEntity): Long

    @Delete
    suspend fun deletePayment(payment: PaymentTransactionEntity)

    @Query("DELETE FROM payment_transactions WHERE id = :paymentId")
    suspend fun deletePaymentById(paymentId: Long)

    @Query("DELETE FROM payment_transactions WHERE spaceId = :spaceId")
    suspend fun deleteAllPaymentsForSpace(spaceId: Long)
}
