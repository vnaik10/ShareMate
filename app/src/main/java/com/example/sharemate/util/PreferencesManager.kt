package com.example.sharemate.util

import android.content.Context
import android.content.SharedPreferences

/**
 * Simple SharedPreferences wrapper for persisting app-level preferences.
 */
object PreferencesManager {
    private const val PREFS_NAME = "sharemate_prefs"
    private const val KEY_HAS_SEEN_QUICK_TIP = "has_seen_quick_tip"
    private const val KEY_HAPTIC_ENABLED = "haptic_enabled"
    private const val KEY_SPLIT_MODE = "split_mode"
    private const val KEY_AUTO_DETECT_CURRENCY = "auto_detect_currency"
    private const val KEY_REDUCED_MOTION = "reduced_motion"
    private const val KEY_APP_LANGUAGE = "app_language"
    
    private const val KEY_SMART_ROUNDING = "smart_rounding"
    private const val KEY_SHOW_DECIMAL_PLACES = "show_decimal_places"
    private const val KEY_COMPACT_AMOUNTS = "compact_amounts"
    private const val KEY_QUICK_ADD = "quick_add"

    private const val KEY_DATE_FORMAT = "date_format"
    private const val KEY_WEEK_STARTS_ON = "week_starts_on"
    private const val KEY_GROUP_BY_DATE = "group_by_date"
    private const val KEY_AUTO_BACKUP = "auto_backup"
    private const val KEY_THEME_MODE = "theme_mode"

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun hasSeenQuickTip(context: Context): Boolean =
        prefs(context).getBoolean(KEY_HAS_SEEN_QUICK_TIP, false)

    fun setQuickTipSeen(context: Context) {
        prefs(context).edit().putBoolean(KEY_HAS_SEEN_QUICK_TIP, true).apply()
    }

    fun isHapticEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_HAPTIC_ENABLED, true)

    fun setHapticEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_HAPTIC_ENABLED, enabled).apply()
    }

    /** Returns the persisted SplitMode name (one of EQUAL, PERCENTAGE, EXACT). */
    fun getSplitMode(context: Context): String =
        prefs(context).getString(KEY_SPLIT_MODE, "EQUAL") ?: "EQUAL"

    fun setSplitMode(context: Context, mode: String) {
        prefs(context).edit().putString(KEY_SPLIT_MODE, mode).apply()
    }

    /** Auto-detect currency from device locale when creating a new space. */
    fun isAutoDetectCurrency(context: Context): Boolean =
        prefs(context).getBoolean(KEY_AUTO_DETECT_CURRENCY, false)

    fun setAutoDetectCurrency(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_AUTO_DETECT_CURRENCY, enabled).apply()
    }

    /** Reduced motion: minimize animations throughout the app. */
    fun isReducedMotion(context: Context): Boolean =
        prefs(context).getBoolean(KEY_REDUCED_MOTION, false)

    fun setReducedMotion(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_REDUCED_MOTION, enabled).apply()
    }

    /** App Language Code (e.g. en, de, es) */
    fun getAppLanguage(context: Context): String =
        prefs(context).getString(KEY_APP_LANGUAGE, "en") ?: "en"

    fun setAppLanguage(context: Context, languageCode: String) {
        prefs(context).edit().putString(KEY_APP_LANGUAGE, languageCode).apply()
    }

    // ── Formatting Preferences ───────────────────────────────────────────────

    fun isSmartRounding(context: Context): Boolean =
        prefs(context).getBoolean(KEY_SMART_ROUNDING, true)

    fun setSmartRounding(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_SMART_ROUNDING, enabled).apply()
    }

    fun isShowDecimalPlaces(context: Context): Boolean =
        prefs(context).getBoolean(KEY_SHOW_DECIMAL_PLACES, true)

    fun setShowDecimalPlaces(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_SHOW_DECIMAL_PLACES, enabled).apply()
    }

    fun isCompactAmounts(context: Context): Boolean =
        prefs(context).getBoolean(KEY_COMPACT_AMOUNTS, false)

    fun setCompactAmounts(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_COMPACT_AMOUNTS, enabled).apply()
    }

    fun isQuickAddEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_QUICK_ADD, true)

    fun setQuickAddEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_QUICK_ADD, enabled).apply()
    }

    fun getDateFormat(context: Context): String =
        prefs(context).getString(KEY_DATE_FORMAT, "DD/MM/YYYY") ?: "DD/MM/YYYY"

    fun setDateFormat(context: Context, format: String) {
        prefs(context).edit().putString(KEY_DATE_FORMAT, format).apply()
    }

    fun getWeekStartsOn(context: Context): String =
        prefs(context).getString(KEY_WEEK_STARTS_ON, "Monday") ?: "Monday"

    fun setWeekStartsOn(context: Context, day: String) {
        prefs(context).edit().putString(KEY_WEEK_STARTS_ON, day).apply()
    }

    fun isGroupByDate(context: Context): Boolean =
        prefs(context).getBoolean(KEY_GROUP_BY_DATE, true)

    fun setGroupByDate(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_GROUP_BY_DATE, enabled).apply()
    }

    fun isAutoBackupEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_AUTO_BACKUP, true)

    fun setAutoBackupEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_AUTO_BACKUP, enabled).apply()
    }

    fun getThemeMode(context: Context): String =
        prefs(context).getString(KEY_THEME_MODE, "SYSTEM") ?: "SYSTEM"

    fun setThemeMode(context: Context, mode: String) {
        prefs(context).edit().putString(KEY_THEME_MODE, mode).apply()
    }

    // ── Notification Preferences ────────────────────────────────────────────

    private const val KEY_NOTIFY_EXPENSES = "notify_expenses"
    private const val KEY_NOTIFY_SETTLEMENTS = "notify_settlements"
    private const val KEY_NOTIFY_MEMBERS = "notify_members"
    private const val KEY_NOTIFY_SPACES = "notify_spaces"

    fun isNotifyExpenses(context: Context): Boolean =
        prefs(context).getBoolean(KEY_NOTIFY_EXPENSES, true)

    fun setNotifyExpenses(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_NOTIFY_EXPENSES, enabled).apply()
    }

    fun isNotifySettlements(context: Context): Boolean =
        prefs(context).getBoolean(KEY_NOTIFY_SETTLEMENTS, true)

    fun setNotifySettlements(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_NOTIFY_SETTLEMENTS, enabled).apply()
    }

    fun isNotifyMembers(context: Context): Boolean =
        prefs(context).getBoolean(KEY_NOTIFY_MEMBERS, true)

    fun setNotifyMembers(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_NOTIFY_MEMBERS, enabled).apply()
    }

    fun isNotifySpaces(context: Context): Boolean =
        prefs(context).getBoolean(KEY_NOTIFY_SPACES, true)

    fun setNotifySpaces(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_NOTIFY_SPACES, enabled).apply()
    }
}

