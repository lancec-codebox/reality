package com.neubofy.reality.utils

import android.content.Context
import android.widget.Toast

/**
 * Self-update is DISABLED in this build (own build, installs only by uninstall + reinstall).
 * No network call is made and no APK is ever downloaded. Kept as a stub so callers compile.
 */
object UpdateManager {
    @Suppress("UNUSED_PARAMETER")
    fun checkForUpdates(context: Context, silent: Boolean = true, isBeta: Boolean = false, onCheckComplete: (() -> Unit)? = null) {
        if (!silent) {
            Toast.makeText(context, "Updates are disabled in this build.", Toast.LENGTH_LONG).show()
        }
        onCheckComplete?.invoke()
    }
}
