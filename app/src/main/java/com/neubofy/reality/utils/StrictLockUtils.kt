package com.neubofy.reality.utils

import android.content.Context
import java.util.Calendar
import com.neubofy.reality.Constants

object StrictLockUtils {

    const val WINDOW_LENGTH_MINUTES = 10
    const val DEFAULT_WINDOW_START_MINUTE = 240 // 04:00

    /** Last window start read from prefs, so callers without a Context use the user's setting. */
    @Volatile
    var cachedWindowStartMinute: Int = DEFAULT_WINDOW_START_MINUTE

    /** Pure check: is minuteOfDay inside [start, start+10), wrapping past midnight. */
    fun isInWindow(minuteOfDay: Int, startMinute: Int): Boolean {
        val start = ((startMinute % 1440) + 1440) % 1440
        val delta = ((minuteOfDay - start) % 1440 + 1440) % 1440
        return delta < WINDOW_LENGTH_MINUTES
    }

    /** "04:00" style text for the current window setting. */
    fun windowText(startMinute: Int = cachedWindowStartMinute): String {
        val e = (startMinute + WINDOW_LENGTH_MINUTES) % 1440
        return "%02d:%02d-%02d:%02d".format(startMinute / 60, startMinute % 60, e / 60, e % 60)
    }

    /**
     * Checks if we are currently in the daily unlock window (default 04:00-04:10 local time).
     * During this time, EVERYTHING is unlocked (Usage and Settings).
     *
     * SECURITY: Uses SecureTimeProvider when context is available to resist
     * clock manipulation. Falls back to Calendar when no context is provided.
     */
    fun isMaintenanceWindow(context: Context? = null): Boolean {
        val cal = if (context != null) {
            val secureMs = SecureTimeProvider.currentTimeMillis(context)
            Calendar.getInstance().apply { timeInMillis = secureMs }
        } else {
            Calendar.getInstance()
        }
        val start = if (context != null) SavedPreferencesLoader(context).getStrictModeData().windowStartMinute
                    else cachedWindowStartMinute
        return isInWindow(cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE), start)
    }

    /**
     * Checks if "Strict Mode" is considered active.
     * Strict Mode is active if either "Timed Lock" or "Password Lock" is enabled in Anti-Uninstall settings.
     */
    fun isStrictModeActive(context: Context): Boolean {
        // Check new Strict Mode Data
        val loader = SavedPreferencesLoader(context)
        val data = loader.getStrictModeData()
        
        if (!data.isEnabled) return false
        
        // MODE_NONE means instant deactivation is allowed, but protection is STILL ACTIVE
        if (data.modeType == Constants.StrictModeData.MODE_NONE) {
            return true // <-- FIX: No-lock mode is still active!
        }
        
        if (data.modeType == Constants.StrictModeData.MODE_TIMER) {
             // Active if time hasn't passed (clock-tamper proof)
             return SecureTimeProvider.currentTimeMillis(context) < data.timerEndTime
        }
        
        if (data.modeType == Constants.StrictModeData.MODE_PASSWORD) {
             // Active always if enabled
             return true
        }
        
        return false
    }

    /**
     * Determines if the user is allowed to modify settings (change limits, uncheck apps, etc.).
     * Allowed ONLY if:
     * 1. Strict Mode is OFF
     * OR
     * 2. It is the daily unlock window (default 04:00 - 04:10)
     * 
     * Note: Emergency Mode does NOT allow modification.
     */
    fun isModificationAllowed(context: Context): Boolean {
        if (isMaintenanceWindow(context)) return true
        return !isStrictModeActive(context)
    }
    
    enum class FeatureType {
        BLOCKLIST, BEDTIME, APP_LIMIT, GROUP_LIMIT, SCHEDULE, TAPASYA
    }
    
    /**
     * Granular modification check.
     * Checks if the user can modify a specific feature based on:
     * 1. Maintenance window (always allows)
     * 2. Global Strict Mode enabled AND the feature's specific lock flag
     */
    fun isModificationAllowedFor(context: Context, feature: FeatureType): Boolean {
        if (isMaintenanceWindow(context)) return true
        
        val loader = SavedPreferencesLoader(context)
        val strictData = loader.getStrictModeData()
        
        if (!strictData.isEnabled) return true // Strict mode is off
        
        // Check if strict mode is active (timer/password)
        if (!isStrictModeActive(context)) return true
        
        // Check granular lock
        return when (feature) {
            FeatureType.BLOCKLIST -> !strictData.isBlocklistLocked
            FeatureType.BEDTIME -> !strictData.isBedtimeLocked
            FeatureType.APP_LIMIT -> !strictData.isAppLimitLocked
            FeatureType.GROUP_LIMIT -> !strictData.isGroupLimitLocked
            FeatureType.SCHEDULE -> !strictData.isScheduleLocked
            FeatureType.TAPASYA -> !strictData.isTapasyaLocked
        }
    }
}
