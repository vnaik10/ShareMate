package com.example.sharemate.data.viewmodel

import android.content.Context
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetCredentialResponse
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.sharemate.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/**
 * AuthViewModel — manages Firebase Authentication state and Google Sign-In flow.
 *
 * Uses the modern Credential Manager API (replaces deprecated GoogleSignInClient)
 * with Google Identity library for token retrieval.
 */
class AuthViewModel : ViewModel() {

    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()

    // --- Auth state ---
    private val _isSignedIn = MutableStateFlow(auth.currentUser != null)
    val isSignedIn: StateFlow<Boolean> = _isSignedIn.asStateFlow()

    private val _isLoading = MutableStateFlow(true) // true while checking initial state
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _hasUsername = MutableStateFlow(false)
    val hasUsername: StateFlow<Boolean> = _hasUsername.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    // Current user's UID for data scoping
    val currentUserId: String?
        get() = auth.currentUser?.uid

    val currentUserDisplayName: String?
        get() = auth.currentUser?.displayName

    val currentUserEmail: String?
        get() = auth.currentUser?.email

    val currentUserPhotoUrl: String?
        get() = auth.currentUser?.photoUrl?.toString()

    init {
        // Check initial auth state on creation
        checkAuthState()
    }

    /**
     * Checks if user is signed in and if they have a username set in Firestore.
     * Called on app launch to determine the correct start destination.
     */
    private fun checkAuthState() {
        viewModelScope.launch {
            try {
                val user = auth.currentUser
                if (user != null) {
                    _isSignedIn.value = true
                    // Check if the user has a username in Firestore
                    val doc = db.collection("users").document(user.uid).get().await()
                    val username = doc.getString("username")
                    _hasUsername.value = !username.isNullOrBlank()
                } else {
                    _isSignedIn.value = false
                    _hasUsername.value = false
                }
            } catch (e: Exception) {
                Log.e("AuthViewModel", "Error checking auth state", e)
                _isSignedIn.value = false
                _hasUsername.value = false
            } finally {
                _isLoading.value = false
            }
        }
    }

    /**
     * Initiates Google Sign-In using the modern Credential Manager API.
     * On success, the Google ID token is exchanged for a Firebase credential.
     */
    fun signInWithGoogle(context: Context) {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                _authError.value = null

                val credentialManager = CredentialManager.create(context)

                // Build the Google ID option with the Web Client ID from strings.xml
                val googleIdOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false) // Show all accounts, not just previously authorized
                    .setServerClientId(context.getString(R.string.web_client_id))
                    .setAutoSelectEnabled(false) // Let user choose account explicitly
                    .build()

                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(googleIdOption)
                    .build()

                // Launch the Credential Manager UI
                val result: GetCredentialResponse = credentialManager.getCredential(
                    request = request,
                    context = context
                )

                // Handle the credential response
                handleSignInResult(result)

            } catch (e: Exception) {
                Log.e("AuthViewModel", "Google Sign-In failed", e)
                _authError.value = e.message ?: "Sign-in failed. Please try again."
                _isLoading.value = false
            }
        }
    }

    /**
     * Processes the Credential Manager response — extracts the Google ID token
     * and exchanges it for a Firebase credential.
     */
    private suspend fun handleSignInResult(result: GetCredentialResponse) {
        val credential = result.credential

        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
            val idToken = googleIdTokenCredential.idToken

            // Exchange the Google ID token for a Firebase credential
            val firebaseCredential = GoogleAuthProvider.getCredential(idToken, null)
            val authResult = auth.signInWithCredential(firebaseCredential).await()
            val user = authResult.user

            if (user != null) {
                // Check if user document already exists (returning user)
                val doc = db.collection("users").document(user.uid).get().await()
                if (!doc.exists()) {
                    // New user — create a basic user document (username set later)
                    val userData = hashMapOf(
                        "uid" to user.uid,
                        "displayName" to (user.displayName ?: ""),
                        "email" to (user.email ?: ""),
                        "photoUrl" to (user.photoUrl?.toString() ?: ""),
                        "username" to "",
                        "createdAt" to System.currentTimeMillis()
                    )
                    db.collection("users").document(user.uid).set(userData).await()
                    _hasUsername.value = false
                } else {
                    // Returning user — check if they have a username
                    val username = doc.getString("username")
                    _hasUsername.value = !username.isNullOrBlank()
                }

                _isSignedIn.value = true
            }
        } else {
            _authError.value = "Unexpected credential type received."
        }
        _isLoading.value = false
    }

    /**
     * Saves a chosen username to Firestore for the current user.
     */
    fun saveUsername(username: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        val uid = auth.currentUser?.uid ?: return onError("Not authenticated")
        viewModelScope.launch {
            try {
                db.collection("users").document(uid)
                    .update("username", username)
                    .await()
                _hasUsername.value = true
                onSuccess()
            } catch (e: Exception) {
                onError(e.message ?: "Failed to save username")
            }
        }
    }

    /**
     * Checks if a username is already taken by another user.
     */
    fun checkUsernameAvailability(
        username: String,
        onResult: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val snapshot = db.collection("users")
                    .whereEqualTo("username", username)
                    .get()
                    .await()
                onResult(snapshot.isEmpty)
            } catch (e: Exception) {
                onResult(false)
            }
        }
    }

    /**
     * Signs out the current user from Firebase Auth.
     */
    fun signOut() {
        auth.signOut()
        _isSignedIn.value = false
        _hasUsername.value = false
    }

    /** Clears the current auth error */
    fun clearError() {
        _authError.value = null
    }
}
