package com.devanshu.appblocker

import android.app.Activity
import android.app.AlertDialog
import android.app.TimePickerDialog
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/**
 * The main screen. Everything is built in code (no layout files) so the
 * project stays small and easy to read.
 */
class MainActivity : Activity() {

    private lateinit var store: Store
    private lateinit var content: LinearLayout
    private val dp by lazy { resources.displayMetrics.density }

    private data class AppItem(val pkg: String, val name: String)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = Store(this)
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(px(20), px(32), px(20), px(32))
        }
        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#121212"))
            addView(content)
        }
        setContentView(scroll)
    }

    override fun onResume() {
        super.onResume()
        render()
    }

    // ---------- Screen ----------

    private fun render() {
        content.removeAllViews()
        val blocking = store.isBlockingNow()

        content.addView(text("App Blocker", 30f, Color.WHITE, bold = true))
        content.addView(text("Blocks the apps you choose during the times you set.", 14f, GREY))
        space(16)

        // Setup steps (only shown until done)
        if (!isServiceOn()) {
            content.addView(card("#3A1F1F").apply {
                addView(text("Step 1: Turn the blocker on", 18f, Color.WHITE, bold = true))
                addView(text("Open Accessibility, tap \"Installed apps\", tap App Blocker and switch it on. " +
                    "If it is greyed out, see the guide (Allow restricted settings).", 14f, GREY))
                addView(button("Open Accessibility settings") {
                    startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                })
            })
            space(12)
        }
        if (!isBatteryUnrestricted()) {
            content.addView(card("#3A311F").apply {
                addView(text("Step 2: Stop the phone from sleeping it", 18f, Color.WHITE, bold = true))
                addView(text("Samsung phones put apps to sleep. Tap below and choose Allow.", 14f, GREY))
                addView(button("Allow running in background") { askBatteryUnrestricted() })
            })
            space(12)
        }

        // Status
        content.addView(card(if (blocking) "#1F3A24" else "#1E1E1E").apply {
            val end = store.currentBlockEnd()
            addView(text(if (blocking) "🔒 Blocking now" else "🔓 Not blocking right now",
                20f, Color.WHITE, bold = true))
            addView(text(
                if (blocking) "Until $end. You can add apps and times, but not remove them until then."
                else "Blocks start automatically at the times below.", 14f, GREY))
        })
        space(20)

        // Blocked apps
        val apps = store.blockedApps
        content.addView(header("Blocked apps (${apps.size})"))
        if (apps.isEmpty()) {
            content.addView(text("No apps chosen yet.", 14f, GREY))
        } else {
            content.addView(text(apps.map { labelOf(it) }.sorted().joinToString("\n") { "• $it" }, 15f, Color.WHITE))
        }
        content.addView(button("Choose apps") { pickApps() })
        space(20)

        // Schedules
        val schedules = store.schedules
        content.addView(header("Block times (${schedules.size})"))
        if (schedules.isEmpty()) content.addView(text("No block times yet.", 14f, GREY))
        schedules.forEach { s ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, px(6), 0, px(6))
            }
            val active = s.isActive()
            row.addView(text((if (active) "● " else "") + s.label(), 15f,
                if (active) Color.parseColor("#81C784") else Color.WHITE).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
            row.addView(Button(this).apply {
                text = "Delete"
                isEnabled = !blocking
                setOnClickListener { confirmDelete(s) }
            })
            content.addView(row)
        }
        content.addView(button("+ Add block time") { addSchedule() })
        space(20)

        // Strict mode
        content.addView(header("Strict mode"))
        content.addView(CheckBox(this).apply {
            text = "During block times, also block Settings and uninstalling (so you can't switch the blocker off)"
            setTextColor(Color.WHITE)
            isChecked = store.strict
            isEnabled = !(blocking && store.strict)
            setOnCheckedChangeListener { _, checked -> store.strict = checked }
        })
    }

    // ---------- Choosing apps ----------

    private fun pickApps() {
        Toast.makeText(this, "Loading apps…", Toast.LENGTH_SHORT).show()
        Thread {
            val list = loadApps()
            runOnUiThread { showAppPicker(list) }
        }.start()
    }

    private fun loadApps(): List<AppItem> {
        val pm = packageManager
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val homeApps = pm.queryIntentActivities(home, 0).map { it.activityInfo.packageName }.toSet()
        return pm.queryIntentActivities(launcher, 0)
            .map { it.activityInfo.packageName }
            .distinct()
            .filter { it != packageName && it !in homeApps }
            .map { AppItem(it, labelOf(it)) }
            .sortedBy { it.name.lowercase() }
    }

    private fun showAppPicker(list: List<AppItem>) {
        val current = store.blockedApps
        val locked = store.isBlockingNow()
        val checked = BooleanArray(list.size) { list[it].pkg in current }
        val dialog = AlertDialog.Builder(this)
            .setTitle(if (locked) "Add apps (can't remove during a block)" else "Choose apps to block")
            .setMultiChoiceItems(list.map { it.name }.toTypedArray(), checked) { d, which, isChecked ->
                if (locked && !isChecked && list[which].pkg in current) {
                    // Strict: don't allow un-ticking an app while blocking.
                    checked[which] = true
                    (d as AlertDialog).listView.setItemChecked(which, true)
                    Toast.makeText(this, "Nice try. Wait until the block ends.", Toast.LENGTH_SHORT).show()
                } else {
                    checked[which] = isChecked
                }
            }
            .setPositiveButton("Save") { _, _ ->
                val chosen = list.filterIndexed { i, _ -> checked[i] }.map { it.pkg }.toMutableSet()
                // Keep apps that are no longer installed out of the way, but never drop them during a block.
                if (locked) chosen.addAll(current)
                store.blockedApps = chosen
                render()
            }
            .setNegativeButton("Cancel", null)
            .create()
        dialog.show()
    }

    // ---------- Block times ----------

    private fun addSchedule() {
        TimePickerDialog(this, { _, h1, m1 ->
            val start = h1 * 60 + m1
            TimePickerDialog(this, { _, h2, m2 ->
                val end = h2 * 60 + m2
                pickDays(start, end)
            }, (start / 60 + 1) % 24, start % 60, true).apply {
                setTitle("Block ENDS at…")
            }.show()
        }, 9, 0, true).apply {
            setTitle("Block STARTS at…")
        }.show()
    }

    private fun pickDays(start: Int, end: Int) {
        val names = arrayOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
        val days = BooleanArray(7) { true }
        AlertDialog.Builder(this)
            .setTitle("Which days? (${Schedule.fmt(start)} to ${Schedule.fmt(end)})")
            .setMultiChoiceItems(names, days) { _, which, isChecked -> days[which] = isChecked }
            .setPositiveButton("Save") { _, _ ->
                if (days.none { it }) {
                    Toast.makeText(this, "Pick at least one day.", Toast.LENGTH_SHORT).show()
                } else {
                    store.schedules = store.schedules + Schedule(start, end, days)
                    render()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun confirmDelete(s: Schedule) {
        if (store.isBlockingNow()) {
            Toast.makeText(this, "You can't delete times during a block.", Toast.LENGTH_SHORT).show()
            return
        }
        AlertDialog.Builder(this)
            .setMessage("Delete ${s.label()}?")
            .setPositiveButton("Delete") { _, _ ->
                store.schedules = store.schedules.filter { it.encode() != s.encode() }
                render()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    // ---------- Setup checks ----------

    private fun isServiceOn(): Boolean {
        val enabled = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
        val me = ComponentName(this, BlockerService::class.java)
        return enabled.split(':').any { ComponentName.unflattenFromString(it) == me }
    }

    private fun isBatteryUnrestricted(): Boolean =
        (getSystemService(POWER_SERVICE) as PowerManager).isIgnoringBatteryOptimizations(packageName)

    private fun askBatteryUnrestricted() {
        try {
            startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName")))
        } catch (e: Exception) {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
        }
    }

    // ---------- Small helpers ----------

    private fun labelOf(pkg: String): String = try {
        packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
    } catch (e: PackageManager.NameNotFoundException) {
        pkg
    }

    private fun px(v: Int) = (v * dp).toInt()

    private fun space(h: Int) = content.addView(View(this).apply {
        layoutParams = LinearLayout.LayoutParams(1, px(h))
    })

    private fun text(s: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = s
        textSize = size
        setTextColor(color)
        if (bold) setTypeface(typeface, Typeface.BOLD)
        setPadding(0, px(2), 0, px(2))
    }

    private fun header(s: String) = text(s, 13f, Color.parseColor("#FF8A80"), bold = true).apply {
        isAllCaps = true
        letterSpacing = 0.08f
    }

    private fun button(label: String, onClick: () -> Unit) = Button(this).apply {
        text = label
        setOnClickListener { onClick() }
    }

    private fun card(bg: String) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(px(16), px(14), px(16), px(14))
        background = GradientDrawable().apply {
            setColor(Color.parseColor(bg))
            cornerRadius = 16 * dp
        }
    }

    companion object {
        private val GREY = Color.parseColor("#AAAAAA")
    }
}
