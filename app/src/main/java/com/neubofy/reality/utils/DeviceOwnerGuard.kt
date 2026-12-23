package com.neubofy.reality.utils

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.os.UserManager
import android.provider.Settings
import com.neubofy.reality.receivers.AdminLockReceiver

/**
 * Optional hardening, active only when this app is Device Owner (set once over adb).
 * While a Strict Mode lock runs (and it is not the daily unlock window) it blocks uninstall,
 * safe boot, debugging, unknown-source installs, factory reset, force stop / clear data and USB file
 * transfer. It clears them when the lock ends or during the unlock window. Without Device Owner it does nothing.
 * Isolated in this file so upstream merges stay easy.
 */
object DeviceOwnerGuard {

    /** Pure rule: restrictions are on only while a lock is active and the unlock window is closed. */
    fun shouldRestrict(lockActive: Boolean, inWindow: Boolean): Boolean = lockActive && !inWindow

    /** True for package-installer screens. */
    fun isInstallerPackage(pkg: String): Boolean =
        pkg == "com.google.android.packageinstaller" || pkg == "com.android.packageinstaller" ||
            pkg == "com.samsung.android.packageinstaller" || pkg.endsWith(".packageinstaller")

    /** True for a Settings screen that is the Developer options page. */
    fun isDeveloperOptionsScreen(pkg: String, className: String): Boolean {
        val settings = pkg.contains("settings")
        val c = className.lowercase()
        return settings && (c.contains("developmentsettings") || c.contains("developeroptions") || c.contains("developmentsettingsdashboard"))
    }

    /** True when USB debugging is on, in which case a lock must not start. */
    fun isAdbEnabled(context: Context): Boolean =
        Settings.Global.getInt(context.contentResolver, Settings.Global.ADB_ENABLED, 0) == 1

    const val ADB_MESSAGE = "Turn off USB debugging first (Settings > Developer options), then start the lock."

    private fun lockedNow(context: Context): Boolean {
        val data = SavedPreferencesLoader(context).getStrictModeData()
        return data.isEnabled && StrictLockUtils.isStrictModeActive(context) && !StrictLockUtils.isMaintenanceWindow(context)
    }

    /** Whether the Accessibility blocker should send the user home from this screen. */
    fun shouldBlockScreen(context: Context, pkg: String, className: String): Boolean {
        val installer = isInstallerPackage(pkg)
        val dev = isDeveloperOptionsScreen(pkg, className)
        if (!installer && !dev) return false
        return lockedNow(context)
    }

    private fun dpm(context: Context) = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager

    fun isDeviceOwner(context: Context): Boolean = dpm(context).isDeviceOwnerApp(context.packageName)

    private fun restrictions(): List<String> {
        val l = mutableListOf(
            UserManager.DISALLOW_SAFE_BOOT,
            UserManager.DISALLOW_DEBUGGING_FEATURES,
            UserManager.DISALLOW_INSTALL_UNKNOWN_SOURCES,
            UserManager.DISALLOW_FACTORY_RESET,
            UserManager.DISALLOW_APPS_CONTROL,
            UserManager.DISALLOW_USB_FILE_TRANSFER
        )
        if (Build.VERSION.SDK_INT >= 29) l.add(UserManager.DISALLOW_INSTALL_UNKNOWN_SOURCES_GLOBALLY)
        return l
    }

    /** Apply or lift the restrictions to match the current lock state. Safe to call often; no-op without Device Owner. */
    fun sync(context: Context) {
        try {
            val d = dpm(context)
            if (!d.isDeviceOwnerApp(context.packageName)) return
            val admin = ComponentName(context, AdminLockReceiver::class.java)
            val on = shouldRestrict(
                lockActive = SavedPreferencesLoader(context).getStrictModeData().isEnabled && StrictLockUtils.isStrictModeActive(context),
                inWindow = StrictLockUtils.isMaintenanceWindow(context)
            )
            d.setUninstallBlocked(admin, context.packageName, on)
            for (r in restrictions()) {
                if (on) d.addUserRestriction(admin, r) else d.clearUserRestriction(admin, r)
            }
            TerminalLogger.log("DEVICE_OWNER: restrictions " + (if (on) "ON" else "OFF"))
        } catch (e: Exception) {
            TerminalLogger.log("DEVICE_OWNER ERROR: " + e.message)
        }
    }

    /** Give up Device Owner. Refused while any lock is active. Returns an error text or null on success. */
    fun release(context: Context): String? {
        if (!isDeviceOwner(context)) return "Not Device Owner."
        val data = SavedPreferencesLoader(context).getStrictModeData()
        if (data.isEnabled && StrictLockUtils.isStrictModeActive(context)) return "A lock is active. End the lock first."
        return try {
            val d = dpm(context)
            val admin = ComponentName(context, AdminLockReceiver::class.java)
            d.setUninstallBlocked(admin, context.packageName, false)
            for (r in restrictions()) d.clearUserRestriction(admin, r)
            @Suppress("DEPRECATION")
            d.clearDeviceOwnerApp(context.packageName)
            null
        } catch (e: Exception) { "Failed: " + e.message }
    }
}
