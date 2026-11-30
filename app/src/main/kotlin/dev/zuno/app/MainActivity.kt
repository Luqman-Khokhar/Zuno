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
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import dev.zuno.overlay.OverlayService

/** M1 stub screen: grant overlay permission, start/stop the pet. Real onboarding is M4. */
class MainActivity : Activity() {

    private lateinit var status: TextView
    private lateinit var button: Button
    private var waitingForPermission = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val d = resources.displayMetrics.density
        status = TextView(this).apply {
            textSize = 18f
            setTextColor(Color.parseColor("#2A1B47"))
            gravity = Gravity.CENTER
        }
        button = Button(this).apply {
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#3B1F6E"))
            minHeight = (48 * d).toInt()
            setOnClickListener { onButton() }
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            fitsSystemWindows = true
            setBackgroundColor(Color.parseColor("#F6F1FF"))
            setPadding((24 * d).toInt(), (24 * d).toInt(), (24 * d).toInt(), (24 * d).toInt())
            addView(status)
            addView(button, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                topMargin = (24 * d).toInt()
            })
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
    }
}
