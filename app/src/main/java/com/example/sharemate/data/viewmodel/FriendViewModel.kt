package com.example.sharemate.data.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.sharemate.data.entity.FriendEntity
import com.example.sharemate.data.entity.FriendRequestEntity
import com.example.sharemate.data.entity.NotificationEntity
import com.example.sharemate.data.entity.NotificationType
import com.example.sharemate.data.repo.FriendRepository
import com.example.sharemate.data.repo.NotificationRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

/**
 * ViewModel for the Friends feature — search, requests, friends list.
 */
@HiltViewModel
class FriendViewModel @Inject constructor(
    private val friendRepo: FriendRepository,
    private val notificationRepo: NotificationRepository
) : ViewModel() {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    private val uid: String get() = auth.uid ?: ""

    // ── Friends list ────────────────────────────────────────────────────────

    @OptIn(ExperimentalCoroutinesApi::class)
    val friends: StateFlow<List<FriendEntity>> = flow {
        if (uid.isNotEmpty()) emitAll(friendRepo.getFriends(uid))
        else emit(emptyList())
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    // ── Incoming requests ───────────────────────────────────────────────────

    @OptIn(ExperimentalCoroutinesApi::class)
    val incomingRequests: StateFlow<List<FriendRequestEntity>> = flow {
        if (uid.isNotEmpty()) emitAll(friendRepo.getIncomingRequests(uid))
        else emit(emptyList())
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val incomingRequestCount: StateFlow<Int> = incomingRequests
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.Lazily, 0)

    // ── Outgoing requests ───────────────────────────────────────────────────

    @OptIn(ExperimentalCoroutinesApi::class)
    val outgoingRequests: StateFlow<List<FriendRequestEntity>> = flow {
        if (uid.isNotEmpty()) emitAll(friendRepo.getOutgoingRequests(uid))
        else emit(emptyList())
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    // ── Search ──────────────────────────────────────────────────────────────

    private val _searchResults = MutableStateFlow<List<UserSearchResult>>(emptyList())
    val searchResults: StateFlow<List<UserSearchResult>> = _searchResults.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    /**
     * Search by @accountName or UID.
     * Automatically detects if the query looks like a UID (long alphanumeric)
     * or an accountName handle.
     */
    fun searchUser(query: String) {
        if (query.isBlank()) {
            _searchResults.value = emptyList()
            return
        }
        viewModelScope.launch {
            _isSearching.value = true
            try {
                val results = mutableListOf<UserSearchResult>()

                // Try accountName search
                val byName = friendRepo.searchByAccountName(query)
                results.addAll(byName.mapNotNull { it.toSearchResult() })

                // If query looks like a UID (28+ chars), also try direct lookup
                if (query.length >= 20) {
                    val byUid = friendRepo.searchByUid(query)
                    if (byUid != null) {
                        val uidResult = byUid.toSearchResult()
                        if (uidResult != null && results.none { it.userId == uidResult.userId }) {
                            results.add(0, uidResult)
                        }
                    }
                }

                // Filter out self
                _searchResults.value = results.filter { it.userId != uid }
            } catch (e: Exception) {
                Log.e("FriendVM", "Search failed", e)
                _searchResults.value = emptyList()
            } finally {
                _isSearching.value = false
            }
        }
    }

    fun clearSearch() {
        _searchResults.value = emptyList()
    }

    // ── Actions ─────────────────────────────────────────────────────────────

    fun sendFriendRequest(
        toUserId: String,
        toDisplayName: String,
        toAccountName: String,
        toAvatarUrl: String,
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            try {
                // Get current user profile
                val userDoc = db.collection("users").document(uid).get().await()
                val myName = userDoc.getString("displayName") ?: ""
                val myAccount = userDoc.getString("accountName") ?: ""
                val myAvatar = userDoc.getString("avatarUrl") ?: ""

                friendRepo.sendFriendRequest(
                    fromUserId = uid,
                    fromDisplayName = myName,
                    fromAccountName = myAccount,
                    fromAvatarUrl = myAvatar,
                    toUserId = toUserId,
                    toDisplayName = toDisplayName,
                    toAccountName = toAccountName,
                    toAvatarUrl = toAvatarUrl
                )

                // Emit notification to the receiver
                notificationRepo.createNotification(
                    NotificationEntity(
                        userId = toUserId,
                        type = NotificationType.FRIEND_REQUEST_RECEIVED.name,
                        title = "Friend Request",
                        message = "$myName (@$myAccount) sent you a friend request"
                    )
                )
                onSuccess()
            } catch (e: Exception) {
                Log.e("FriendVM", "Send request failed", e)
                onError(e.message ?: "Failed to send request")
            }
        }
    }

    fun acceptRequest(requestId: String, fromUserId: String, fromName: String) {
        if (requestId.isBlank()) {
            Log.e("FriendVM", "acceptRequest called with empty requestId!")
            return
        }
        viewModelScope.launch {
            try {
                Log.d("FriendVM", "Accepting request: $requestId from $fromUserId ($fromName)")
                friendRepo.acceptFriendRequest(requestId)
                // Notify the sender that their request was accepted
                notificationRepo.createNotification(
                    NotificationEntity(
                        userId = fromUserId,
                        type = NotificationType.FRIEND_REQUEST_ACCEPTED.name,
                        title = "Friend Request Accepted",
                        message = "You are now friends!"
                    )
                )
                Log.d("FriendVM", "Successfully accepted request: $requestId")
            } catch (e: Exception) {
                Log.e("FriendVM", "Accept failed for requestId=$requestId", e)
            }
        }
    }

    fun rejectRequest(requestId: String) {
        if (requestId.isBlank()) {
            Log.e("FriendVM", "rejectRequest called with empty requestId!")
            return
        }
        viewModelScope.launch {
            try {
                Log.d("FriendVM", "Rejecting request: $requestId")
                friendRepo.rejectFriendRequest(requestId)
            } catch (e: Exception) {
                Log.e("FriendVM", "Reject failed for requestId=$requestId", e)
            }
        }
    }

    /** Cancel an outgoing pending friend request. */
    fun cancelRequest(requestId: String) {
        if (requestId.isBlank()) {
            Log.e("FriendVM", "cancelRequest called with empty requestId!")
            return
        }
        viewModelScope.launch {
            try {
                Log.d("FriendVM", "Cancelling request: $requestId")
                friendRepo.cancelFriendRequest(requestId)
            } catch (e: Exception) {
                Log.e("FriendVM", "Cancel failed for requestId=$requestId", e)
            }
        }
    }

    fun removeFriend(friendUserId: String) {
        viewModelScope.launch {
            try {
                friendRepo.removeFriend(uid, friendUserId)
            } catch (e: Exception) {
                Log.e("FriendVM", "Remove failed", e)
            }
        }
    }

    /**
     * Check relationship status for a user.
     * Uses direct doc lookup — no compound queries.
     */
    suspend fun getRelationship(otherUserId: String): FriendRelationship {
        if (friendRepo.areFriends(uid, otherUserId)) return FriendRelationship.FRIENDS

        val request = friendRepo.getRequestBetweenUsers(uid, otherUserId)
        if (request != null && request.status == "pending") {
            return if (request.fromUserId == uid) FriendRelationship.PENDING_SENT
                   else FriendRelationship.PENDING_RECEIVED
        }

        return FriendRelationship.NONE
    }

    // ── Helpers ─────────────────────────────────────────────────────────────

    private fun Map<String, Any>.toSearchResult(): UserSearchResult? {
        val userId = this["uid"] as? String ?: return null
        return UserSearchResult(
            userId = userId,
            displayName = this["displayName"] as? String ?: "",
            accountName = this["accountName"] as? String ?: "",
            avatarUrl = this["avatarUrl"] as? String ?: ""
        )
    }
}

/** Search result for a user. */
data class UserSearchResult(
    val userId: String,
    val displayName: String,
    val accountName: String,
    val avatarUrl: String
)

/**
 * Relationship status between current user and another user.
 * Distinguishes outgoing vs incoming pending requests.
 */
enum class FriendRelationship {
    NONE,              // No relationship
    PENDING_SENT,      // Current user sent a request (waiting for response)
    PENDING_RECEIVED,  // Current user received a request (can accept/reject)
    FRIENDS            // Already friends
}
