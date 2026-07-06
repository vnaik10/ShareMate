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
import com.google.firebase.messaging.FirebaseMessaging
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await


@HiltViewModel
class AuthViewModel @Inject constructor(
    private val auth: FirebaseAuth,
    private val db: FirebaseFirestore
) : ViewModel() {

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

    private val _currentUserDisplayName = MutableStateFlow(auth.currentUser?.displayName)
    val currentUserDisplayName: StateFlow<String?> = _currentUserDisplayName.asStateFlow()

    val currentUserEmail: String?
        get() = auth.currentUser?.email

    val currentUserPhotoUrl: String?
        get() = auth.currentUser?.photoUrl?.toString()

    val loginProvider: String
        get() {
            val providers = auth.currentUser?.providerData ?: return "Email"
            for (info in providers) {
                if (info.providerId == "google.com") return "Google"
                if (info.providerId == "password") return "Email"
            }
            return "Email"
        }

    // Avatar URL stored in Firestore
    private val _avatarUrl = MutableStateFlow<String?>(null)
    val avatarUrl: StateFlow<String?> = _avatarUrl.asStateFlow()

    // Account name (unique handle) from Firestore
    private val _accountName = MutableStateFlow<String?>(null)
    val accountName: StateFlow<String?> = _accountName.asStateFlow()

    // Loading state for save operations
    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    init {

        checkAuthState()
    }

    /**
     * Fetches the current FCM device token and saves it to Firestore.
     * Called after every successful authentication to keep the token fresh.
     */
    private fun saveFcmToken() {
        val uid = auth.currentUser?.uid ?: return
        viewModelScope.launch {
            try {
                val token = FirebaseMessaging.getInstance().token.await()
                db.collection("users").document(uid)
                    .update("fcmToken", token).await()
                Log.d("AuthViewModel", "FCM token saved for $uid")
            } catch (e: Exception) {
                Log.e("AuthViewModel", "Failed to save FCM token", e)
            }
        }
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
                    // Check if the user has an accountName in Firestore
                    val doc = db.collection("users").document(user.uid).get().await()
                    val savedAccountName = doc.getString("accountName") ?: doc.getString("username")
                    _hasUsername.value = !savedAccountName.isNullOrBlank()
                    _currentUserDisplayName.value = user.displayName
                    _accountName.value = savedAccountName
                    _avatarUrl.value = doc.getString("avatarUrl")
                    saveFcmToken()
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
                    // New user — create a basic user document (accountName set later)
                    val userData = hashMapOf(
                        "uid" to user.uid,
                        "displayName" to (user.displayName ?: ""),
                        "email" to (user.email ?: ""),
                        "photoUrl" to (user.photoUrl?.toString() ?: ""),
                        "accountName" to "",
                        "createdAt" to System.currentTimeMillis()
                    )
                    db.collection("users").document(user.uid).set(userData).await()
                    _hasUsername.value = false
                } else {
                    // Returning user — check if they have an accountName or legacy username
                    val savedAccountName = doc.getString("accountName") ?: doc.getString("username")
                    _hasUsername.value = !savedAccountName.isNullOrBlank()
                    _accountName.value = savedAccountName
                    _avatarUrl.value = doc.getString("avatarUrl")
                }

                _isSignedIn.value = true
                _currentUserDisplayName.value = user.displayName
                saveFcmToken()
            }
        } else {
            _authError.value = "Unexpected credential type received."
        }
        _isLoading.value = false
    }

    /**
     * Signs in with email and password.
     */
    fun signInWithEmailAndPassword(email: String, password: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                _authError.value = null
                
                val result = auth.signInWithEmailAndPassword(email, password).await()
                val user = result.user
                
                if (user != null) {
                    val doc = db.collection("users").document(user.uid).get().await()
                    if (doc.exists()) {
                        val savedAccountName = doc.getString("accountName") ?: doc.getString("username")
                        _hasUsername.value = !savedAccountName.isNullOrBlank()
                        _accountName.value = savedAccountName
                        _avatarUrl.value = doc.getString("avatarUrl")
                    } else {
                        _hasUsername.value = false
                    }
                    
                    _isSignedIn.value = true
                    _currentUserDisplayName.value = user.displayName
                    saveFcmToken()
                    onSuccess()
                }
            } catch (e: Exception) {
                Log.e("AuthViewModel", "Sign-in with email failed", e)
                _authError.value = e.message ?: "Sign-in failed. Please try again."
            } finally {
                _isLoading.value = false
            }
        }
    }

    /**
     * Creates a new user with email and password.
     */
    fun signUpWithEmailAndPassword(email: String, password: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                _authError.value = null
                
                val result = auth.createUserWithEmailAndPassword(email, password).await()
                val user = result.user
                
                if (user != null) {
                    val userData = hashMapOf(
                        "uid" to user.uid,
                        "displayName" to (user.displayName ?: ""),
                        "email" to (user.email ?: ""),
                        "photoUrl" to (user.photoUrl?.toString() ?: ""),
                        "accountName" to "",
                        "createdAt" to System.currentTimeMillis()
                    )
                    db.collection("users").document(user.uid).set(userData).await()
                    
                    _hasUsername.value = false
                    _isSignedIn.value = true
                    _currentUserDisplayName.value = user.displayName
                    saveFcmToken()
                    
                    onSuccess()
                }
            } catch (e: Exception) {
                Log.e("AuthViewModel", "Sign-up with email failed", e)
                _authError.value = e.message ?: "Sign-up failed. Please try again."
            } finally {
                _isLoading.value = false
            }
        }
    }

    /**
     * Saves a chosen accountName and displayName to Firestore for the current user.
     */
    fun saveUserProfile(accountName: String, displayName: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        val uid = auth.currentUser?.uid ?: return onError("Not authenticated")
        viewModelScope.launch {
            try {
                val profileUpdates = com.google.firebase.auth.userProfileChangeRequest {
                    this.displayName = displayName
                }
                auth.currentUser?.updateProfile(profileUpdates)?.await()

                db.collection("users").document(uid)
                    .update(
                        mapOf(
                            "accountName" to accountName,
                            "displayName" to displayName
                        )
                    )
                    .await()
                _hasUsername.value = true
                _currentUserDisplayName.value = displayName
                _accountName.value = accountName
                onSuccess()
            } catch (e: Exception) {
                onError(e.message ?: "Failed to save profile")
            }
        }
    }

    /**
     * Updates display name, account name, and avatar URL in Firebase Auth + Firestore.
     * Used from the Edit Profile bottom sheet.
     */
    fun updateProfile(
        displayName: String,
        accountName: String,
        avatarUrl: String?,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val uid = auth.currentUser?.uid ?: return onError("Not authenticated")
        viewModelScope.launch {
            try {
                _isSaving.value = true

                // Update Firebase Auth display name
                val profileUpdates = com.google.firebase.auth.userProfileChangeRequest {
                    this.displayName = displayName
                }
                auth.currentUser?.updateProfile(profileUpdates)?.await()

                // Build Firestore update map
                val updates = mutableMapOf<String, Any>(
                    "displayName" to displayName,
                    "accountName" to accountName
                )
                if (!avatarUrl.isNullOrBlank()) {
                    updates["avatarUrl"] = avatarUrl
                }

                db.collection("users").document(uid).update(updates).await()

                // Update local state
                _currentUserDisplayName.value = displayName
                _accountName.value = accountName
                _avatarUrl.value = avatarUrl
                _hasUsername.value = accountName.isNotBlank()

                onSuccess()
            } catch (e: Exception) {
                Log.e("AuthViewModel", "updateProfile failed", e)
                onError(e.message ?: "Failed to update profile")
            } finally {
                _isSaving.value = false
            }
        }
    }

    /**
     * Checks if an accountName is already taken by another user.
     */
    fun checkAccountNameAvailability(
        accountName: String,
        onResult: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val snapshotNew = db.collection("users")
                    .whereEqualTo("accountName", accountName)
                    .get()
                    .await()
                val snapshotLegacy = db.collection("users")
                    .whereEqualTo("username", accountName)
                    .get()
                    .await()
                onResult(snapshotNew.isEmpty && snapshotLegacy.isEmpty)
            } catch (e: Exception) {
                onResult(false)
            }
        }
    }

    /**
     * Checks if an email is already registered via Firestore and fallback to Firebase Auth.
     */
    fun checkEmailExists(email: String, onResult: (exists: Boolean, error: String?) -> Unit) {
        viewModelScope.launch {
            try {
                val snapshot = db.collection("users")
                    .whereEqualTo("email", email)
                    .limit(1)
                    .get()
                    .await()
                
                if (!snapshot.isEmpty) {
                    onResult(true, null)
                    return@launch
                }

                val result = auth.fetchSignInMethodsForEmail(email).await()
                val methods = result.signInMethods
                if (!methods.isNullOrEmpty()) {
                    onResult(true, null)
                } else {
                    onResult(false, null)
                }
            } catch (e: com.google.firebase.auth.FirebaseAuthInvalidCredentialsException) {
                // Firebase rejected the email format — not a network issue
                Log.w("AuthViewModel", "Invalid email format rejected by Firebase", e)
                onResult(false, "INVALID_EMAIL")
            } catch (e: IllegalArgumentException) {
                // Malformed email passed to Firebase API
                Log.w("AuthViewModel", "Malformed email argument", e)
                onResult(false, "INVALID_EMAIL")
            } catch (e: Exception) {
                Log.e("AuthViewModel", "checkEmailExists failed", e)
                val msg = e.message?.lowercase() ?: ""
                if (msg.contains("email") && (msg.contains("invalid") || msg.contains("format") || msg.contains("badly"))) {
                    onResult(false, "INVALID_EMAIL")
                } else {
                    onResult(false, e.message ?: "Failed to verify email")
                }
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
        _currentUserDisplayName.value = null
        _accountName.value = null
        _avatarUrl.value = null
    }

    /** Clears the current auth error */
    fun clearError() {
        _authError.value = null
    }
}
