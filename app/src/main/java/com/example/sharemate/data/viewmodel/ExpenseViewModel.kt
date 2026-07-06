// data/viewmodel/ExpenseViewModel.kt
package com.example.sharemate.data.viewmodel

import com.example.sharemate.data.repo.ExpenseRepository
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.sharemate.data.entity.ExpenseEntity
import com.example.sharemate.data.entity.NotificationEntity
import com.example.sharemate.data.entity.NotificationType
import com.example.sharemate.data.repo.NotificationRepository

import com.example.sharemate.data.entity.MemberEntity
import com.example.sharemate.data.entity.SpaceEntity
import com.example.sharemate.data.model.SpaceDto
import com.example.sharemate.util.ShareManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.ExperimentalCoroutinesApi
import com.google.firebase.auth.FirebaseAuth

import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class ExpenseViewModel @Inject constructor(
    private val repository: ExpenseRepository,
    private val notificationRepo: NotificationRepository
) : ViewModel() {
    private val auth = FirebaseAuth.getInstance()
    private val _currentUserId = MutableStateFlow<String?>(auth.uid)

    init {
        auth.addAuthStateListener { firebaseAuth ->
            _currentUserId.value = firebaseAuth.uid
        }
    }

    // ============= NOTIFICATION HELPER =============
    /**
     * Fire-and-forget notification creation for the CURRENT user.
     * Never blocks the calling action.
     */
    private fun emitNotification(
        type: NotificationType,
        title: String,
        message: String,
        spaceId: Long = 0,
        spaceName: String = "",
        relatedEntityId: Long = 0
    ) {
        val uid = auth.uid ?: return
        emitNotificationForUser(uid, type, title, message, spaceId, spaceName, relatedEntityId)
    }

    /**
     * Fire-and-forget notification creation for ANY user.
     * Used to notify removed members, auto-promoted admins, etc.
     */
    private fun emitNotificationForUser(
        userId: String,
        type: NotificationType,
        title: String,
        message: String,
        spaceId: Long = 0,
        spaceName: String = "",
        relatedEntityId: Long = 0
    ) {
        if (userId.isEmpty()) return
        viewModelScope.launch {
            notificationRepo.createNotification(
                NotificationEntity(
                    userId = userId,
                    type = type.name,
                    title = title,
                    message = message,
                    spaceId = spaceId,
                    spaceName = spaceName,
                    relatedEntityId = relatedEntityId
                )
            )
        }
    }

    // ============= ERROR STATE =============
    val repositoryError: StateFlow<String?> = repository.errorState
    fun clearError() = repository.clearError()

    private val _actionError = MutableSharedFlow<String>()
    val actionError: SharedFlow<String> = _actionError.asSharedFlow()

    private fun launchWithFeedback(
        defaultErrorMessage: String = "Action failed. Please check your connection.",
        block: suspend () -> Unit
    ) = viewModelScope.launch {
        try {
            block()
        } catch (e: Exception) {
            _actionError.emit(e.localizedMessage ?: defaultErrorMessage)
        }
    }

    // ============= SPACES =============
    @OptIn(ExperimentalCoroutinesApi::class)
    val allSpaces: StateFlow<List<SpaceEntity>?> = _currentUserId.flatMapLatest { uid ->
        if (uid != null) repository.getAllSpaces(uid) else flowOf(emptyList())
    }.stateIn(viewModelScope, kotlinx.coroutines.flow.SharingStarted.Lazily, null)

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
        val displayName = auth.currentUser?.displayName
        val creatorName = if (!displayName.isNullOrBlank()) displayName else "User"
        val avatarUrl = auth.currentUser?.photoUrl?.toString() ?: ""
        repository.insertMember(MemberEntity(name = creatorName, spaceId = id, userId = auth.uid, avatarUrl = avatarUrl))
        setCurrentSpace(id)
        emitNotification(
            type = NotificationType.SPACE_CREATED,
            title = "Space Created",
            message = "New space \"$name\" created with $numberOfPeople people",
            spaceId = id,
            spaceName = name,
            relatedEntityId = id
        )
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

    /**
     * Cancel a space that was being created (user pressed back during AddMembers flow).
     * Cleans up the partially-created space from Firestore.
     */
    fun cancelSpaceCreation(spaceId: Long) = launchWithFeedback("Failed to cancel space creation") {
        repository.deleteSpaceEntirely(spaceId)
    }

    suspend fun getSpaceById(spaceId: Long): SpaceEntity? {
        return repository.getSpaceById(spaceId)
    }

    suspend fun getSpaceNameById(spaceId: Long): String? {
        return repository.getSpaceNameById(spaceId)
    }

    /**
     * Leave a space (any member — including owner/admin).
     *
     * WhatsApp-style behavior:
     * - If last admin → random member auto-promoted, new admin notified.
     * - If last member → space is fully deleted from database.
     * - Otherwise → normal leave.
     */
    fun leaveSpace(spaceId: Long, spaceName: String) = launchWithFeedback("Failed to leave space") {
        val uid = auth.uid ?: return@launchWithFeedback
        val result = repository.leaveSpace(uid, spaceId)

        when (result) {
            is com.example.sharemate.data.repo.ExpenseRepository.LeaveSpaceResult.SpaceDeleted -> {
                emitNotification(
                    type = NotificationType.SPACE_DELETED,
                    title = "Space Deleted",
                    message = "\"$spaceName\" was deleted (last member left)",
                    spaceId = spaceId,
                    spaceName = spaceName
                )
            }
            is com.example.sharemate.data.repo.ExpenseRepository.LeaveSpaceResult.AdminSuccession -> {
                emitNotification(
                    type = NotificationType.MEMBER_LEFT_SPACE,
                    title = "Left Space",
                    message = "You left \"$spaceName\"",
                    spaceId = spaceId,
                    spaceName = spaceName
                )
                // Notify the new auto-promoted admin
                emitNotificationForUser(
                    userId = result.newAdminUserId,
                    type = NotificationType.ADMIN_AUTO_PROMOTED,
                    title = "You're now Admin",
                    message = "You were promoted to admin of \"$spaceName\" because the previous admin left",
                    spaceId = spaceId,
                    spaceName = spaceName
                )
            }
            is com.example.sharemate.data.repo.ExpenseRepository.LeaveSpaceResult.Left -> {
                emitNotification(
                    type = NotificationType.MEMBER_LEFT_SPACE,
                    title = "Left Space",
                    message = "You left \"$spaceName\"",
                    spaceId = spaceId,
                    spaceName = spaceName
                )
            }
        }
    }

    /** Check if the current user is the owner of a space. */
    suspend fun isSpaceOwner(spaceId: Long): Boolean {
        val space = repository.getSpaceById(spaceId) ?: return false
        val uid = auth.uid ?: return false
        return space.ownerUserId == uid || (space.ownerUserId.isEmpty() && space.userId == uid)
    }

    /** Check if the current user is still a member of a space. */
    suspend fun isCurrentUserMemberOfSpace(spaceId: Long): Boolean {
        val uid = auth.uid ?: return false
        return repository.isUserMemberOfSpace(uid, spaceId)
    }

    /** Get info about current user's admin status and member counts for leave dialog. */
    suspend fun getLeaveSpaceInfo(spaceId: Long): LeaveSpaceInfo {
        val space = repository.getSpaceById(spaceId) ?: return LeaveSpaceInfo(false, 0, 0)
        val uid = auth.uid ?: return LeaveSpaceInfo(false, 0, 0)
        val adminIds = if (space.adminUserIds.isEmpty()) {
            val owner = space.ownerUserId.ifEmpty { space.userId }
            if (owner.isNotEmpty()) listOf(owner) else emptyList()
        } else space.adminUserIds
        val isAdmin = uid in adminIds || uid == space.ownerUserId.ifEmpty { space.userId }
        val memberCount = space.memberUserIds.size
        val adminCount = adminIds.size
        return LeaveSpaceInfo(isAdmin, memberCount, adminCount)
    }

    data class LeaveSpaceInfo(
        val isCurrentUserAdmin: Boolean,
        val memberCount: Int,
        val adminCount: Int
    )

    // ============= MEMBERS =============
    fun getMembersForSpace(spaceId: Long): StateFlow<List<MemberEntity>?> =
        repository.getMembersBySpace(spaceId)

    val allMembers: StateFlow<List<MemberEntity>> = repository.getAllMembers()

    fun getExpensesForSpace(spaceId: Long): StateFlow<List<ExpenseEntity>?> =
        repository.getExpensesBySpaceFlow(spaceId)

    fun addMember(name: String, spaceId: Long, userId: String? = null) = launchWithFeedback("Failed to add member") {
        val memberId = repository.insertMember(MemberEntity(name = name, spaceId = spaceId, userId = userId))
        val sName = _currentSpaceName.value ?: ""
        emitNotification(
            type = NotificationType.MEMBER_ADDED,
            title = "Member Added",
            message = "\"$name\" joined space \"$sName\"",
            spaceId = spaceId,
            spaceName = sName,
            relatedEntityId = memberId
        )
    }

    fun addMultipleMembers(memberNames: List<String>, spaceId: Long, currentUserId: String? = null) = launchWithFeedback("Failed to add members") {
        val members = memberNames.mapIndexed { index, name ->
            MemberEntity(
                name = name,
                spaceId = spaceId,
                userId = if (index == 0) currentUserId else null
            )
        }
        repository.insertMembers(members)
        val sName = _currentSpaceName.value ?: ""
        emitNotification(
            type = NotificationType.MEMBER_ADDED,
            title = "Members Added",
            message = "${memberNames.size} members joined space \"$sName\"",
            spaceId = spaceId,
            spaceName = sName
        )
    }

    fun editMember(memberId: Long, newName: String) = launchWithFeedback("Failed to rename member") {
        repository.updateMemberName(memberId, newName)
    }

    fun deleteMember(member: MemberEntity) = launchWithFeedback("Failed to delete member") {
        repository.deleteMember(member)
    }

    suspend fun getMemberCountInSpace(spaceId: Long): Int {
        return repository.getMemberCountInSpace(spaceId)
    }

    // ============= ADMIN MANAGEMENT =============
    suspend fun isCurrentUserAdmin(spaceId: Long): Boolean {
        val uid = auth.uid ?: return false
        return repository.isUserAdmin(uid, spaceId)
    }

    suspend fun getAdminUserIds(spaceId: Long): List<String> {
        val space = repository.getSpaceById(spaceId) ?: return emptyList()
        if (space.adminUserIds.isEmpty()) {
            val owner = space.ownerUserId.ifEmpty { space.userId }
            return if (owner.isNotEmpty()) listOf(owner) else emptyList()
        }
        return space.adminUserIds
    }

    /** Returns the owner UID of a space (for owner protection in member management). */
    suspend fun getSpaceOwnerUserId(spaceId: Long): String {
        val space = repository.getSpaceById(spaceId) ?: return ""
        return space.ownerUserId.ifEmpty { space.userId }
    }

    fun promoteToAdmin(spaceId: Long, userId: String) = launchWithFeedback("Failed to promote to admin") {
        repository.addAdmin(spaceId, userId)
    }

    fun demoteFromAdmin(spaceId: Long, userId: String) = launchWithFeedback("Failed to remove admin status") {
        repository.removeAdmin(spaceId, userId)
    }

    fun removeMemberFromSpace(spaceId: Long, member: MemberEntity) = launchWithFeedback("Failed to remove member") {
        val promotedUserId = repository.removeMemberFromSpace(spaceId, member.id, member.userId)
        val sName = _currentSpaceName.value ?: ""

        // Notify the admin who performed the removal
        emitNotification(
            type = NotificationType.MEMBER_LEFT_SPACE,
            title = "Member Removed",
            message = "\"${member.name}\" was removed from \"$sName\"",
            spaceId = spaceId,
            spaceName = sName,
            relatedEntityId = member.id
        )

        // Notify the REMOVED member so they see "you were removed" in their app
        if (!member.userId.isNullOrEmpty()) {
            emitNotificationForUser(
                userId = member.userId,
                type = NotificationType.MEMBER_REMOVED_FROM_SPACE,
                title = "Removed from Space",
                message = "You were removed from \"$sName\"",
                spaceId = spaceId,
                spaceName = sName
            )
        }

        // If admin succession happened, notify the new admin
        if (promotedUserId != null) {
            emitNotificationForUser(
                userId = promotedUserId,
                type = NotificationType.ADMIN_AUTO_PROMOTED,
                title = "You're now Admin",
                message = "You were promoted to admin of \"$sName\"",
                spaceId = spaceId,
                spaceName = sName
            )
        }
    }

    fun addExpense(
        description: String,
        amount: Double,
        paidById: Long,
        paidForId: Long,
        spaceId: Long,
        onSuccess: ((ExpenseEntity) -> Unit)? = null
    ) = launchWithFeedback("Failed to add expense") {
        val expense = ExpenseEntity(
            description = description,
            amount = amount,
            paidById = paidById,
            paidForId = paidForId,
            spaceId = spaceId
        )
        val newId = repository.insertExpense(expense)
        onSuccess?.invoke(expense.copy(id = newId))
        val sym = _currentCurrencySymbol.value
        val sName = _currentSpaceName.value ?: ""
        emitNotification(
            type = NotificationType.EXPENSE_ADDED,
            title = "Expense Added",
            message = "$sym${"%.2f".format(amount)} — $description",
            spaceId = spaceId,
            spaceName = sName,
            relatedEntityId = newId
        )
    }

    fun deleteExpense(expense: ExpenseEntity) = launchWithFeedback("Failed to delete expense") {
        repository.deleteExpense(expense)
        val sName = _currentSpaceName.value ?: ""
        emitNotification(
            type = NotificationType.EXPENSE_DELETED,
            title = "Expense Deleted",
            message = "\"${expense.description}\" was removed",
            spaceId = expense.spaceId,
            spaceName = sName,
            relatedEntityId = expense.id
        )
    }

    fun restoreExpense(expense: ExpenseEntity) = launchWithFeedback("Failed to restore expense") {
        repository.insertExpense(expense)
    }

    fun updateExpense(
        expenseId: Long,
        description: String,
        amount: Double,
        paidById: Long,
        paidForId: Long,
        spaceId: Long
    ) = launchWithFeedback("Failed to update expense") {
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
        val sym = _currentCurrencySymbol.value
        val sName = _currentSpaceName.value ?: ""
        emitNotification(
            type = NotificationType.EXPENSE_EDITED,
            title = "Expense Updated",
            message = "\"$description\" updated to $sym${"%.2f".format(amount)}",
            spaceId = spaceId,
            spaceName = sName,
            relatedEntityId = expenseId
        )
    }

    fun getExpensesForMember(memberId: Long): StateFlow<List<ExpenseEntity>> =
        repository.getExpensesPaidByMember(memberId)

    // Mark settlement as paid by updating underlying expenses
    fun markSettlementAsPaid(
        fromMemberId: Long,
        toMemberId: Long,
        spaceId: Long,
        settlementAmount: Double
    ) = launchWithFeedback("Failed to mark settlement as paid") {
        // Get all expenses between these two members in this space
        val allExpenses = repository.getExpensesBySpace(spaceId)
        
        // Find unsettled expenses between these two members (in either direction)
        val expensesToSettle = allExpenses.filter { expense ->
            !expense.isSettled && (
                (expense.paidById == fromMemberId && expense.paidForId == toMemberId) ||
                (expense.paidById == toMemberId && expense.paidForId == fromMemberId)
            )
        }
        
        // Mark each expense as settled
        expensesToSettle.forEach { expense ->
            val updatedExpense = expense.copy(isSettled = true)
            repository.updateExpense(updatedExpense)
        }
        val sym = _currentCurrencySymbol.value
        val sName = _currentSpaceName.value ?: ""
        emitNotification(
            type = NotificationType.SETTLEMENT_PAID,
            title = "Settlement Paid",
            message = "Settlement of $sym${"%.2f".format(settlementAmount)} marked as paid",
            spaceId = spaceId,
            spaceName = sName
        )
    }

    // Export/Import
    fun exportSpace(context: android.content.Context, spaceId: Long) = launchWithFeedback("Failed to export space") {
        val space = repository.getSpaceById(spaceId) ?: return@launchWithFeedback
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

    fun inspectSpace(context: android.content.Context, uri: android.net.Uri, onResult: (SpaceDto?) -> Unit) = launchWithFeedback("Failed to inspect space") {
        val shareManager = ShareManager(context)
        val spaceDto = shareManager.parseSpaceFromJson(uri)
        onResult(spaceDto)
    }

    fun saveImportedSpace(spaceDto: SpaceDto, onComplete: (Long) -> Unit) = launchWithFeedback("Failed to import space") {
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

