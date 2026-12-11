package com.devanshu.appblocker

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

/** The full-screen "this app is blocked" page. */
class BlockActivity : Activity() {

    companion object {
        const val EXTRA_PKG = "pkg"
        private val QUOTES = listOf(
            "Future you will thank you.",
            "Discipline is choosing what you want most over what you want now.",
            "The scroll will still be there. Your exam won't wait.",
            "Small focus, every day, beats big motivation once.",
            "You set this block for a reason. Trust past you.",
        )
    }

    private lateinit var title: TextView
    private lateinit var subtitle: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val dp = resources.displayMetrics.density
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#121212"))
            setPadding((32 * dp).toInt(), 0, (32 * dp).toInt(), 0)
        }
        val icon = TextView(this).apply {
            text = "⛔"
            textSize = 72f
            gravity = Gravity.CENTER
        }
        title = TextView(this).apply {
            setTextColor(Color.WHITE)
            textSize = 26f
            gravity = Gravity.CENTER
            setPadding(0, (16 * dp).toInt(), 0, (8 * dp).toInt())
        }
        subtitle = TextView(this).apply {
            setTextColor(Color.parseColor("#BBBBBB"))
            textSize = 16f
            gravity = Gravity.CENTER
        }
        val quote = TextView(this).apply {
            text = "“" + QUOTES.random() + "”"
            setTextColor(Color.parseColor("#FF8A80"))
            textSize = 15f
            gravity = Gravity.CENTER
            setPadding(0, (32 * dp).toInt(), 0, (32 * dp).toInt())
        }
        val home = Button(this).apply {
            text = "Go back home"
            setOnClickListener { goHome() }
        }
        root.addView(icon)
        root.addView(title)
        root.addView(subtitle)
        root.addView(quote)
        root.addView(home)
        setContentView(root)
        fill(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        fill(intent)
    }

    private fun fill(intent: Intent?) {
        val pkg = intent?.getStringExtra(EXTRA_PKG)
        val name = try {
            if (pkg == null) "This app"
            else packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
        } catch (e: PackageManager.NameNotFoundException) {
            pkg ?: "This app"
        }
        title.text = "$name is blocked"
        val end = Store(this).currentBlockEnd()
        subtitle.text = if (end != null) "Blocked until $end" else "Block time is over. You can open it again."
    }

    private fun goHome() {
        startActivity(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        finish()
    }

    @Deprecated("Back always goes home here")
    override fun onBackPressed() {
        goHome()
    }
}
