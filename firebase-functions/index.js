/**
 * ShareMate Cloud Functions — Push Notification Backend
 *
 * DEPLOYMENT:
 *   1. Install Firebase CLI: npm install -g firebase-tools
 *   2. Login: firebase login
 *   3. Initialize: firebase init functions (select your project)
 *   4. Copy this file to functions/index.js
 *   5. Deploy: firebase deploy --only functions
 *
 * FIRESTORE STRUCTURE EXPECTED:
 *   expenses/{expenseId}  → { spaceId, paidById, description, amount, ... }
 *   members/{memberId}    → { spaceId, userId, name, ... }
 *   spaces/{spaceId}      → { name, currencySymbol, ... }
 *   users/{userId}        → { fcmToken, displayName, ... }
 *
 * FLOW:
 *   1. New expense created → onExpenseCreated triggers
 *   2. Fetch the space details (name, currency)
 *   3. Fetch all members of the space
 *   4. Identify the payer's name using paidById
 *   5. Collect userId of all OTHER members (exclude payer)
 *   6. Fetch each user's fcmToken
 *   7. Send data-only push notification via FCM
 */

const { onDocumentCreated } = require("firebase-functions/v2/firestore");
const { initializeApp } = require("firebase-admin/app");
const { getFirestore } = require("firebase-admin/firestore");
const { getMessaging } = require("firebase-admin/messaging");
const logger = require("firebase-functions/logger");

initializeApp();

const db = getFirestore();
const messaging = getMessaging();

// ─────────────────────────────────────────────────────────────────────────────
//  Trigger: New expense created
// ─────────────────────────────────────────────────────────────────────────────
exports.onExpenseCreated = onDocumentCreated("expenses/{expenseId}", async (event) => {
    const expense = event.data?.data();
    if (!expense) {
        logger.warn("No expense data found in event");
        return null;
    }

    const { spaceId, paidById, description, amount } = expense;
    const expenseId = event.params.expenseId;

    logger.info(`New expense: ${description} (${amount}) in space ${spaceId}`);

    try {
        // ── 1. Fetch space details ──────────────────────────────────────
        const spaceDoc = await db.collection("spaces").doc(String(spaceId)).get();
        const spaceName = spaceDoc.exists ? spaceDoc.data().name : "Unknown Space";
        const currencySymbol = spaceDoc.exists ? (spaceDoc.data().currencySymbol || "₹") : "₹";

        // ── 2. Fetch all members of this space ──────────────────────────
        const membersSnapshot = await db.collection("members")
            .where("spaceId", "==", spaceId)
            .get();

        if (membersSnapshot.empty) {
            logger.info("No members found for space, skipping notifications");
            return null;
        }

        // ── 3. Identify payer name and collect other members' userIds ────
        let payerName = "Someone";
        const targetUserIds = [];

        membersSnapshot.forEach((doc) => {
            const member = doc.data();
            if (member.id === paidById) {
                payerName = member.name || "Someone";
            } else if (member.userId && member.userId.length > 0) {
                targetUserIds.push(member.userId);
            }
        });

        if (targetUserIds.length === 0) {
            logger.info("No other registered users to notify");
            return null;
        }

        // ── 4. Fetch FCM tokens for target users ────────────────────────
        const tokens = [];
        for (const userId of targetUserIds) {
            const userDoc = await db.collection("users").doc(userId).get();
            if (userDoc.exists) {
                const token = userDoc.data().fcmToken;
                if (token && token.length > 0) {
                    tokens.push(token);
                }
            }
        }

        if (tokens.length === 0) {
            logger.info("No FCM tokens found for target users");
            return null;
        }

        // ── 5. Build data payload ───────────────────────────────────────
        const formattedAmount = `${currencySymbol}${parseFloat(amount).toFixed(2)}`;
        const payload = {
            data: {
                type: "EXPENSE_ADDED",
                title: "New Expense",
                body: `${payerName} added ${formattedAmount} for "${description}"`,
                spaceId: String(spaceId),
                spaceName: spaceName,
                expenseId: String(expenseId),
                amount: String(amount),
                paidBy: payerName,
            },
        };

        // ── 6. Send to all tokens ───────────────────────────────────────
        const message = {
            ...payload,
            tokens: tokens,
            android: {
                priority: "high",
            },
        };

        const response = await messaging.sendEachForMulticast(message);

        logger.info(
            `Sent ${response.successCount}/${tokens.length} notifications ` +
            `(${response.failureCount} failures)`
        );

        // Clean up invalid tokens
        if (response.failureCount > 0) {
            response.responses.forEach((resp, idx) => {
                if (!resp.success) {
                    const errorCode = resp.error?.code;
                    if (
                        errorCode === "messaging/invalid-registration-token" ||
                        errorCode === "messaging/registration-token-not-registered"
                    ) {
                        logger.info(`Removing invalid token: ${tokens[idx].substring(0, 10)}...`);
                        // Find the user with this token and clear it
                        db.collection("users")
                            .where("fcmToken", "==", tokens[idx])
                            .get()
                            .then((snap) => {
                                snap.forEach((doc) => {
                                    doc.ref.update({ fcmToken: "" });
                                });
                            });
                    }
                }
            });
        }

        return null;
    } catch (error) {
        logger.error("Failed to send push notifications", error);
        return null;
    }
});

// ─────────────────────────────────────────────────────────────────────────────
//  Trigger: Settlement marked as paid
//  (Triggered when an expense document is updated with isSettled = true)
// ─────────────────────────────────────────────────────────────────────────────
// NOTE: This is documented for future use. To enable it:
// 1. Uncomment the code below
// 2. Deploy with: firebase deploy --only functions
//
// exports.onSettlementPaid = onDocumentUpdated("expenses/{expenseId}", async (event) => {
//     const before = event.data?.before?.data();
//     const after = event.data?.after?.data();
//     if (!before || !after) return null;
//     if (before.isSettled === true || after.isSettled !== true) return null;
//     // ... similar logic to onExpenseCreated but with SETTLEMENT_PAID type
// });

// ─────────────────────────────────────────────────────────────────────────────
//  Trigger: New Friend Request
// ─────────────────────────────────────────────────────────────────────────────
exports.onFriendRequestCreated = onDocumentCreated("friendRequests/{pairId}", async (event) => {
    const request = event.data?.data();
    if (!request) return null;

    // Only notify if it's a new pending request
    if (request.status !== "pending") return null;

    const { toUserId, fromDisplayName } = request;

    logger.info(`New friend request to ${toUserId} from ${fromDisplayName}`);

    try {
        // Fetch the recipient's FCM token
        const userDoc = await db.collection("users").doc(toUserId).get();
        if (!userDoc.exists) {
            logger.info("Recipient user doc not found");
            return null;
        }

        const token = userDoc.data().fcmToken;
        if (!token) {
            logger.info("No FCM token found for recipient");
            return null;
        }

        // Build data payload
        const payload = {
            data: {
                type: "FRIEND_REQUEST",
                title: "New Friend Request",
                body: `${fromDisplayName} sent you a friend request.`,
            },
        };

        const message = {
            ...payload,
            token: token,
            android: {
                priority: "high",
            },
        };

        const response = await messaging.send(message);
        logger.info(`Successfully sent friend request notification: ${response}`);

        return null;
    } catch (error) {
        logger.error("Failed to send friend request notification", error);
        return null;
    }
});
