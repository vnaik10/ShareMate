package com.example.sharemate.ads

import android.content.Context
import android.content.SharedPreferences

/**
 * Manages per-space ad unlock state and daily frequency caps.
 *
 * Unlock logic (your tweaks applied):
 * 1. Unlock is **per Space** — watching an ad for Space A doesn't require another ad
 *    for Space A until the unlock expires.
 * 2. Unlock lasts **2 hours** OR is invalidated when a **new expense is added** in
 *    that space (whichever comes first).
 */
object AdPreferencesManager {

    private const val PREFS_NAME = "sharemate_ad_prefs"

    // Keys
    private const val KEY_FIRST_INSTALL_TIME = "first_install_time"
    private const val KEY_DAILY_REWARDED_COUNT = "daily_rewarded_count"
    private const val KEY_DAILY_REWARDED_DATE = "daily_rewarded_date"

    // Per-space settlement unlock: "settlement_unlock_{spaceId}" → timestamp
    private fun settlementUnlockKey(spaceId: Long) = "settlement_unlock_$spaceId"
    // Per-space expense count at unlock time: "settlement_expense_count_{spaceId}" → Int
    private fun settlementExpenseCountKey(spaceId: Long) = "settlement_expense_count_$spaceId"

    // Per-session analytics unlock (in-memory, not persisted)
    @Volatile
    private var analyticsUnlockedThisSession = false

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    // ── First Install Tracking (Grace Period) ───────────────────────────────

    fun recordFirstInstallIfNeeded(context: Context) {
        val p = prefs(context)
        if (p.getLong(KEY_FIRST_INSTALL_TIME, 0L) == 0L) {
            p.edit().putLong(KEY_FIRST_INSTALL_TIME, System.currentTimeMillis()).apply()
        }
    }

    /**
     * Returns true if the user is still within the 48-hour grace period
     * where no ads should be shown.
     */
    fun isInGracePeriod(context: Context): Boolean {
        val installTime = prefs(context).getLong(KEY_FIRST_INSTALL_TIME, 0L)
        if (installTime == 0L) return true // Not yet recorded — treat as grace
        return (System.currentTimeMillis() - installTime) < AdConstants.GRACE_PERIOD_MS
    }

    // ── Daily Frequency Cap ─────────────────────────────────────────────────

    private fun todayString(): String {
        val cal = java.util.Calendar.getInstance()
        return "${cal.get(java.util.Calendar.YEAR)}-${cal.get(java.util.Calendar.DAY_OF_YEAR)}"
    }

    fun canShowRewardedAd(context: Context): Boolean {
        if (isInGracePeriod(context)) return false
        val p = prefs(context)
        val savedDate = p.getString(KEY_DAILY_REWARDED_DATE, "") ?: ""
        val today = todayString()
        if (savedDate != today) return true // new day → reset
        val count = p.getInt(KEY_DAILY_REWARDED_COUNT, 0)
        return count < AdConstants.MAX_REWARDED_ADS_PER_DAY
    }

    fun recordRewardedAdShown(context: Context) {
        val p = prefs(context)
        val today = todayString()
        val savedDate = p.getString(KEY_DAILY_REWARDED_DATE, "") ?: ""
        val currentCount = if (savedDate == today) p.getInt(KEY_DAILY_REWARDED_COUNT, 0) else 0
        p.edit()
            .putString(KEY_DAILY_REWARDED_DATE, today)
            .putInt(KEY_DAILY_REWARDED_COUNT, currentCount + 1)
            .apply()
    }

    // ── Per-Space Settlement Unlock ─────────────────────────────────────────

    /**
     * Unlocks the settlement report for [spaceId].
     * Records the current time and the current expense count so we can
     * invalidate the unlock if a new expense is added.
     */
    fun unlockSettlement(context: Context, spaceId: Long, currentExpenseCount: Int) {
        prefs(context).edit()
            .putLong(settlementUnlockKey(spaceId), System.currentTimeMillis())
            .putInt(settlementExpenseCountKey(spaceId), currentExpenseCount)
            .apply()
    }

    /**
     * Checks if the settlement report is currently unlocked for [spaceId].
     *
     * Unlock is valid if:
     * 1. Less than 2 hours have passed since the ad was watched, AND
     * 2. No new expenses have been added (expense count hasn't changed).
     */
    fun isSettlementUnlocked(context: Context, spaceId: Long, currentExpenseCount: Int): Boolean {
        val p = prefs(context)
        val unlockTime = p.getLong(settlementUnlockKey(spaceId), 0L)
        if (unlockTime == 0L) return false

        val elapsed = System.currentTimeMillis() - unlockTime
        if (elapsed > AdConstants.SETTLEMENT_UNLOCK_DURATION_MS) return false

        val savedExpenseCount = p.getInt(settlementExpenseCountKey(spaceId), -1)
        if (savedExpenseCount != currentExpenseCount) return false

        return true
    }

    /**
     * Returns remaining unlock time in millis for UI countdown, or 0 if not unlocked.
     */
    fun remainingUnlockTimeMs(context: Context, spaceId: Long): Long {
        val unlockTime = prefs(context).getLong(settlementUnlockKey(spaceId), 0L)
        if (unlockTime == 0L) return 0L
        val remaining = AdConstants.SETTLEMENT_UNLOCK_DURATION_MS - (System.currentTimeMillis() - unlockTime)
        return if (remaining > 0) remaining else 0L
    }

    // ── Analytics Unlock (per-session, in-memory) ───────────────────────────

    fun unlockAnalytics() {
        analyticsUnlockedThisSession = true
    }

    fun isAnalyticsUnlocked(): Boolean = analyticsUnlockedThisSession
}
