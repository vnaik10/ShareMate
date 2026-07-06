package com.example.sharemate.util

import android.content.Context
import java.util.Locale
import kotlin.math.abs

object FormatUtils {
    /**
     * Centralized formatting for currency amounts based on user preferences.
     */
    fun formatAmount(context: Context, amount: Double): String {
        val smartRounding = PreferencesManager.isSmartRounding(context)
        val showDecimal = PreferencesManager.isShowDecimalPlaces(context)
        val compactAmounts = PreferencesManager.isCompactAmounts(context)

        return formatAmountInternal(amount, smartRounding, showDecimal, compactAmounts)
    }

    /**
     * Internal formatting logic. Useful if preferences are already fetched.
     */
    fun formatAmountInternal(
        amount: Double,
        smartRounding: Boolean = true,
        showDecimal: Boolean = true,
        compactAmounts: Boolean = false
    ): String {
        val absAmount = abs(amount)
        val sign = if (amount < 0) "-" else ""

        if (compactAmounts) {
            if (absAmount >= 1_000_000) {
                // Remove trailing zeros, e.g., 1.0M -> 1M
                val formatted = String.format(Locale.US, "%.1f", absAmount / 1_000_000).removeSuffix(".0")
                return "$sign${formatted}M"
            } else if (absAmount >= 1_000) {
                val formatted = String.format(Locale.US, "%.1f", absAmount / 1_000).removeSuffix(".0")
                return "$sign${formatted}K"
            }
        }

        // Logic for decimals
        val hasFraction = (absAmount % 1.0) >= 0.005 // Check if there's a meaningful decimal part

        return if (!showDecimal) {
            // Force no decimals
            sign + String.format(Locale.US, "%,.0f", absAmount)
        } else if (smartRounding && !hasFraction) {
            // Show no decimals if it's a whole number
            sign + String.format(Locale.US, "%,.0f", absAmount)
        } else {
            // Show exactly 2 decimal places
            sign + String.format(Locale.US, "%,.2f", absAmount)
        }
    }
}
