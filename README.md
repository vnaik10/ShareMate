<div align="center">
  <img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher_logo.webp" alt="ShareMate Logo" width="120" height="120">
  <h1>ShareMate</h1>
  <p><strong>A blazing-fast, offline-resilient expense tracking and debt simplification engine.</strong></p>
  
  <p>
    <img src="https://img.shields.io/badge/Platform-Android-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Platform: Android" />
    <img src="https://img.shields.io/badge/Language-Kotlin-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Language: Kotlin" />
    <img src="https://img.shields.io/badge/UI-Jetpack_Compose-4285F4?style=flat-square&logo=android&logoColor=white" alt="UI: Jetpack Compose" />
    <img src="https://img.shields.io/badge/Backend-Firebase-FFCA28?style=flat-square&logo=firebase&logoColor=black" alt="Backend: Firebase" />
  </p>
</div>

---

## 📖 Overview

ShareMate helps groups of friends, flatmates, and travel companions split bills seamlessly. Built with a decoupled **Clean Architecture**, the application features an **instant, offline-first user experience** and a **transaction-minimizing settlement algorithm** that simplifies complex webs of group debt into a minimal set of peer-to-peer transfers.

## ✨ Key Features

- **⚡ Zero-Latency Caching:** Custom in-memory caching layer backed by Kotlin Coroutines & Flow ensures instant tab switching and full offline write resilience.
- **🧮 Smart Debt Simplification:** An internal $\mathcal{O}(N^2)$ greedy algorithm automatically calculates the optimal path to settle all group debts with the absolute minimum number of transactions.
- **🔄 Real-Time Sync & Notifications:** Serverless Firebase Cloud Functions trigger multicast push notifications via FCM whenever new expenses are added or settled.
- **🎨 Modern UI/UX:** Fully declarative UI built entirely with **Jetpack Compose** and Material 3 design guidelines, featuring high-fidelity micro-animations via dotLottie.
- **📊 Advanced Splits:** Split bills equally, by exact amounts, or by custom percentages.

## 🛠️ Tech Stack

### Android Client
*   **Kotlin (100%)**
*   **Jetpack Compose:** State-driven declarative UI.
*   **Dagger Hilt:** Dependency Injection.
*   **Coroutines & StateFlow:** Reactive data streams and background concurrency.
*   **MVVM Clean Architecture**

### Cloud Infrastructure
*   **Firebase Authentication:** Secure user session management.
*   **Cloud Firestore:** Real-time NoSQL database.
*   **Firebase Cloud Functions (Node.js):** Background triggers for push notifications.
*   **Firebase Cloud Messaging (FCM):** High-priority push notifications.

## 🧠 How the Settlement Algorithm Works

ShareMate implements a **Greedy Debt Simplification algorithm** to ensure users make the fewest possible payments to settle up:

1. **Calculate Net Balances:** The engine aggregates every unsettled expense to determine each member's net positive (Creditor) or negative (Debtor) balance.
2. **Iterative Matching:** The algorithm continually matches the largest Creditor with the largest Debtor.
3. **Settle:** A transaction is recorded for `min(Creditor_Balance, Debtor_Balance)`, and the balances are updated. This loop continues until all balances reach `$0.00`, mathematically guaranteeing the minimum number of transactions.

## 🚀 Local Development

1. Open the project in **Android Studio (Ladybug or newer)**.
2. Ensure **JDK 17** is configured in your project settings.
3. Place your valid `google-services.json` inside the `app/` directory.
4. Sync Gradle and build the project:
   ```bash
   ./gradlew assembleDebug
