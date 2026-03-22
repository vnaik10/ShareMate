package com.example.sharemate.data.repo

import com.example.sharemate.data.entity.ExpenseEntity
import com.example.sharemate.data.entity.MemberEntity
import com.example.sharemate.data.entity.SpaceEntity
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class ExpenseRepository {
    private val db = FirebaseFirestore.getInstance()

    // -------------------------------------------------------------
    // SPACES
    // -------------------------------------------------------------
    fun getAllSpaces(userId: String): Flow<List<SpaceEntity>> = callbackFlow {
        if (userId.isEmpty()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val listener = db.collection("spaces")
            .whereEqualTo("userId", userId)
            .addSnapshotListener { snapshot, e ->
                if (e != null) {
                    close(e)
                    return@addSnapshotListener
                }
                val spaces = snapshot?.documents?.mapNotNull { it.toObject(SpaceEntity::class.java) } ?: emptyList()
                trySend(spaces)
            }
        awaitClose { listener.remove() }
    }

    suspend fun getSpaceById(spaceId: Long): SpaceEntity? {
        val doc = db.collection("spaces").document(spaceId.toString()).get().await()
        return doc.toObject(SpaceEntity::class.java)
    }

    suspend fun insertSpace(space: SpaceEntity): Long {
        val id = if (space.id == 0L) System.currentTimeMillis() else space.id
        val newSpace = space.copy(id = id)
        db.collection("spaces").document(id.toString()).set(newSpace)
        return id
    }

    suspend fun deleteSpace(space: SpaceEntity) {
        db.collection("spaces").document(space.id.toString()).delete().await()
    }

    suspend fun updateSpace(spaceId: Long, name: String, numberOfPeople: Int) {
        val updates = mapOf(
            "name" to name,
            "numberOfPeople" to numberOfPeople
        )
        db.collection("spaces").document(spaceId.toString()).update(updates).await()
    }

    suspend fun getSpaceNameById(spaceId: Long): String? {
        val space = getSpaceById(spaceId)
        return space?.name
    }

    // -------------------------------------------------------------
    // MEMBERS
    // -------------------------------------------------------------
    fun getAllMembers(): Flow<List<MemberEntity>> = callbackFlow {
        val listener = db.collection("members").addSnapshotListener { snapshot, e ->
            if (e != null) { close(e); return@addSnapshotListener }
            val members = snapshot?.documents?.mapNotNull { it.toObject(MemberEntity::class.java) } ?: emptyList()
            trySend(members)
        }
        awaitClose { listener.remove() }
    }

    fun getMembersBySpace(spaceId: Long): Flow<List<MemberEntity>> = callbackFlow {
        val listener = db.collection("members")
            .whereEqualTo("spaceId", spaceId)
            .addSnapshotListener { snapshot, e ->
                if (e != null) { close(e); return@addSnapshotListener }
                val members = snapshot?.documents?.mapNotNull { it.toObject(MemberEntity::class.java) } ?: emptyList()
                trySend(members)
            }
        awaitClose { listener.remove() }
    }

    suspend fun insertMember(member: MemberEntity): Long {
        val id = if (member.id == 0L) System.currentTimeMillis() else member.id
        val newMember = member.copy(id = id)
        db.collection("members").document(id.toString()).set(newMember).await()
        return id
    }

    suspend fun insertMembers(members: List<MemberEntity>): List<Long> {
        val ids = mutableListOf<Long>()
        db.runBatch { batch ->
            members.forEach {
                val id = if (it.id == 0L) System.currentTimeMillis() + (ids.size) else it.id // Need unique id
                val newMember = it.copy(id = id)
                val docRef = db.collection("members").document(id.toString())
                batch.set(docRef, newMember)
                ids.add(id)
            }
        }.await()
        return ids
    }

    suspend fun deleteMember(member: MemberEntity) {
        db.collection("members").document(member.id.toString()).delete().await()
    }

    suspend fun updateMemberName(memberId: Long, newName: String) {
        db.collection("members").document(memberId.toString()).update("name", newName).await()
    }

    suspend fun getMemberCountInSpace(spaceId: Long): Int {
        val snapshot = db.collection("members").whereEqualTo("spaceId", spaceId).get().await()
        return snapshot.size()
    }

    // -------------------------------------------------------------
    // EXPENSES
    // -------------------------------------------------------------
    fun getAllExpenses(): Flow<List<ExpenseEntity>> = callbackFlow {
        val listener = db.collection("expenses")
            .orderBy("createdAt") // Good to have order
            .addSnapshotListener { snapshot, e ->
                if (e != null) { close(e); return@addSnapshotListener }
                val expenses = snapshot?.documents?.mapNotNull { it.toObject(ExpenseEntity::class.java) } ?: emptyList()
                trySend(expenses)
            }
        awaitClose { listener.remove() }
    }

    fun getExpensesPaidByMember(memberId: Long): Flow<List<ExpenseEntity>> = callbackFlow {
        val listener = db.collection("expenses")
            .whereEqualTo("paidById", memberId)
            .addSnapshotListener { snapshot, e ->
                if (e != null) { close(e); return@addSnapshotListener }
                val expenses = snapshot?.documents?.mapNotNull { it.toObject(ExpenseEntity::class.java) } ?: emptyList()
                trySend(expenses)
            }
        awaitClose { listener.remove() }
    }

    suspend fun insertExpense(expense: ExpenseEntity): Long {
        val id = if (expense.id == 0L) System.currentTimeMillis() else expense.id
        val newExpense = expense.copy(id = id)
        db.collection("expenses").document(id.toString()).set(newExpense).await()
        return id
    }

    suspend fun deleteExpense(expense: ExpenseEntity) {
        db.collection("expenses").document(expense.id.toString()).delete().await()
    }

    suspend fun updateExpense(expense: ExpenseEntity) {
        db.collection("expenses").document(expense.id.toString()).set(expense).await()
    }

    suspend fun updateExpenseDetails(expenseId: Long, description: String, amount: Double) {
        val updates = mapOf(
            "description" to description,
            "amount" to amount
        )
        db.collection("expenses").document(expenseId.toString()).update(updates).await()
    }

    // -------------------------------------------------------------
    // EXPORT HELPERS
    // -------------------------------------------------------------
    suspend fun getMembersForSpaceList(spaceId: Long): List<MemberEntity> {
        val snapshot = db.collection("members").whereEqualTo("spaceId", spaceId).get().await()
        return snapshot.documents.mapNotNull { it.toObject(MemberEntity::class.java) }
    }

    fun getExpensesBySpaceFlow(spaceId: Long): Flow<List<ExpenseEntity>> = callbackFlow {
        val listener = db.collection("expenses")
            .whereEqualTo("spaceId", spaceId)
            .addSnapshotListener { snapshot, e ->
                if (e != null) { close(e); return@addSnapshotListener }
                val expenses = snapshot?.documents?.mapNotNull { it.toObject(ExpenseEntity::class.java) } ?: emptyList()
                trySend(expenses.sortedBy { it.createdAt })
            }
        awaitClose { listener.remove() }
    }

    suspend fun getExpensesBySpace(spaceId: Long): List<ExpenseEntity> {
        val snapshot = db.collection("expenses")
            .whereEqualTo("spaceId", spaceId)
            .get().await()
        return snapshot.documents.mapNotNull { it.toObject(ExpenseEntity::class.java) }
            .sortedBy { it.createdAt }
    }
}