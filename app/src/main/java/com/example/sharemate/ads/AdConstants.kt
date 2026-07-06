package com.example.sharemate.ads

/**
 * Centralized ad configuration for ShareMate.
 *
 * Ad IDs below are **Google-provided test IDs** — safe for development.
 * Replace with real production IDs before releasing to Play Store.
 */
object AdConstants {

    // ── AdMob Application ID ────────────────────────────────────────────────
    const val ADMOB_APP_ID = "ca-app-pub-4157406791459905~3128126758"

    // ── Rewarded Video Ad Unit IDs ──────────────────────────────────────────
    // TODO: Switch back to production IDs once AdMob activates your ad unit (few hours):
    //   const val REWARDED_SETTLEMENT = "ca-app-pub-4157406791459905/9414562411"
    /** Using Google test ID temporarily until real ad unit activates */
    const val REWARDED_SETTLEMENT = "ca-app-pub-3940256099942544/5224354917"
    const val REWARDED_ANALYTICS  = "ca-app-pub-3940256099942544/5224354917"
    const val REWARDED_PDF_EXPORT = "ca-app-pub-3940256099942544/5224354917"

    // ── Unlock Durations ────────────────────────────────────────────────────
    /** Settlement report stays unlocked for 2 hours per space (or until new expense). */
    const val SETTLEMENT_UNLOCK_DURATION_MS = 2 * 60 * 60 * 1000L  // 2 hours

    /** Analytics unlocks for the entire app session (managed in-memory). */

    // ── Frequency Caps ──────────────────────────────────────────────────────
    /** Maximum rewarded ads a user can watch per day across all features. */
    const val MAX_REWARDED_ADS_PER_DAY = 5

    /** First-time user grace period — no ads for new users.
     *  Set to 0 for testing. TODO: Change back to 48h before Play Store release:
     *  const val GRACE_PERIOD_MS = 48 * 60 * 60 * 1000L
     */
    const val GRACE_PERIOD_MS = 0L
}
