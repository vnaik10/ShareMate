import com.example.sharemate.data.dao.ExpenseDao
import com.example.sharemate.data.dao.MemberDao
import com.example.sharemate.data.dao.SpaceDao
import com.example.sharemate.data.entity.ExpenseEntity
import com.example.sharemate.data.dao.PaymentTransactionDao
import com.example.sharemate.data.entity.MemberEntity
import com.example.sharemate.data.entity.PaymentTransactionEntity
import com.example.sharemate.data.entity.SpaceEntity
import kotlinx.coroutines.flow.Flow


class ExpenseRepository(
    private val spaceDao: SpaceDao,
    private val memberDao: MemberDao,
    private val expenseDao: ExpenseDao,
    private val paymentTransactionDao: PaymentTransactionDao
) {
    // Spaces
    fun getAllSpaces(): Flow<List<SpaceEntity>> = spaceDao.getAllSpaces()
    suspend fun getSpaceById(spaceId: Long): SpaceEntity? = spaceDao.getSpaceById(spaceId)
    suspend fun insertSpace(space: SpaceEntity): Long = spaceDao.insertSpace(space)
    suspend fun deleteSpace(space: SpaceEntity) = spaceDao.deleteSpace(space)
    suspend fun updateSpace(spaceId: Long, name: String, numberOfPeople: Int) =
    spaceDao.updateSpace(spaceId, name, numberOfPeople)
    suspend fun getSpaceNameById(spaceId: Long): String? = spaceDao.getSpaceNameById(spaceId)

    // Members
    fun getAllMembers(): Flow<List<MemberEntity>> = memberDao.getAllMembers()
    fun getMembersBySpace(spaceId: Long): Flow<List<MemberEntity>> = memberDao.getMembersBySpace(spaceId)
    suspend fun insertMember(member: MemberEntity): Long = memberDao.insertMember(member)
    suspend fun insertMembers(members: List<MemberEntity>) = memberDao.insertMembers(members)
    suspend fun deleteMember(member: MemberEntity) = memberDao.deleteMember(member)
    suspend fun updateMemberName(memberId: Long, newName: String) = memberDao.updateMemberName(memberId, newName)
    suspend fun getMemberCountInSpace(spaceId: Long): Int = memberDao.getMemberCountInSpace(spaceId)

    // Expenses
    fun getAllExpenses(): Flow<List<ExpenseEntity>> = expenseDao.getAllExpenses()
    fun getExpensesPaidByMember(memberId: Long): Flow<List<ExpenseEntity>> = expenseDao.getExpensesPaidByMember(memberId)
    suspend fun insertExpense(expense: ExpenseEntity): Long = expenseDao.insertExpense(expense)
    suspend fun deleteExpense(expense: ExpenseEntity) = expenseDao.deleteExpense(expense)
    suspend fun updateExpense(expense: ExpenseEntity) = expenseDao.updateExpense(expense)
    suspend fun updateExpenseDetails(expenseId: Long, description: String, amount: Double) =
        expenseDao.updateExpenseDetails(expenseId, description, amount)

    // ADD: Payment Transaction Methods
    fun getPaymentsForSpace(spaceId: Long): Flow<List<PaymentTransactionEntity>> =
        paymentTransactionDao.getPaymentsForSpace(spaceId)

    fun getPaymentsForMember(memberId: Long): Flow<List<PaymentTransactionEntity>> =
        paymentTransactionDao.getPaymentsForMember(memberId)

    suspend fun insertPayment(payment: PaymentTransactionEntity): Long =
        paymentTransactionDao.insertPayment(payment)

    suspend fun deletePayment(payment: PaymentTransactionEntity) =
        paymentTransactionDao.deletePayment(payment)

    suspend fun deletePaymentById(paymentId: Long) =
        paymentTransactionDao.deletePaymentById(paymentId)


}