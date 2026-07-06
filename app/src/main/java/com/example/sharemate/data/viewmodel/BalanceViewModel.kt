package com.example.sharemate.data.viewmodel

import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.sharemate.data.entity.ExpenseEntity
import com.example.sharemate.data.entity.MemberEntity
import com.example.sharemate.data.entity.SpaceEntity
import com.example.sharemate.data.repo.ExpenseRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
// UI State models
// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

enum class BalanceDirection { OWE, GET_BACK }

data class PersonBalanceBreakdown(
    val personName: String,
    val amount: Double,
    val direction: BalanceDirection
)

data class SpaceBalanceBreakdown(
    val spaceId: Long,
    val spaceName: String,
    val currencySymbol: String,
    val youOwe: Double,
    val youGetBack: Double,
    val netBalance: Double,
    val personBreakdowns: List<PersonBalanceBreakdown>
)

data class CurrencyBalance(
    val currencyCode: String,
    val currencySymbol: String,
    val totalYouOwe: Double,
    val totalYouGetBack: Double,
    val netBalance: Double,
    val spaceBreakdowns: List<SpaceBalanceBreakdown>
)

data class BalanceUiState(
    val isLoading: Boolean = true,
    val currencyBalances: List<CurrencyBalance> = emptyList(),
    val isEmpty: Boolean = false
)

// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
// ViewModel
// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━


@HiltViewModel
class BalanceViewModel @Inject constructor(
    private val repository: ExpenseRepository
) : ViewModel() {

    private val auth = FirebaseAuth.getInstance()
    private val _currentUserId = MutableStateFlow<String?>(auth.uid)

    init {
        auth.addAuthStateListener { firebaseAuth ->
            _currentUserId.value = firebaseAuth.uid
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<BalanceUiState> = _currentUserId.flatMapLatest { uid ->
        if (uid == null) {
            flowOf(BalanceUiState(isLoading = false, isEmpty = true))
        } else {
            // Step 1: Get all spaces owned by this user
            val spacesFlow = repository.getAllSpaces(uid)

            // Step 2: For each space, combine members + expenses
            spacesFlow.flatMapLatest { spacesOrNull ->
                val spaces = spacesOrNull ?: return@flatMapLatest flowOf(BalanceUiState(isLoading = true))
                if (spaces.isEmpty()) {
                    flowOf(BalanceUiState(isLoading = false, isEmpty = true))
                } else {
                    // Combine all space data flows
                    val spaceDataFlows = spaces.map { space ->
                        combine(
                            repository.getMembersBySpace(space.id).map { it ?: emptyList() },
                            repository.getExpensesBySpaceFlow(space.id).map { it ?: emptyList() }
                        ) { members, expenses ->
                            Triple(space, members, expenses)
                        }
                    }

                    // Combine all space flows into one
                    if (spaceDataFlows.isEmpty()) {
                        flowOf(BalanceUiState(isLoading = false, isEmpty = true))
                    } else {
                        combine(spaceDataFlows) { array ->
                            calculateBalanceState(uid, array.toList())
                        }
                    }
                }
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Lazily,
        initialValue = BalanceUiState(isLoading = true)
    )



    /**
     * Core balance calculation logic.
     * For each space: find my member ID, filter unsettled expenses, compute owe/getBack.
     * Group results by currency.
     */
    private fun calculateBalanceState(
        currentUserId: String,
        spaceDataList: List<Triple<SpaceEntity, List<MemberEntity>, List<ExpenseEntity>>>
    ): BalanceUiState {

        val allSpaceBreakdowns = mutableListOf<Pair<String, SpaceBalanceBreakdown>>() // currencyCode to breakdown

        for ((space, members, expenses) in spaceDataList) {
            // Find my member ID in this space
            val myMember = members.find { it.userId == currentUserId } ?: continue
            val myMemberId = myMember.id

            // Only unsettled expenses
            val unsettled = expenses.filter { !it.isSettled }

            // Expenses where I owe someone (someone paid for me)
            val iOweExpenses = unsettled.filter {
                it.paidForId == myMemberId && it.paidById != myMemberId
            }

            // Expenses where someone owes me (I paid for them)
            val theyOweMeExpenses = unsettled.filter {
                it.paidById == myMemberId && it.paidForId != myMemberId
            }

            val youOwe = iOweExpenses.sumOf { it.amount }
            val youGetBack = theyOweMeExpenses.sumOf { it.amount }

            // Per-person breakdown within this space
            val personBreakdowns = mutableListOf<PersonBalanceBreakdown>()

            // People I owe (they paid for me)
            val iPaidForByPerson = iOweExpenses.groupBy { it.paidById }
            for ((payerId, payerExpenses) in iPaidForByPerson) {
                val payerName = members.find { it.id == payerId }?.name?.removeSuffix(" (You)") ?: "Unknown"
                val totalOwed = payerExpenses.sumOf { it.amount }
                personBreakdowns.add(
                    PersonBalanceBreakdown(
                        personName = payerName,
                        amount = totalOwed,
                        direction = BalanceDirection.OWE
                    )
                )
            }

            // People who owe me (I paid for them)
            val theyOweByPerson = theyOweMeExpenses.groupBy { it.paidForId }
            for ((debtorId, debtorExpenses) in theyOweByPerson) {
                val debtorName = members.find { it.id == debtorId }?.name?.removeSuffix(" (You)") ?: "Unknown"
                val totalOwed = debtorExpenses.sumOf { it.amount }
                personBreakdowns.add(
                    PersonBalanceBreakdown(
                        personName = debtorName,
                        amount = totalOwed,
                        direction = BalanceDirection.GET_BACK
                    )
                )
            }

            // Only include space if there are actual balances
            if (youOwe > 0.0 || youGetBack > 0.0) {
                allSpaceBreakdowns.add(
                    space.currencyCode to SpaceBalanceBreakdown(
                        spaceId = space.id,
                        spaceName = space.name,
                        currencySymbol = space.currencySymbol,
                        youOwe = youOwe,
                        youGetBack = youGetBack,
                        netBalance = youGetBack - youOwe,
                        personBreakdowns = personBreakdowns
                    )
                )
            }
        }

        // Group by currency
        val currencyBalances = allSpaceBreakdowns
            .groupBy { it.first }
            .map { (currencyCode, entries) ->
                val breakdowns = entries.map { it.second }
                CurrencyBalance(
                    currencyCode = currencyCode,
                    currencySymbol = breakdowns.first().currencySymbol,
                    totalYouOwe = breakdowns.sumOf { it.youOwe },
                    totalYouGetBack = breakdowns.sumOf { it.youGetBack },
                    netBalance = breakdowns.sumOf { it.netBalance },
                    spaceBreakdowns = breakdowns
                )
            }
            .sortedByDescending { kotlin.math.abs(it.netBalance) }

        return BalanceUiState(
            isLoading = false,
            currencyBalances = currencyBalances,
            isEmpty = currencyBalances.isEmpty()
        )
    }
}

