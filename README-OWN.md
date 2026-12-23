# Reality v1.2.0, own build (lock-hardened)

Fork of neubofy/Reality v1.2.0 (GPL-3.0, licence untouched). Package com.neubofy.reality.

## Changes against upstream v1.2.0
1. Self-updater removed (UpdateManager is a stub, azhon appupdate library dropped) and REQUEST_INSTALL_PACKAGES removed. The app no longer contacts GitHub.
2. Both "Forgot Password" / recovery paths removed (StrictModeActivity 24 h cooldown, MainActivity switch-to-timer).
3. The daily unlock window moved from 00:00-00:10 to 04:00-04:10 local time (secure time kept). Start time is a setting (Strict Mode screen), 10 minutes long; changeable only while no lock runs, or with the password.
4. MainActivity password check now uses the PBKDF2 verifier; its timer check uses SecureTimeProvider.
5. New, isolated file utils/DeviceOwnerGuard.kt (Device Owner restrictions, see below), a few hook lines in AppBlockerService / BootReceiver, a refusal to start a lock while USB debugging is on, and a "Remove Device Owner" button.
6. Workflow: .github/workflows/build-own.yml (throwaway key per build, no secrets). Upstream workflows removed.
Unchanged: timer mode, emergency-break quota, everything else.

## Versions
- own-1: BROKEN, crashes at launch (placeholder Firebase API key was rejected by FirebaseInitProvider). Uninstall it.
- own-2: fixes that (valid-format placeholder key, crash reporting off), verified in an Android 34 emulator: launch, main screen, Strict Mode screen, password set, lock start, Chrome blocked during a session, wrong password refused, right password ends the lock, cold start after force-stop. Each build has a different signing key, so uninstall own-1 before installing own-2.

## Install (each phone)
1. On the phone open the release page of lancec-codebox/reality in the browser, download reality-v1.2.0-own.apk, optionally compare its sha256 with the release notes.
2. Tap the file. Android asks to allow "Install unknown apps" for that browser/Files app: allow it, install, then switch that permission off again.
3. Open Reality and grant: Accessibility service ("App Blocker"), Device Admin (Strict Mode screen, Anti-Uninstall), notifications, display over other apps, usage access if asked. Use the "learn pages" tool in Strict Mode to teach it the Accessibility, Device Admin and Developer-options screens of that phone, otherwise settings-page protection does not work.
4. Every build is signed with a different throwaway key. Nothing installs over an installed copy: to update, uninstall and reinstall while no lock is running (settings are lost).

## Set up the lock
- Add the apps to block, then Strict Mode > turn on the protections > Password Lock. Choose a long password, write it down, put it away. The app never shows it again.
- Test first on one harmless app with a short lock. Use a timer lock alongside the password for the first runs.
- Before a lock set the emergency-break quota to 0 if you want no breaks.
- The only way out without the password is the daily unlock window (04:00-04:10 by default; blocking, settings, Device Admin and, with Device Owner, the restrictions are all open then). A lost password means: wait for the window, or adb data wipe / factory reset. With Device Owner active, only a recovery-mode factory reset with the hardware keys.

## Suggested blocklist for the fast
- Google Wallet / Google Pay
- your banking and card apps (fill in the names)
- Google Play Store, so no other payment app can be installed
- Settings payment / contactless pages, if you teach them as custom pages in Strict Mode (Add custom page)
- bank and card sites in browsers via Reality's URL / website blocking
- Wallet cards can also be used from a watch or another phone on the same account. Lock each of your three phones, or remove the cards from the other devices.

## Device Owner (optional, recommended), per phone
1. Settings > Accounts: remove all accounts temporarily (Device Owner can only be set with no accounts). Also remove any secondary users / work profile.
2. Turn on USB debugging, connect to a computer with adb.
3. Run: adb shell dpm set-device-owner com.neubofy.reality/.receivers.AdminLockReceiver
4. Re-add the accounts. Turn USB debugging OFF (a lock will not start while it is on).
5. Behaviour: while a lock is active and the unlock window is closed the app sets uninstall-blocked, no safe boot, no debugging features, no unknown sources, no factory reset (from settings), no app control (force stop / clear data), no USB file transfer. They lift in the window and when the lock ends. The Accessibility blocker also sends you home from Developer options and package-installer screens during a lock.
6. Remove Device Owner later: Reality > Strict Mode screen > "Remove Device Owner" (refused while a lock is active).

## What stays open
- Recovery-mode factory reset with the hardware keys (wipes the phone). Not preventable by an app.
- Without Device Owner: safe mode, adb uninstall, force stop, clear data and sideloading are open.
- With Device Owner: the daily window itself. Also anyone who has the password. Also: a Device Owner set while accounts exist cannot happen, so do step 1.
- Not tested on a real phone by the builder: treat the first run as a test.
