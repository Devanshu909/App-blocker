package com.devanshu.appblocker

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent

/**
 * The part that does the blocking. Android tells it every time a new app
 * comes to the front. If that app is on the block list and a block time is
 * on, it sends you home and shows the "blocked" screen.
 *
 * Android restarts this service by itself after a reboot, as long as it
 * stays turned on in Accessibility settings.
 */
class BlockerService : AccessibilityService() {

    private lateinit var store: Store
    private val handler = Handler(Looper.getMainLooper())
    private var currentApp: String? = null

    // Every 15 seconds, re-check the app on screen. This catches the case
    // where you were already inside an app when the block time started.
    private val recheck = object : Runnable {
        override fun run() {
            currentApp?.let { checkApp(it) }
            handler.postDelayed(this, 15_000)
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        store = Store(this)
        handler.postDelayed(recheck, 15_000)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        // Ignore the notification shade / status bar, they pop over every app.
        if (pkg == "com.android.systemui") return
        currentApp = pkg
        checkApp(pkg)
    }

    private fun checkApp(pkg: String) {
        if (pkg == packageName) return
        if (!store.isBlockingNow()) return

        val blocked = pkg in store.blockedApps ||
            (store.strict && pkg in strictPackages())
        if (!blocked) return

        performGlobalAction(GLOBAL_ACTION_HOME)
        val i = Intent(this, BlockActivity::class.java)
            .putExtra(BlockActivity.EXTRA_PKG, pkg)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        startActivity(i)
        currentApp = packageName
    }

    /** In strict mode: the Settings app and the uninstall screens. */
    private fun strictPackages(): Set<String> {
        val set = mutableSetOf(
            "com.android.settings",
            "com.android.packageinstaller",
            "com.google.android.packageinstaller",
            "com.samsung.android.packageinstaller",
        )
        packageManager.resolveActivity(Intent(android.provider.Settings.ACTION_SETTINGS), 0)
            ?.activityInfo?.packageName?.let { set.add(it) }
        return set
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        handler.removeCallbacks(recheck)
        super.onDestroy()
    }
}
