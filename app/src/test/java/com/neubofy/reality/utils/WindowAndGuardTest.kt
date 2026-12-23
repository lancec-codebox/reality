package com.neubofy.reality.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WindowAndGuardTest {
    @Test fun windowDefaultIs0400To0410() {
        val s = StrictLockUtils.DEFAULT_WINDOW_START_MINUTE
        assertEquals(240, s)
        assertFalse(StrictLockUtils.isInWindow(239, s))
        assertTrue(StrictLockUtils.isInWindow(240, s))
        assertTrue(StrictLockUtils.isInWindow(249, s))
        assertFalse(StrictLockUtils.isInWindow(250, s))
        assertFalse(StrictLockUtils.isInWindow(0, s)) // old midnight window is gone
    }
    @Test fun windowWrapsPastMidnight() {
        val s = 23 * 60 + 55
        assertTrue(StrictLockUtils.isInWindow(23 * 60 + 59, s))
        assertTrue(StrictLockUtils.isInWindow(3, s))
        assertFalse(StrictLockUtils.isInWindow(5, s))
    }
    @Test fun windowText() { assertEquals("04:00-04:10", StrictLockUtils.windowText(240)) }
    @Test fun restrictionsFollowLockAndWindow() {
        assertTrue(DeviceOwnerGuard.shouldRestrict(lockActive = true, inWindow = false))
        assertFalse(DeviceOwnerGuard.shouldRestrict(lockActive = true, inWindow = true))
        assertFalse(DeviceOwnerGuard.shouldRestrict(lockActive = false, inWindow = false))
    }
    @Test fun screens() {
        assertTrue(DeviceOwnerGuard.isInstallerPackage("com.google.android.packageinstaller"))
        assertFalse(DeviceOwnerGuard.isInstallerPackage("com.android.chrome"))
        assertTrue(DeviceOwnerGuard.isDeveloperOptionsScreen("com.android.settings", "com.android.settings.development.DevelopmentSettingsDashboardActivity"))
        assertFalse(DeviceOwnerGuard.isDeveloperOptionsScreen("com.android.settings", "com.android.settings.Settings$WifiSettingsActivity"))
    }
}
