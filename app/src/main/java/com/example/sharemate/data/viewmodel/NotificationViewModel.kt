package com.example.sharemate.data.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.sharemate.data.entity.NotificationEntity
import com.example.sharemate.data.repo.NotificationRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

/**
 * ViewModel powering the Notification Center screen and the bell badge.
 *
 * Observes the current user's notifications collection in real-time via
 * [NotificationRepository] and exposes reactive state for the UI.
 */
@HiltViewModel
class NotificationViewModel @Inject constructor(
    private val repository: NotificationRepository,
    private val auth: FirebaseAuth
) : ViewModel() {

    private val _currentUserId = MutableStateFlow<String?>(auth.uid)

    init {
        auth.addAuthStateListener { firebaseAuth ->
            _currentUserId.value = firebaseAuth.uid
        }
    }

    // ── Reactive notification stream ────────────────────────────────────────

    @OptIn(ExperimentalCoroutinesApi::class)
    val notifications: StateFlow<List<NotificationEntity>> = _currentUserId
        .flatMapLatest { uid ->
            if (uid != null) repository.getNotifications(uid) else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val unreadCount: StateFlow<Int> = notifications
        .map { list -> list.count { !it.isRead } }
        .stateIn(viewModelScope, SharingStarted.Lazily, 0)

    // ── Actions ─────────────────────────────────────────────────────────────

    fun markAsRead(notificationId: String) {
        val uid = _currentUserId.value ?: return
        viewModelScope.launch {
            repository.markAsRead(uid, notificationId)
        }
    }

    fun markAllAsRead() {
        val uid = _currentUserId.value ?: return
        viewModelScope.launch {
            repository.markAllAsRead(uid)
        }
    }

    fun deleteNotification(notificationId: String) {
        val uid = _currentUserId.value ?: return
        viewModelScope.launch {
            repository.deleteNotification(uid, notificationId)
        }
    }

    fun clearAll() {
        val uid = _currentUserId.value ?: return
        viewModelScope.launch {
            repository.clearAllNotifications(uid)
        }
    }
}

