// data/viewmodel/ExpenseViewModel.kt
package com.example.sharemate.data.viewmodel

import com.example.sharemate.data.repo.ExpenseRepository
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.sharemate.data.entity.ExpenseEntity
import kotlinx.coroutines.flow.map
import com.example.sharemate.data.entity.MemberEntity
import com.example.sharemate.data.entity.PaymentTransactionEntity
import com.example.sharemate.data.entity.SpaceEntity
import com.example.sharemate.data.model.SpaceDto
import com.example.sharemate.util.ShareManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.ExperimentalCoroutinesApi
import com.google.firebase.auth.FirebaseAuth

class ExpenseViewModel(
    private val repository: ExpenseRepository
) : ViewModel() {
    private val auth = FirebaseAuth.getInstance()
    private val _currentUserId = MutableStateFlow<String?>(auth.uid)

    init {
        auth.addAuthStateListener { firebaseAuth ->
            _currentUserId.value = firebaseAuth.uid
        }
    }

    // ============= SPACES =============
    @OptIn(ExperimentalCoroutinesApi::class)
    val allSpaces: Flow<List<SpaceEntity>> = _currentUserId.flatMapLatest { uid ->
        if (uid != null) repository.getAllSpaces(uid) else flowOf(emptyList())
    }

    private val _currentSpaceId = MutableStateFlow<Long?>(null)
    val currentSpaceId: StateFlow<Long?> = _currentSpaceId.asStateFlow()

    private val _currentSpaceName = MutableStateFlow<String?>(null)
    val currentSpaceName: StateFlow<String?> = _currentSpaceName.asStateFlow()

    // ✅ ADD: Currency fields
    private val _currentCurrencyCode = MutableStateFlow<String>("INR")
    val currentCurrencyCode: StateFlow<String> = _currentCurrencyCode.asStateFlow()

    private val _currentCurrencySymbol = MutableStateFlow<String>("₹")
    val currentCurrencySymbol: StateFlow<String> = _currentCurrencySymbol.asStateFlow()

    fun setCurrentSpace(spaceId: Long) {
        _currentSpaceId.value = spaceId
        viewModelScope.launch {
            val space = repository.getSpaceById(spaceId)
            if (space != null) {
                _currentSpaceName.value = space.name
                _currentCurrencyCode.value = space.currencyCode
                _currentCurrencySymbol.value = space.currencySymbol
            }
        }
    }

    fun getCurrentSpaceName(): String? {
        return _currentSpaceName.value
    }


    fun getCurrentCurrencyCode(): String {
        return _currentCurrencyCode.value
    }

    fun getCurrentCurrencySymbol(): String {
        return _currentCurrencySymbol.value
    }

    fun getPaymentsForSpace(spaceId: Long): Flow<List<PaymentTransactionEntity>> =
        repository.getPaymentsForSpace(spaceId)

    fun recordPayment(
        spaceId: Long,
        fromMemberId: Long,
        toMemberId: Long,
        amount: Double,
        note: String = "Settlement payment"
    ) = viewModelScope.launch {
        repository.insertPayment(
            PaymentTransactionEntity(
                spaceId = spaceId,
                fromMemberId = fromMemberId,
                toMemberId = toMemberId,
                amount = amount,
                note = note
            )
        )
    }

    fun deletePayment(payment: PaymentTransactionEntity) = viewModelScope.launch {
        repository.deletePayment(payment)
    }


    // ✅ UPDATED: addSpace with currency support
    suspend fun addSpace(
        name: String,
        numberOfPeople: Int,
        currencyCode: String,
        currencySymbol: String
    ): Long {
        val space = SpaceEntity(
            name = name,
            numberOfPeople = numberOfPeople,
            currencyCode = currencyCode,
            currencySymbol = currencySymbol,
            userId = auth.uid ?: ""
        )
        val id = repository.insertSpace(space)
        setCurrentSpace(id)
        return id
    }

    suspend fun editSpace(spaceId: Long, name: String, numberOfPeople: Int) {
        // Get existing space to preserve currency
        val existingSpace = repository.getSpaceById(spaceId)
        if (existingSpace != null) {
            val updatedSpace = existingSpace.copy(
                name = name,
                numberOfPeople = numberOfPeople
            )
            repository.updateSpace(updatedSpace.id, updatedSpace.name, updatedSpace.numberOfPeople)
        }
    }

    fun deleteSpace(space: SpaceEntity) = viewModelScope.launch {
        repository.deleteSpace(space)
    }

    suspend fun getSpaceById(spaceId: Long): SpaceEntity? {
        return repository.getSpaceById(spaceId)
    }

    suspend fun getSpaceNameById(spaceId: Long): String? {
        return repository.getSpaceNameById(spaceId)
    }


    // ============= MEMBERS =============
    fun getMembersForSpace(spaceId: Long): Flow<List<MemberEntity>> =
        repository.getMembersBySpace(spaceId)

    val allMembers: Flow<List<MemberEntity>> = repository.getAllMembers()

    fun getExpensesForSpace(spaceId: Long): Flow<List<ExpenseEntity>> =
        repository.getExpensesBySpaceFlow(spaceId)

    fun addMember(name: String, spaceId: Long) = viewModelScope.launch {
        repository.insertMember(MemberEntity(name = name, spaceId = spaceId))
    }

    fun addMultipleMembers(memberNames: List<String>, spaceId: Long) = viewModelScope.launch {
        val members = memberNames.map { name -> MemberEntity(name = name, spaceId = spaceId) }
        repository.insertMembers(members)
    }

    fun editMember(memberId: Long, newName: String) = viewModelScope.launch {
        repository.updateMemberName(memberId, newName)
    }

    fun deleteMember(member: MemberEntity) = viewModelScope.launch {
        repository.deleteMember(member)
    }

    suspend fun getMemberCountInSpace(spaceId: Long): Int {
        return repository.getMemberCountInSpace(spaceId)
    }


    fun addExpense(
        description: String,
        amount: Double,
        paidById: Long,
        paidForId: Long,
        spaceId: Long
    ) = viewModelScope.launch {
        repository.insertExpense(
            ExpenseEntity(
                description = description,
                amount = amount,
                paidById = paidById,
                paidForId = paidForId,
                spaceId = spaceId
            )
        )
    }

    fun deleteExpense(expense: ExpenseEntity) = viewModelScope.launch {
        repository.deleteExpense(expense)
    }

    fun updateExpense(
        expenseId: Long,
        description: String,
        amount: Double,
        paidById: Long,
        paidForId: Long,
        spaceId: Long
    ) = viewModelScope.launch {
        repository.updateExpense(
            ExpenseEntity(
                id = expenseId,
                description = description,
                amount = amount,
                paidById = paidById,
                paidForId = paidForId,
                spaceId = spaceId,
                createdAt = System.currentTimeMillis()
            )
        )
    }

    fun getExpensesForMember(memberId: Long): Flow<List<ExpenseEntity>> =
        repository.getExpensesPaidByMember(memberId)

    // Export/Import
    fun exportSpace(context: android.content.Context, spaceId: Long) = viewModelScope.launch {
        val space = repository.getSpaceById(spaceId) ?: return@launch
        val members = repository.getMembersForSpaceList(spaceId)
        val expenses = repository.getExpensesBySpace(spaceId)

        val shareManager = ShareManager(context)
        val file = shareManager.exportSpaceToJson(space, members, expenses)

        val uri = androidx.core.content.FileProvider.getUriForFile(
            context,
            "${context.packageName}.provider",
            file
        )

        val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(android.content.Intent.EXTRA_STREAM, uri)
            addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val chooser = android.content.Intent.createChooser(intent, "Share Space")
        chooser.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    fun inspectSpace(context: android.content.Context, uri: android.net.Uri, onResult: (SpaceDto?) -> Unit) = viewModelScope.launch {
        val shareManager = ShareManager(context)
        val spaceDto = shareManager.parseSpaceFromJson(uri)
        onResult(spaceDto)
    }

    fun saveImportedSpace(spaceDto: SpaceDto, onComplete: (Long) -> Unit) = viewModelScope.launch {
        val newSpaceId = addSpace(spaceDto.name, spaceDto.numberOfPeople, spaceDto.currencyCode, spaceDto.currencySymbol)

        val newMembers = spaceDto.members.map { dto ->
            MemberEntity(name = dto.name, spaceId = newSpaceId)
        }
        val newMemberIds = repository.insertMembers(newMembers)

        val idMap = mutableMapOf<Long, Long>()
        spaceDto.members.forEachIndexed { index, dto ->
            idMap[dto.originalId] = newMemberIds[index]
        }

        spaceDto.expenses.forEach { dto ->
            val paidById = idMap[dto.originalPaidById]
            val paidForId = idMap[dto.originalPaidForId]

            if (paidById != null && paidForId != null) {
                addExpense(dto.description, dto.amount, paidById, paidForId, newSpaceId)
            }
        }
        onComplete(newSpaceId)
    }
}

class ExpenseViewModelFactory(
    private val repository: ExpenseRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ExpenseViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ExpenseViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
