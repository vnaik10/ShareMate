# ShareMate — Project Documentation & Architectural Blueprint

Welcome to the official developer documentation for **ShareMate**, a premium Android application designed to track shared group expenses, manage friendships, and simplify group settlements.

---

## Table of Contents
1. [Overview](#1-overview)
2. [High-Level Architecture](#2-high-level-architecture)
3. [Technology Stack](#3-technology-stack)
4. [Caching & Synchronization Strategy](#4-caching--synchronization-strategy)
5. [Database Schema & Expense Splits](#5-database-schema--expense-splits)
6. [Debt Settlement Algorithm](#6-debt-settlement-algorithm)
7. [Cloud Functions & Push Notifications](#7-cloud-functions--push-notifications)
8. [Local Development & Deployment Guide](#8-local-development--deployment-guide)

---

## 1. Overview

ShareMate helps groups of friends, flatmates, and travel companions split bills easily. The key value proposition of the app is its **instant, offline-resilient user experience** and its **transaction-minimizing settlement system** which simplifies complicated webs of debt into a minimal set of peer-to-peer transfers.

---

## 2. High-Level Architecture

The project follows a decoupled, clean architecture pattern separated into a native client layer and a cloud-based serverless layer.

```
+--------------------------------------------------------------------+
|                         ANDROID CLIENT                             |
|                                                                    |
|  +--------------------------------------------------------------+  |
|  |                     Jetpack Compose UI                       |  |
|  +------------------------------^-------------------------------+  |
|                                 | Observes Streams                 |
|  +------------------------------v-------------------------------+  |
|  |                       Hilt ViewModels                        |  |
|  +------------------------------^-------------------------------+  |
|                                 | Requests States                  |
|  +------------------------------v-------------------------------+  |
|  |                  Repositories (Cache-First)                  |  |
|  +--------------------------------------------------------------+  |
+---------------------------------|----------------------------------+
                                  | WebSocket Live Stream
+---------------------------------v----------------------------------+
|                     FIREBASE CLOUD BACKEND                         |
|                                                                    |
|  +-------------------+  +-------------------+  +----------------+  |
|  |   Auth Service    |  | Firestore Database|  | Cloud Messages |  |
|  +-------------------+  +---------|---------+  +--------^-------+  |
|                                   | Trigger             |          |
|                         +---------v---------+           |          |
|                         |  Cloud Functions  |-----------+          |
|                         +-------------------+                      |
+--------------------------------------------------------------------+
```

*   **UI Layer:** Composed of declarative Jetpack Compose layouts. Screens and Bottom Sheets listen to states emitted by ViewModels and propagate user actions downward.
*   **Domain & Data Layer:** Handled by Hilt-injected Repositories. The repositories query remote collections, handle data transformations, and manage in-memory caching.
*   **Backend Layer:** Serverless storage and auth handled directly via Firebase SDKs, with computational flows managed by Node.js Google Cloud Functions.

---

## 3. Technology Stack

### A. Mobile Application (Android)
*   **Kotlin:** 100% of the codebase, utilizing modern functional patterns and language constructs.
*   **Jetpack Compose:** For building state-driven custom views, leveraging Material 3 guidelines.
*   **Dagger Hilt:** Controls Dependency Injection (DI). Singleton repositories, database, and auth instances are configured inside [DataModule.kt](file:///e:/Bug%20%21Found/ShareMate/app/src/main/java/com/example/sharemate/di/DataModule.kt) and injected directly into constructors.
*   **Kotlin Coroutines & Flow:** Manages background execution and reactively streams real-time database modifications to the UI using `StateFlow` and `SharedFlow`.
*   **Google Mobile Ads SDK (AdMob):** Integrates rewarded video ad gates that unlock premium modules (like settlement reports and analytics) using local shared preference rules.
*   **dotLottie for Compose:** Runs high-fidelity micro-animations for interactive screens and empty states.

### B. Cloud Services (Backend)
*   **Firebase Authentication:** Validates user identity and handles secure session states.
*   **Firebase Cloud Firestore:** A real-time NoSQL database holding all application records.
*   **Firebase Cloud Messaging (FCM):** Transmits high-priority push notification tokens.
*   **Firebase Cloud Functions (v2):** Uses Node.js triggers to run secure operations off the client device (e.g., triggering multicast pushes on database updates).

---

## 4. Caching & Synchronization Strategy

To ensure zero-latency tab switching and full offline functionality, ShareMate implements a custom **Cache-First Architecture** inside [ExpenseRepository.kt](file:///e:/Bug%20%21Found/ShareMate/app/src/main/java/com/example/sharemate/data/repo/ExpenseRepository.kt):

```kotlin
// In-Memory cache map inside ExpenseRepository
private val membersCache = ConcurrentHashMap<Long, MutableStateFlow<List<MemberEntity>?>>()
private val membersListeners = ConcurrentHashMap<Long, ListenerRegistration>()
```

### Key Lifecycle Rules:
1.  **Cache Hits:** When a ViewModel requests a data stream (e.g., `getMembersBySpace(spaceId)`), the repository checks the `ConcurrentHashMap`. If the stream exists, it immediately returns the cached flow.
2.  **Listener Deduping:** Only one active socket listener is established per database query. Even if multiple screens observe the same `spaceId`, they share the single listener, which conserves Firestore read costs.
3.  **Offline Read/Write Resilience:** 
    *   Firestore's local snapshot caching allows users to access cached records without network access.
    *   Offline writes are queued in sequence and synchronized automatically when a network connection is re-established.
    *   If database exceptions or permission violations occur, the repository pipes them to an `errorState` flow so the UI can prompt the user.

---

## 5. Database Schema & Expense Splits

### A. Collections Layout

*   **`users/{userId}`**: Profiles containing FCM tokens.
*   **`spaces/{spaceId}`**: Contains metadata of shared groups (admin roles, currencies, owner ID, member lists).
*   **`members/{memberId}`**: Map of participants linked to a Firestore space (with optional user accounts).
*   **`expenses/{expenseId}`**: Atomic splits of bills.

### B. Expense Decomposition

To avoid maintaining large, mutable arrays inside single documents (which can hit document size limits and lead to indexing issues), ShareMate decomposes bills. For a bill split among $K$ members (excluding the payer):

*   The client calculates individual split shares.
*   The client creates **$K$ individual documents** inside the `expenses` collection.
*   Each decomposed document maps the exact pairwise relationship:
    *   `paidById`: Payer member ID.
    *   `paidForId`: Debtor member ID.
    *   `amount`: The debtor's calculated split share.
    *   `isSettled`: Indicates if the payment has been finalized.

### C. Split Mode Implementations

| Split Mode | Formula / Logic | Validation Rule |
| :--- | :--- | :--- |
| **Split Equally (`SplitMode.EQUAL`)** | $\text{Share} = \frac{\text{Total Bill}}{\text{Count of split targets}}$ | Done automatically by counting active members. |
| **Split by Percentage (`SplitMode.PERCENTAGE`)** | $\text{Share} = \text{Total Bill} \times \frac{\text{Custom Percentage}}{100}$ | Sum of custom percentages must equal $100\%$. |
| **Split by Exact Amount (`SplitMode.EXACT`)** | $\text{Share} = \text{Manual Amount Entered}$ | Sum of manually entered shares must equal the total bill. |

---

## 6. Debt Settlement Algorithm

ShareMate features a **Greedy Debt Simplification algorithm** designed to settle all outstanding balances inside a space using the minimum number of total transactions.

### A. Core Mathematical Loop

1.  **Accumulate Net Balances:**
    For each member $M$ inside a space, aggregate all unsettled expenses:
    $$\text{Balance}(M) = \sum \text{Expenses where } M \text{ is paidById} - \sum \text{Expenses where } M \text{ is paidForId}$$
    
    *   Members with a balance $> 0.01$ are **Creditors**.
    *   Members with a balance $< -0.01$ are **Debtors**.

2.  **Greedy Simplification Loop:**
    While creditors and debtors exist:
    *   Find the largest creditor $C$ (maximum positive balance).
    *   Find the largest debtor $D$ (most negative balance / largest debt).
    *   Calculate the transaction amount:
        $$\text{Amount} = \min(\text{Balance}(C), |\text{Balance}(D)|)$$
    *   Record a settlement path: **$D$ pays $C$ the calculated $\text{Amount}$**.
    *   Update running balances:
        $$\text{Balance}(C) \leftarrow \text{Balance}(C) - \text{Amount}$$
        $$\text{Balance}(D) \leftarrow \text{Balance}(D) + \text{Amount}$$
    *   Remove settled members ($\text{Balance} \approx 0.00$) from active sets.

### B. Computational Complexity
*   **Time Complexity:** $\mathcal{O}(N^2)$ (where $N$ is the number of members in the space). Since each iteration resolves at least one user's balance, the loop runs at most $N-1$ times. Finding the max creditor and debtor in each run takes $\mathcal{O}(N)$ comparisons.
*   **Space Complexity:** $\mathcal{O}(N)$ to duplicate and track the running balance map.

---

## 7. Cloud Functions & Push Notifications

A serverless background worker triggers push notifications when data changes in Firestore. The implementation details are in [index.js](file:///e:/Bug%20!Found/ShareMate/firebase-functions/index.js):

### Notification Types:
1.  **Expense Added Trigger (`onExpenseCreated`):**
    Triggered when a new document is written to the `expenses` collection.
    *   Fetches space and member lists.
    *   Identifies the payer's display name and extracts the target user IDs.
    *   Queries `users` to collect active `fcmToken` values.
    *   Dispatches a multicast notification to all members except the payer.
    *   Cleans up stale or invalid tokens returned by FCM.
2.  **Friend Requests Trigger (`onFriendRequestCreated`):**
    Triggered when a new document is written to `friendRequests`.
    *   Fetches the recipient's FCM token.
    *   Dispatches an notification alert to the receiver.

---

## 8. Local Development & Deployment Guide

### A. Android Client Requirements
1.  Open the project in **Android Studio (Ladybug or newer)**.
2.  Ensure you have **JDK 17** configured under settings.
3.  Place a valid `google-services.json` inside the `app/` folder.
4.  Run a gradle sync and build the project using:
    ```powershell
    ./gradlew assembleDebug
    ```

### B. Deploying Cloud Functions
To deploy the backend triggers, make sure you have the Firebase CLI installed:

1.  Navigate to the functions directory:
    ```bash
    cd firebase-functions
    ```
2.  Install dependencies:
    ```bash
    npm install
    ```
3.  Authenticate and select your Firebase target project:
    ```bash
    firebase login
    firebase use --add <your-project-id>
    ```
4.  Deploy your Firestore rules and Cloud Functions:
    ```bash
    firebase deploy --only functions
    ```
