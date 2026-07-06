package com.example.sharemate.ads

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback

/**
 * Singleton that pre-loads and serves rewarded ads.
 *
 * Usage:
 * 1. Call [preloadSettlementAd] early (e.g. when SpaceScreen is opened).
 * 2. Call [showSettlementAd] when the user taps "Watch Ad to Unlock".
 * 3. The [onRewardEarned] callback fires after the user finishes the ad.
 */
object AdManager {

    private const val TAG = "AdManager"

    // Cached rewarded ads (one per ad unit to avoid re-loading)
    private var settlementAd: RewardedAd? = null
    private var analyticsAd: RewardedAd? = null

    // Loading flags to prevent duplicate loads
    private var isLoadingSettlement = false
    private var isLoadingAnalytics = false

    // ── Preload ─────────────────────────────────────────────────────────────

    fun preloadSettlementAd(context: Context) {
        if (settlementAd != null || isLoadingSettlement) return
        isLoadingSettlement = true
        loadRewardedAd(context, AdConstants.REWARDED_SETTLEMENT) { ad ->
            settlementAd = ad
            isLoadingSettlement = false
        }
    }

    fun preloadAnalyticsAd(context: Context) {
        if (analyticsAd != null || isLoadingAnalytics) return
        isLoadingAnalytics = true
        loadRewardedAd(context, AdConstants.REWARDED_ANALYTICS) { ad ->
            analyticsAd = ad
            isLoadingAnalytics = false
        }
    }

    // ── Show ────────────────────────────────────────────────────────────────

    /**
     * Shows the settlement rewarded ad.
     *
     * @param activity     The current Activity (needed by AdMob).
     * @param onRewardEarned Called when the user earns the reward (ad completed).
     * @param onAdNotReady Called if the ad hasn't loaded yet.
     */
    fun showSettlementAd(
        activity: Activity,
        onRewardEarned: () -> Unit,
        onAdNotReady: () -> Unit
    ) {
        val ad = settlementAd
        if (ad == null) {
            Log.w(TAG, "Settlement ad not ready, attempting reload")
            onAdNotReady()
            preloadSettlementAd(activity)
            return
        }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                settlementAd = null
                preloadSettlementAd(activity) // Pre-load next ad
            }
            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                Log.e(TAG, "Failed to show settlement ad: ${error.message}")
                settlementAd = null
                preloadSettlementAd(activity)
            }
        }
        ad.show(activity) { _ ->
            onRewardEarned()
        }
    }

    fun showAnalyticsAd(
        activity: Activity,
        onRewardEarned: () -> Unit,
        onAdNotReady: () -> Unit
    ) {
        val ad = analyticsAd
        if (ad == null) {
            onAdNotReady()
            preloadAnalyticsAd(activity)
            return
        }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                analyticsAd = null
                preloadAnalyticsAd(activity)
            }
            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                analyticsAd = null
                preloadAnalyticsAd(activity)
            }
        }
        ad.show(activity) { _ ->
            onRewardEarned()
        }
    }

    // ── Internal ────────────────────────────────────────────────────────────

    private fun loadRewardedAd(
        context: Context,
        adUnitId: String,
        onLoaded: (RewardedAd?) -> Unit
    ) {
        val adRequest = AdRequest.Builder().build()
        RewardedAd.load(context, adUnitId, adRequest, object : RewardedAdLoadCallback() {
            override fun onAdLoaded(ad: RewardedAd) {
                Log.d(TAG, "Rewarded ad loaded: $adUnitId")
                onLoaded(ad)
            }
            override fun onAdFailedToLoad(error: LoadAdError) {
                Log.e(TAG, "Failed to load rewarded ad ($adUnitId): ${error.message}")
                onLoaded(null)
            }
        })
    }
}
