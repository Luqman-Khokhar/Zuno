package dev.zuno.app

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import dev.zuno.overlay.OverlayService
import dev.zuno.overlay.ZunoPrefs
import dev.zuno.signals.UsagePermission

/** Stub screen for M1-M3: overlay permission, usage access, goal, start/stop. Real onboarding is M4. */
class MainActivity : Activity() {

    private lateinit var status: TextView
    private lateinit var button: Button
    private lateinit var usageButton: Button
    private val goalButtons = LinkedHashMap<Int, Button>()
    private var waitingForPermission = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val d = resources.displayMetrics.density
        fun btn(onClick: () -> Unit) = Button(this).apply {
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#3B1F6E"))
            minHeight = (48 * d).toInt()
            setOnClickListener { onClick() }
        }
        fun lp(top: Int = 16) = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            .apply { topMargin = (top * d).toInt() }

        status = TextView(this).apply {
            textSize = 18f
            setTextColor(Color.parseColor("#2A1B47"))
            gravity = Gravity.CENTER
        }
        button = btn { onButton() }
        usageButton = btn { startActivity(UsagePermission.settingsIntent()) }.apply { text = "Connect feelings" }
        val goalRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            for (h in listOf(2, 3, 4)) {
                val b = btn {
                    ZunoPrefs.setGoalMin(this@MainActivity, h * 60)
                    render()
                }
                goalButtons[h * 60] = b
                addView(b, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = (8 * d).toInt() })
            }
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            fitsSystemWindows = true
            setBackgroundColor(Color.parseColor("#F6F1FF"))
            setPadding((24 * d).toInt(), (24 * d).toInt(), (24 * d).toInt(), (24 * d).toInt())
            addView(status)
            addView(button, lp(24))
            addView(usageButton, lp())
            addView(TextView(this@MainActivity).apply {
                text = "Daily goal"
                setTextColor(Color.parseColor("#5A4B75"))
            }, lp(24))
            addView(goalRow, lp(8))
        }
        setContentView(root)
    }

    override fun onResume() {
        super.onResume()
        if (waitingForPermission && Settings.canDrawOverlays(this)) {
            waitingForPermission = false
            OverlayService.start(this)
        }
        render()
    }

    private fun onButton() {
        if (OverlayService.running) {
            OverlayService.stop(this)
            button.postDelayed({ render() }, 200)
            return
        }
        if (!Settings.canDrawOverlays(this)) {
            waitingForPermission = true
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            return
        }
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
            return
        }
        OverlayService.start(this)
        button.postDelayed({ render() }, 300)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        // Start either way; a denied notification only hides the status shade entry.
        OverlayService.start(this)
        button.postDelayed({ render() }, 300)
    }

    private fun render() {
        val out = OverlayService.running
        status.text = if (out) "Zuno is out on your screen." else "Zuno is waiting inside."
        button.text = if (out) "Put him away" else "Let him out"
        usageButton.visibility = if (UsagePermission.has(this)) View.GONE else View.VISIBLE
        val goal = ZunoPrefs.goalMin(this)
        for ((min, b) in goalButtons) b.text = if (min == goal) "✓ ${min / 60} h" else "${min / 60} h"
    }
}
