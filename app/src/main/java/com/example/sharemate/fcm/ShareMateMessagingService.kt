package com.example.sharemate.fcm

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/**
 * Firebase Cloud Messaging service that handles:
 *
 * 1. **Token refresh** — saves the new token to Firestore under
 *    `users/{uid}/fcmToken` so the Cloud Function can look it up.
 *
 * 2. **Data message reception** — extracts the payload and delegates
 *    to [NotificationBuilderUtil] to show a system notification.
 *
 * This service is registered in AndroidManifest.xml with
 * `com.google.firebase.MESSAGING_EVENT` intent filter.
 */
class ShareMateMessagingService : FirebaseMessagingService() {

    companion object {
        private const val TAG = "ShareMateFCM"
    }

    // ── Token management ────────────────────────────────────────────────────

    /**
     * Called when FCM generates a new token (first install, token rotation,
     * data clear, app reinstall). We immediately persist it to Firestore.
     */
    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(TAG, "New FCM token: $token")
        saveFcmTokenToFirestore(token)
    }

    /**
     * Saves the FCM token to the current user's Firestore document.
     * If no user is signed in, the token is silently dropped —
     * it will be saved again when they sign in.
     */
    private fun saveFcmTokenToFirestore(token: String) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        FirebaseFirestore.getInstance()
            .collection("users")
            .document(uid)
            .update("fcmToken", token)
            .addOnSuccessListener { Log.d(TAG, "FCM token saved for user $uid") }
            .addOnFailureListener { e -> Log.e(TAG, "Failed to save FCM token", e) }
    }

    // ── Message handling ────────────────────────────────────────────────────

    /**
     * Called when a message is received from the Cloud Function.
     * We only handle **data payloads** (not notification payloads)
     * so we have full control over display in all app states.
     */
    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        Log.d(TAG, "Message received: ${message.data}")

        val data = message.data
        if (data.isEmpty()) return

        val type        = data["type"] ?: "UNKNOWN"
        val title       = data["title"] ?: "ShareMate"
        val body        = data["body"] ?: "You have a new update"
        val spaceId     = data["spaceId"]
        val spaceName   = data["spaceName"]

        NotificationBuilderUtil.showNotification(
            context   = applicationContext,
            type      = type,
            title     = title,
            body      = body,
            spaceId   = spaceId,
            spaceName = spaceName
        )
    }
}
